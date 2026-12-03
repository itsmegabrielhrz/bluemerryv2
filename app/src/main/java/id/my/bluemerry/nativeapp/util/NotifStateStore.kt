package id.my.bluemerry.nativeapp.util

import android.content.Context
import id.my.bluemerry.nativeapp.BlueMerryApp

/**
 * Thread-safe, persistent single source of truth for notification watermarks & read/shown state.
 * Shared by both foreground polling (BlueMerryViewModel) and background polling (BackgroundNotifWorker)
 * so notifications that were already read or shown NEVER reappear.
 */
object NotifStateStore {

    private const val KEY_OWNER_USER_ID = "notif_owner_user_id"
    private const val KEY_BASELINE_INIT = "notif_baseline_initialized"
    private const val KEY_LAST_MSG_ID = "last_seen_msg_id"
    private const val KEY_LAST_NOTIF_ID = "last_seen_notif_id"
    private const val KEY_SHOWN_MSG_IDS = "notif_shown_msg_ids_csv"
    private const val KEY_SHOWN_NOTIF_IDS = "notif_shown_notif_ids_csv"
    private const val KEY_READ_NOTIF_IDS = "notif_read_notif_ids_csv"
    private const val KEY_CONV_READ_PREFIX = "conv_last_read_msg_"
    private const val MAX_TRACKED_IDS = 250

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun ensureUser(context: Context, userId: Long) {
        if (userId <= 0L) return
        val p = prefs(context)
        val prev = p.getLong(KEY_OWNER_USER_ID, 0L)
        if (prev != 0L && prev != userId) {
            clearAllLocked(p)
        }
        if (prev != userId) {
            p.edit().putLong(KEY_OWNER_USER_ID, userId).commit()
        }
    }

    @Synchronized
    fun clearAll(context: Context) {
        clearAllLocked(prefs(context))
    }

    private fun clearAllLocked(p: android.content.SharedPreferences) {
        val ed = p.edit()
        ed.remove(KEY_OWNER_USER_ID)
        ed.remove(KEY_BASELINE_INIT)
        ed.remove(KEY_LAST_MSG_ID)
        ed.remove(KEY_LAST_NOTIF_ID)
        ed.remove(KEY_SHOWN_MSG_IDS)
        ed.remove(KEY_SHOWN_NOTIF_IDS)
        ed.remove(KEY_READ_NOTIF_IDS)
        p.all.keys.filter { it.startsWith(KEY_CONV_READ_PREFIX) }.forEach { ed.remove(it) }
        ed.commit()
    }

    @Synchronized
    fun isBaselineInitialized(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_BASELINE_INIT, false) ||
            p.getLong(KEY_LAST_MSG_ID, 0L) > 0L ||
            p.getLong(KEY_LAST_NOTIF_ID, 0L) > 0L
    }

    @Synchronized
    fun markBaselineInitialized(context: Context, maxMsgId: Long = 0L, maxNotifId: Long = 0L) {
        val p = prefs(context)
        val curMsg = p.getLong(KEY_LAST_MSG_ID, 0L)
        val curNotif = p.getLong(KEY_LAST_NOTIF_ID, 0L)
        p.edit()
            .putBoolean(KEY_BASELINE_INIT, true)
            .putLong(KEY_LAST_MSG_ID, maxOf(curMsg, maxMsgId))
            .putLong(KEY_LAST_NOTIF_ID, maxOf(curNotif, maxNotifId))
            .commit()
    }

    @Synchronized
    fun getLastSeenMsgId(context: Context): Long = prefs(context).getLong(KEY_LAST_MSG_ID, 0L)

    @Synchronized
    fun getLastSeenNotifId(context: Context): Long = prefs(context).getLong(KEY_LAST_NOTIF_ID, 0L)

    @Synchronized
    fun advanceMsgId(context: Context, msgId: Long): Long {
        val p = prefs(context)
        val cur = p.getLong(KEY_LAST_MSG_ID, 0L)
        val next = maxOf(cur, msgId)
        if (next > cur) {
            p.edit()
                .putLong(KEY_LAST_MSG_ID, next)
                .putBoolean(KEY_BASELINE_INIT, true)
                .commit()
        }
        return next
    }

    @Synchronized
    fun advanceNotifId(context: Context, notifId: Long): Long {
        val p = prefs(context)
        val cur = p.getLong(KEY_LAST_NOTIF_ID, 0L)
        val next = maxOf(cur, notifId)
        if (next > cur) {
            p.edit()
                .putLong(KEY_LAST_NOTIF_ID, next)
                .putBoolean(KEY_BASELINE_INIT, true)
                .commit()
        }
        return next
    }

    @Synchronized
    fun markConversationRead(context: Context, conversationId: Long, upToMsgId: Long) {
        if (conversationId <= 0L) return
        val p = prefs(context)
        val key = KEY_CONV_READ_PREFIX + conversationId
        val curConv = p.getLong(key, 0L)
        val curGlobal = p.getLong(KEY_LAST_MSG_ID, 0L)
        val nextConv = maxOf(curConv, upToMsgId)
        val nextGlobal = maxOf(curGlobal, upToMsgId)
        p.edit()
            .putLong(key, nextConv)
            .putLong(KEY_LAST_MSG_ID, nextGlobal)
            .putBoolean(KEY_BASELINE_INIT, true)
            .commit()
    }

    @Synchronized
    fun isMessageReadOrShown(context: Context, conversationId: Long, msgId: Long): Boolean {
        if (msgId <= 0L) return true
        val p = prefs(context)
        val convReadMax = p.getLong(KEY_CONV_READ_PREFIX + conversationId, 0L)
        if (msgId <= convReadMax) return true
        val shown = loadIdSet(p, KEY_SHOWN_MSG_IDS)
        return msgId in shown
    }

    @Synchronized
    fun markMsgShown(context: Context, msgId: Long) {
        if (msgId <= 0L) return
        val p = prefs(context)
        val set = loadIdSet(p, KEY_SHOWN_MSG_IDS)
        set.add(msgId)
        saveIdSet(p, KEY_SHOWN_MSG_IDS, set)
    }

    @Synchronized
    fun isNotifReadOrShown(context: Context, notifId: Long): Boolean {
        if (notifId <= 0L) return true
        val p = prefs(context)
        if (notifId in loadIdSet(p, KEY_READ_NOTIF_IDS)) return true
        if (notifId in loadIdSet(p, KEY_SHOWN_NOTIF_IDS)) return true
        return false
    }

    @Synchronized
    fun isNotifLocallyRead(context: Context, notifId: Long): Boolean {
        if (notifId <= 0L) return false
        return notifId in loadIdSet(prefs(context), KEY_READ_NOTIF_IDS)
    }

    @Synchronized
    fun markNotifShown(context: Context, notifId: Long) {
        if (notifId <= 0L) return
        val p = prefs(context)
        val set = loadIdSet(p, KEY_SHOWN_NOTIF_IDS)
        set.add(notifId)
        saveIdSet(p, KEY_SHOWN_NOTIF_IDS, set)
    }

    @Synchronized
    fun markNotifIdsRead(context: Context, notifIds: Collection<Long>) {
        if (notifIds.isEmpty()) return
        val p = prefs(context)
        val readSet = loadIdSet(p, KEY_READ_NOTIF_IDS)
        val shownSet = loadIdSet(p, KEY_SHOWN_NOTIF_IDS)
        var maxId = p.getLong(KEY_LAST_NOTIF_ID, 0L)
        for (id in notifIds) {
            if (id > 0L) {
                readSet.add(id)
                shownSet.add(id)
                if (id > maxId) maxId = id
            }
        }
        p.edit()
            .putLong(KEY_LAST_NOTIF_ID, maxId)
            .putString(KEY_READ_NOTIF_IDS, trimAndJoin(readSet))
            .putString(KEY_SHOWN_NOTIF_IDS, trimAndJoin(shownSet))
            .putBoolean(KEY_BASELINE_INIT, true)
            .commit()
    }

    private fun loadIdSet(p: android.content.SharedPreferences, key: String): MutableSet<Long> {
        val raw = p.getString(key, null).orEmpty()
        if (raw.isBlank()) return LinkedHashSet()
        val out = LinkedHashSet<Long>()
        raw.split(',').forEach { token ->
            token.trim().toLongOrNull()?.let { if (it > 0L) out.add(it) }
        }
        return out
    }

    private fun saveIdSet(p: android.content.SharedPreferences, key: String, set: MutableSet<Long>) {
        p.edit().putString(key, trimAndJoin(set)).commit()
    }

    private fun trimAndJoin(set: Set<Long>): String {
        val sorted = if (set.size > MAX_TRACKED_IDS) {
            set.sortedDescending().take(MAX_TRACKED_IDS)
        } else {
            set.toList()
        }
        return sorted.joinToString(",")
    }
}
