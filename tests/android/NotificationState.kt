import java.util.concurrent.ConcurrentHashMap

class Prefs {
    private val values = HashMap<String, String>()
    fun getString(key: String, fallback: String?) = values[key] ?: fallback
    fun edit(commit: Boolean, action: Prefs.() -> Unit) { check(commit); action() }
    fun remove(key: String) { values.remove(key) }
    fun putString(key: String, value: String) { values[key] = value }
}
class Context {
    companion object { const val MODE_PRIVATE = 0; const val NOTIFICATION_SERVICE = "notifications" }
    val prefs = Prefs()
    fun getSharedPreferences(name: String, mode: Int) = prefs
    fun getSystemService(name: String) = NotificationManager()
}
object ApplicationLoader { val applicationContext = Context() }
class NotificationManager {
    class Entry(val id: Int, val tag: String?)
    val activeNotifications = emptyList<Entry>()
}
class LongSparseArray<T> {
    private val values = sortedMapOf<Long, T>()
    fun clear() = values.clear()
    fun size() = values.size
    fun get(key: Long): T? = values[key]
    fun put(key: Long, value: T) { values[key] = value }
    fun remove(key: Long) { values.remove(key) }
    fun keyAt(index: Int) = values.keys.elementAt(index)
    fun valueAt(index: Int) = values.values.elementAt(index)
    fun indexOfKey(key: Long) = values.keys.indexOf(key)
    fun indexOfValue(value: T) = values.values.indexOf(value)
}
class MessageObject(@JvmField val id: Int, val dialogId: Long) {
    class Owner { @JvmField var mentioned = false; var edit_date = 0 }
    @JvmField var isReactionPush = false
    @JvmField var isStoryReactionPush = false
    @JvmField var isLiveStoryPush = false
    @JvmField val messageOwner = Owner()
    fun getId() = id
    fun getFromChatId() = dialogId
}
// HELPER
