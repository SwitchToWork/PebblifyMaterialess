package tw.nekomimi.nekogram.utils

import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MediaDataController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC.StickerSet
import org.telegram.tgnet.TLRPC.TL_error
import org.telegram.tgnet.TLRPC.TL_inputStickerSetShortName
import org.telegram.tgnet.TLRPC.TL_messages_allStickers
import org.telegram.tgnet.TLRPC.TL_messages_archivedStickers
import org.telegram.tgnet.TLRPC.TL_messages_getAllStickers
import org.telegram.tgnet.TLRPC.TL_messages_getArchivedStickers
import org.telegram.tgnet.TLRPC.TL_messages_installStickerSet
import org.telegram.tgnet.TLRPC.TL_messages_stickerSetInstallResultArchive
import org.telegram.tgnet.TLRPC.TL_messages_stickerSetInstallResultSuccess
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

object StickersUtil {
    private const val REQUEST_TIMEOUT_MS = 30_000L
    private const val INSTALLED = "stickerSets"
    private const val ARCHIVED = "archivedStickers"

    // Keep the original blocking entry points for callers already on a worker thread.
    @JvmStatic
    fun importStickers(stickerObj: JsonObject, f: BaseFragment, progress: AlertDialog) {
        val session = Session(f.currentAccount, f)
        try {
            runBlocking {
                val job = coroutineContext.job
                withContext(Dispatchers.Main.immediate) {
                    progress.setOnCancelListener { job.cancel() }
                }
                session.restore(stickerObj, progress)
            }
        } catch (_: CancellationException) {
            // The original API returns normally when the user cancels the dialog.
        }
    }

    @JvmStatic
    fun exportStickers(account: Int, exportSets: Boolean, exportArchived: Boolean) = runBlocking {
        Session(account).export(exportSets, exportArchived)
    }

    @JvmStatic
    fun exportStickers(exportSets: Collection<StickerSet>) = JsonObject().apply {
        add(INSTALLED, encode(exportSets))
    }

    private fun encode(sets: Collection<StickerSet>): JsonObject {
        val result = JsonObject()
        val suffixes = mutableMapOf<String, Int>()
        for (set in sets) {
            val title = set.title.ifBlank { set.short_name }
            var key = title
            var n = suffixes[title] ?: 1
            while (result.has(key)) key = "$title (${++n})"
            suffixes[title] = n
            result.addProperty(key, set.short_name)
        }
        return result
    }

    private data class Pack(val title: String, val name: String, val archived: Boolean)

    private fun decode(obj: JsonObject): List<Pack> {
        require(obj.has(INSTALLED) || obj.has(ARCHIVED))
        val packs = ArrayList<Pack>()
        for (key in listOf(INSTALLED, ARCHIVED)) {
            val section = obj.get(key) ?: continue
            require(section.isJsonObject)
            // Each installation prepends the new set. Restore each group in reverse order.
            for ((title, value) in section.asJsonObject.entrySet().reversed()) {
                require(value.isJsonPrimitive && value.asJsonPrimitive.isString && value.asString.isNotBlank())
                packs.add(Pack(title, value.asString.trim(), key == ARCHIVED))
            }
        }
        return packs
    }

    private data class Reply(val response: TLObject?, val error: TL_error?)

    internal class Session(val account: Int, private val fragment: BaseFragment? = null) {
        private val owner = UserConfig.getInstance(account).clientUserId
        private val manager = ConnectionsManager.getInstance(account)

        fun isCurrent() = owner != 0L && UserConfig.getInstance(account).clientUserId == owner &&
            (fragment == null || fragment.currentAccount == account && !fragment.isFinished)

        private fun checkOwner() {
            if (!isCurrent()) throw CancellationException("Sticker backup owner changed")
        }

        private suspend fun request(req: TLObject): Reply {
            currentCoroutineContext().ensureActive()
            checkOwner()
            val reply = withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                suspendCancellableCoroutine<Reply> { continuation ->
                    val delivered = AtomicBoolean()
                    val token = manager.sendRequest(req) { response, error ->
                        if (delivered.compareAndSet(false, true)) continuation.resume(Reply(response, error))
                    }
                    if (fragment != null) manager.bindRequestToGuid(token, fragment.classGuid)
                    continuation.invokeOnCancellation { manager.cancelRequest(token, true) }
                }
            } ?: throw IOException("Sticker request timed out")
            checkOwner()
            return reply
        }

        private suspend fun installed(): List<StickerSet> {
            val snapshot = withContext(Dispatchers.Main.immediate) {
                checkOwner()
                val media = MediaDataController.getInstance(account)
                val type = MediaDataController.TYPE_IMAGE
                if (media.areStickersLoaded(type) && !media.isLoadingStickers(type)) {
                    media.getStickerSets(type).map { it.set }
                } else null
            }
            if (snapshot != null) return snapshot
            // A backup opened from chat can arrive before the local cache has loaded.
            val (result, error) = request(TL_messages_getAllStickers())
            if (error != null || result !is TL_messages_allStickers) throw IOException("Could not load stickers")
            return result.sets
        }

        private suspend fun archived(): Collection<StickerSet> {
            val sets = linkedMapOf<Long, StickerSet>()
            val offsets = hashSetOf<Long>()
            var offset = 0L
            while (offsets.add(offset)) {
                val req = TL_messages_getArchivedStickers().apply {
                    offset_id = offset
                    limit = 100
                }
                val (result, error) = request(req)
                if (error != null || result !is TL_messages_archivedStickers) {
                    throw IOException("Could not load archived stickers")
                }
                val previous = sets.size
                for (covered in result.sets) {
                    val set = covered.set
                    if (set.id !in sets) sets[set.id] = set
                }
                if (sets.size >= result.count) return sets.values
                if (previous == sets.size) break
                offset = result.sets.last().set.id
            }
            throw IOException("Incomplete sticker archive")
        }

        suspend fun export(exportSets: Boolean, exportArchived: Boolean): JsonObject {
            checkOwner()
            val result = if (exportSets) exportStickers(installed()) else JsonObject()
            if (exportArchived) result.add(ARCHIVED, encode(archived()))
            checkOwner()
            return result
        }

        suspend fun restore(obj: JsonObject, progress: AlertDialog) {
            val packs = withContext(Dispatchers.IO) { decode(obj) }
            if (packs.isEmpty()) return
            val known = archived().mapTo(hashSetOf()) { it.short_name.lowercase() }
            installed().mapTo(known) { it.short_name.lowercase() }
            var failed = false
            for (pack in packs) {
                if (!known.add(pack.name.lowercase())) continue
                val req = TL_messages_installStickerSet().apply {
                    stickerset = TL_inputStickerSetShortName().apply { short_name = pack.name }
                    archived = pack.archived
                }
                val (response, error) = request(req)
                withContext(Dispatchers.Main.immediate) {
                    checkOwner()
                    if (progress.isDismissed) throw CancellationException("Sticker dialog closed")
                    if (error != null || response !is TL_messages_stickerSetInstallResultSuccess &&
                        response !is TL_messages_stickerSetInstallResultArchive) {
                        failed = true
                        progress.setMessage(getString(R.string.ErrorOccurred) + " ${pack.title}")
                    } else {
                        val media = MediaDataController.getInstance(account)
                        val type = MediaDataController.TYPE_IMAGE
                        if (response is TL_messages_stickerSetInstallResultArchive) {
                            media.processStickerSetInstallResultArchive(null, false, type, response)
                        }
                        media.loadStickers(type, false, true, true)
                        val label = if (pack.archived) R.string.FilterArchived else R.string.InstalledEmojiSet
                        progress.setMessage(getString(label) + ": ${pack.title}")
                    }
                }
            }
            if (failed) throw IOException("Some sticker sets could not be installed")
        }
    }
}
