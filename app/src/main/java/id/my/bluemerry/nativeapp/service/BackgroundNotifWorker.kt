package id.my.bluemerry.nativeapp.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.my.bluemerry.nativeapp.BlueMerryApp
import id.my.bluemerry.nativeapp.util.AppForegroundTracker
import id.my.bluemerry.nativeapp.util.ChatNotificationHelper
import java.util.concurrent.TimeUnit

class BackgroundNotifWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (AppForegroundTracker.isForeground) return Result.success()
        val app = applicationContext as? BlueMerryApp ?: return Result.success()
        val api = app.api
        val cachedMe = api.loadCachedSession() ?: return Result.success()
        if (!api.cookieJar.hasSessionCookies()) return Result.success()

        val prefs = applicationContext.getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)
        val lastMsgId = prefs.getLong("last_seen_msg_id", 0L)
        val lastNotifId = prefs.getLong("last_seen_notif_id", 0L)

        val res = api.pollRealtime(lastMsgId, lastNotifId, 0L)
        if (!res.ok || res.data == null) return Result.success()
        val pr = res.data

        var maxMsg = lastMsgId
        for (m in pr.messages) {
            if (m.id > maxMsg) maxMsg = m.id
            if (m.senderId != cachedMe.id) {
                val preview = when {
                    m.msgType == "ping" -> "⚡ PING!"
                    m.msgType == "sticker" -> "🎨 Mengirim stiker"
                    m.attachment != null -> "📎 ${m.attachment.originalName}"
                    else -> m.body
                }
                ChatNotificationHelper.showChatMessageNotification(
                    context = applicationContext,
                    conversationId = m.conversationId,
                    senderName = m.senderName,
                    body = preview,
                    isPing = m.msgType == "ping"
                )
            }
        }

        var maxNotif = lastNotifId
        for (n in pr.notifications) {
            if (n.id > maxNotif) maxNotif = n.id
            if (!n.isRead) {
                ChatNotificationHelper.showGeneralNotification(
                    context = applicationContext,
                    notifId = n.id,
                    title = n.title,
                    body = n.body
                )
            }
        }

        if (maxMsg > lastMsgId || maxNotif > lastNotifId) {
            prefs.edit()
                .putLong("last_seen_msg_id", maxMsg)
                .putLong("last_seen_notif_id", maxNotif)
                .apply()
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "bluemerry_bg_notif_poll"

        fun schedule(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val req = PeriodicWorkRequestBuilder<BackgroundNotifWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            } catch (_: Throwable) {
            }
        }
    }
}
