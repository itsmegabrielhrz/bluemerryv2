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
import id.my.bluemerry.nativeapp.util.NotifStateStore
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

        NotifStateStore.ensureUser(applicationContext, cachedMe.id)

        // If baseline was never established yet, sync cursors silently without replaying old notifications
        if (!NotifStateStore.isBaselineInitialized(applicationContext)) {
            val initRes = api.pollRealtime(0L, 0L, 0L)
            if (initRes.ok && initRes.data != null) {
                val pr = initRes.data
                val maxMsg = maxOf(pr.latestMsgId, pr.messages.maxOfOrNull { it.id } ?: 0L)
                val maxNotif = maxOf(pr.latestNotifId, pr.notifications.maxOfOrNull { it.id } ?: 0L)
                NotifStateStore.markBaselineInitialized(applicationContext, maxMsg, maxNotif)
            }
            return Result.success()
        }

        val lastMsgId = NotifStateStore.getLastSeenMsgId(applicationContext)
        val lastNotifId = NotifStateStore.getLastSeenNotifId(applicationContext)

        val res = api.pollRealtime(lastMsgId, lastNotifId, 0L)
        if (!res.ok || res.data == null) return Result.success()
        val pr = res.data

        var maxMsg = maxOf(lastMsgId, pr.latestMsgId)
        for (m in pr.messages) {
            if (m.id > maxMsg) maxMsg = m.id
            // Skip own messages, messages already read (on PC/Web/APK), or already alerted
            if (m.senderId == cachedMe.id) continue
            if (m.isRead) {
                NotifStateStore.markConversationRead(applicationContext, m.conversationId, m.id)
                continue
            }
            if (NotifStateStore.isMessageReadOrShown(applicationContext, m.conversationId, m.id)) continue

            NotifStateStore.markMsgShown(applicationContext, m.id)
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

        var maxNotif = maxOf(lastNotifId, pr.latestNotifId)
        for (n in pr.notifications) {
            if (n.id > maxNotif) maxNotif = n.id
            // Skip read notifications, chat/ping duplicates (already handled via pr.messages), or already shown
            if (n.isRead || n.type == "message" || n.type == "ping") continue
            if (NotifStateStore.isNotifReadOrShown(applicationContext, n.id)) continue

            NotifStateStore.markNotifShown(applicationContext, n.id)
            ChatNotificationHelper.showGeneralNotification(
                context = applicationContext,
                notifId = n.id,
                title = n.title,
                body = n.body
            )
        }

        NotifStateStore.advanceMsgId(applicationContext, maxMsg)
        NotifStateStore.advanceNotifId(applicationContext, maxNotif)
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
