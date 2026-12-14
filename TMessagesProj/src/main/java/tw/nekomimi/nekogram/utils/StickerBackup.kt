package tw.nekomimi.nekogram.utils

import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.tgnet.TLRPC.StickerSet
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/** One screen and one signed-in owner, including the time spent in the document picker. */
class StickerBackup(private val fragment: BaseFragment) {
    private val session = StickersUtil.Session(fragment.currentAccount, fragment)
    private var active: AlertDialog? = null
    private var job: Job? = null

    private class TooLarge : IOException()

    private fun available() = session.isCurrent() && !fragment.isPaused && fragment.parentActivity != null

    fun cancel() {
        val dialog = active ?: return
        active = null
        job?.cancel()
        job = null
        dialog.dismiss()
    }

    fun importFile(file: File, exitOnFail: Boolean) = restore(exitOnFail) {
        require(file.isFile && (exitOnFail || file.extension.equals("json", ignoreCase = true)))
        file.inputStream()
    }

    fun importUri(uri: Uri) = restore(false) {
        ApplicationLoader.applicationContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open sticker backup")
    }

    private fun restore(exitOnFail: Boolean, open: () -> InputStream) = start(exitOnFail) { progress ->
        val data = withContext(Dispatchers.IO) {
            val maxBytes = 3 * 1024 * 1024
            val bytes = ByteArrayOutputStream()
            open().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buffer, 0, minOf(buffer.size, maxBytes + 1 - bytes.size()))
                    if (n < 0) break
                    if (n == 0) throw IOException("Empty read from sticker backup")
                    if (bytes.size() + n > maxBytes) throw TooLarge()
                    bytes.write(buffer, 0, n)
                }
            }
            currentCoroutineContext().ensureActive()
            requireNotNull(Gson().fromJson(bytes.toString("UTF-8"), JsonObject::class.java))
        }
        session.restore(data, progress)
    }

    fun export(exportSets: Boolean, exportArchived: Boolean) {
        if (exportSets || exportArchived) share { session.export(exportSets, exportArchived) }
    }

    fun exportSelected(sets: Collection<StickerSet>) {
        if (sets.isNotEmpty()) share { StickersUtil.exportStickers(sets) }
    }

    private fun share(build: suspend () -> JsonObject) = start(false) {
        val data = build()
        var pending: File? = null
        try {
            val file = withContext(Dispatchers.IO) {
                val cache = File.createTempFile("stickers-", ".nekox-stickers.json", AndroidUtilities.getCacheDir())
                pending = cache
                cache.writeText(data.toString())
                cache
            }
            if (available()) {
                ShareUtil.shareFile(fragment.parentActivity, file)
                // The receiving activity still needs the cache file after startActivity returns.
                pending = null
            }
        } finally {
            pending?.let { file -> AppScope.io.launch { file.delete() } }
        }
    }

    private fun start(exitOnFail: Boolean, action: suspend (AlertDialog) -> Unit) {
        if (!available()) return
        cancel()
        val progress = AlertDialog.Builder(fragment.parentActivity)
            .setMessage(getString(R.string.Loading))
            .setNegativeButton(getString(R.string.Cancel), null)
            .setOnPreDismissListener { if (active === it) cancel() }
            .create()
        if (fragment.showDialog(progress) == null) return
        active = progress
        job = AppScope.io.launch(Dispatchers.Main) {
            var error = 0
            try {
                if (available()) action(progress)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = when (e) {
                    is TooLarge -> R.string.ImportFileTooLarge
                    is JsonParseException, is IllegalArgumentException -> R.string.InvalidStickersFile
                    else -> R.string.ErrorOccurred
                }
            } finally {
                if (active === progress) {
                    active = null
                    job = null
                    progress.dismiss()
                    if (error != 0 && available()) {
                        val message = getString(error).trimEnd().removeSuffix(":")
                        fragment.showDialog(AlertDialog.Builder(fragment.parentActivity)
                            .setMessage(message)
                            .setPositiveButton(getString(R.string.OK)) { _, _ ->
                                if (exitOnFail && available()) fragment.finishFragment()
                            }.create())
                    }
                }
            }
        }
    }
}
