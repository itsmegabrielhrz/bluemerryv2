package id.my.bluemerry.nativeapp.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.my.bluemerry.nativeapp.MainActivity
import id.my.bluemerry.nativeapp.R

object AppForegroundTracker {
    @Volatile
    var isForeground: Boolean = false
}

object ChatNotificationHelper {

    const val CHANNEL_CHAT = "bm_chat_messages"
    const val CHANNEL_PING = "bm_ping_alerts"
    const val CHANNEL_GENERAL = "bm_general_notifs"
    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val chatCh = NotificationChannel(
            CHANNEL_CHAT,
            "Pesan Chat BlueMerry",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi pesan masuk di BlueMerry Messenger"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 140, 80, 140)
        }

        val pingCh = NotificationChannel(
            CHANNEL_PING,
            "Peringatan PING! BlueMerry",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi PING! ikonik dari teman"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 200, 90, 200, 90, 200)
        }

        val genCh = NotificationChannel(
            CHANNEL_GENERAL,
            "Notifikasi Umum BlueMerry",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Permintaan kontak, pembayaran QRIS, dan info keamanan"
        }

        nm.createNotificationChannel(chatCh)
        nm.createNotificationChannel(pingCh)
        nm.createNotificationChannel(genCh)
    }

    private fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return true
    }

    private fun chatNotifId(conversationId: Long): Int = 30000 + (conversationId % 5000).toInt()
    private fun pingNotifId(conversationId: Long): Int = 40000 + (conversationId % 5000).toInt()
    private fun generalNotifId(notifId: Long): Int = 50000 + (notifId % 5000).toInt()

    fun cancelConversationNotifications(context: Context, conversationId: Long) {
        if (conversationId <= 0L) return
        try {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(chatNotifId(conversationId))
            nm.cancel(pingNotifId(conversationId))
        } catch (_: Throwable) {
        }
    }

    fun cancelGeneralNotification(context: Context, notifId: Long) {
        if (notifId <= 0L) return
        try {
            NotificationManagerCompat.from(context).cancel(generalNotifId(notifId))
        } catch (_: Throwable) {
        }
    }

    fun cancelAllAppNotifications(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancelAll()
        } catch (_: Throwable) {
        }
    }

    fun showChatMessageNotification(
        context: Context,
        conversationId: Long,
        senderName: String,
        body: String,
        isPing: Boolean = false
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val pi = PendingIntent.getActivity(
            context,
            (conversationId.toInt() and 0x7FFF) + (if (isPing) 50000 else 10000),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isPing) CHANNEL_PING else CHANNEL_CHAT
        val title = if (isPing) "⚡ PING! dari $senderName" else senderName
        val content = if (isPing) "Mengirim PING! kepada Anda" else body.ifBlank { "Pesan baru" }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pi)

        val notifId = if (isPing) pingNotifId(conversationId) else chatNotifId(conversationId)
        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showGeneralNotification(
        context: Context,
        notifId: Long,
        title: String,
        body: String
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val pi = PendingIntent.getActivity(
            context,
            (notifId.toInt() and 0x7FFF) + 60000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_notif_small)
            .setContentTitle(title.ifBlank { "BlueMerry Messenger" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)

        try {
            NotificationManagerCompat.from(context).notify(generalNotifId(notifId), builder.build())
        } catch (_: SecurityException) {
        }
    }
}
