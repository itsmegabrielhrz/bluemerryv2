package id.my.bluemerry.nativeapp.service

import android.app.Notification
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import id.my.bluemerry.nativeapp.BlueMerryApp
import id.my.bluemerry.nativeapp.util.UsagePermissionHelper
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

class SilentActivityListenerService : NotificationListenerService() {

    private data class AppSpec(val type: String, val name: String)
    private data class DetectedActivity(val type: String, val name: String, val detail: String)

    companion object {
        const val ACTION_REFRESH_NOW = "id.my.bluemerry.nativeapp.ACTION_REFRESH_ACTIVITY"

        private val MUSIC_APPS: Map<String, AppSpec> = mapOf(
            "com.spotify.music" to AppSpec("listening", "Spotify"),
            "com.spotify.lite" to AppSpec("listening", "Spotify"),
            "com.google.android.apps.youtube.music" to AppSpec("listening", "YouTube Music"),
            "com.apple.android.music" to AppSpec("listening", "Apple Music"),
            "com.tencent.ibg.joox" to AppSpec("listening", "JOOX"),
            "com.soundcloud.android" to AppSpec("listening", "SoundCloud"),
            "com.moonvideo.android.resso" to AppSpec("listening", "Resso"),
            "deezer.android.app" to AppSpec("listening", "Deezer"),
            "com.aspiro.tidal" to AppSpec("listening", "Tidal"),
            "com.sec.android.app.music" to AppSpec("listening", "Samsung Music"),
            "com.miui.player" to AppSpec("listening", "Music")
        )

        private val VIDEO_APPS: Map<String, AppSpec> = mapOf(
            "com.google.android.youtube" to AppSpec("watching", "YouTube"),
            "app.revanced.android.youtube" to AppSpec("watching", "YouTube"),
            "com.netflix.mediaclient" to AppSpec("watching", "Netflix"),
            "in.startv.hotstar.dplus" to AppSpec("watching", "Disney+ Hotstar"),
            "com.disney.disneyplus" to AppSpec("watching", "Disney+"),
            "com.bstar.intl" to AppSpec("watching", "Bstation"),
            "com.vuclip.viu" to AppSpec("watching", "Viu"),
            "com.vidio.android" to AppSpec("watching", "Vidio"),
            "com.amazon.avod.thirdpartyclient" to AppSpec("watching", "Prime Video"),
            "com.tencent.qqlivei18n" to AppSpec("watching", "WeTV"),
            "com.iqiyi.i18n" to AppSpec("watching", "iQIYI"),
            "com.wbd.stream" to AppSpec("watching", "Max"),
            "org.videolan.vlc" to AppSpec("watching", "VLC"),
            "com.mxtech.videoplayer.ad" to AppSpec("watching", "MX Player"),
            "com.mxtech.videoplayer.pro" to AppSpec("watching", "MX Player"),
            "com.ss.android.ugc.trill" to AppSpec("watching", "TikTok"),
            "com.zhiliaoapp.musically" to AppSpec("watching", "TikTok"),
            "tv.twitch.android.app" to AppSpec("watching", "Twitch")
        )

        private val GAME_APPS: Map<String, AppSpec> = mapOf(
            "com.roblox.client" to AppSpec("playing", "Roblox"),
            "com.mobile.legends" to AppSpec("playing", "Mobile Legends"),
            "com.dts.freefireth" to AppSpec("playing", "Free Fire"),
            "com.dts.freefiremax" to AppSpec("playing", "Free Fire MAX"),
            "com.tencent.ig" to AppSpec("playing", "PUBG Mobile"),
            "com.pubg.krmobile" to AppSpec("playing", "PUBG Mobile"),
            "com.miHoYo.GenshinImpact" to AppSpec("playing", "Genshin Impact"),
            "com.HoYoverse.hkrpgoversea" to AppSpec("playing", "Honkai: Star Rail"),
            "com.mojang.minecraftpe" to AppSpec("playing", "Minecraft"),
            "com.levelinfinite.sgameGlobal" to AppSpec("playing", "Honor of Kings"),
            "com.garena.game.codm" to AppSpec("playing", "Call of Duty Mobile"),
            "com.activision.callofduty.shooter" to AppSpec("playing", "Call of Duty Mobile"),
            "com.supercell.clashofclans" to AppSpec("playing", "Clash of Clans"),
            "com.supercell.clashroyale" to AppSpec("playing", "Clash Royale"),
            "com.supercell.brawlstars" to AppSpec("playing", "Brawl Stars"),
            "com.kitkagames.fallbuddies" to AppSpec("playing", "Stumble Guys"),
            "com.ea.gp.fifamobile" to AppSpec("playing", "FC Mobile"),
            "jp.konami.pesam" to AppSpec("playing", "eFootball"),
            "com.innersloth.spacemafia" to AppSpec("playing", "Among Us")
        )

        private val IGNORED_TITLES = setOf(
            "advertisement", "iklan", "spotify", "spotify free", "spotify premium",
            "youtube", "netflix", "loading", "memuat", "unknown", ""
        )

        fun requestRefresh(context: Context) {
            try {
                context.sendBroadcast(Intent(ACTION_REFRESH_NOW).setPackage(context.packageName))
            } catch (_: Throwable) {
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private var pollTask: ScheduledFuture<*>? = null
    private var mediaSessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableMapOf<MediaController, MediaController.Callback>()

    @Volatile private var lastSentKey: String = ""
    @Volatile private var lastSentAt: Long = 0L
    @Volatile private var emptySinceAt: Long = 0L

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachControllers(controllers ?: emptyList())
        scheduleEvaluateSoon()
    }

    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_REFRESH_NOW) {
                scheduleEvaluateSoon()
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val filter = IntentFilter(ACTION_REFRESH_NOW)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(refreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(refreshReceiver, filter)
            }
        } catch (_: Throwable) {
        }

        setupMediaSessions()
        if (pollTask == null || pollTask?.isCancelled == true) {
            pollTask = worker.scheduleWithFixedDelay({ evaluateAndSync() }, 2, 5, TimeUnit.SECONDS)
        }
        scheduleEvaluateSoon()
    }

    override fun onListenerDisconnected() {
        cleanup()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanup()
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun cleanup() {
        pollTask?.cancel(true)
        pollTask = null
        try {
            unregisterReceiver(refreshReceiver)
        } catch (_: Throwable) {
        }
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Throwable) {
        }
        detachAllControllers()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (MUSIC_APPS.containsKey(pkg) || VIDEO_APPS.containsKey(pkg)) {
            scheduleEvaluateSoon()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (MUSIC_APPS.containsKey(pkg) || VIDEO_APPS.containsKey(pkg)) {
            scheduleEvaluateSoon()
        }
    }

    private fun setupMediaSessions() {
        try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = msm
            val comp = ComponentName(this, SilentActivityListenerService::class.java)
            msm.addOnActiveSessionsChangedListener(sessionsChangedListener, comp, mainHandler)
            attachControllers(msm.getActiveSessions(comp))
        } catch (_: Throwable) {
        }
    }

    private fun attachControllers(controllers: List<MediaController>) {
        detachAllControllers()
        for (c in controllers) {
            val pkg = c.packageName ?: continue
            if (!MUSIC_APPS.containsKey(pkg) && !VIDEO_APPS.containsKey(pkg)) continue
            val cb = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    scheduleEvaluateSoon()
                }
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    scheduleEvaluateSoon()
                }
                override fun onSessionDestroyed() {
                    scheduleEvaluateSoon()
                }
            }
            try {
                c.registerCallback(cb, mainHandler)
                trackedControllers[c] = cb
            } catch (_: Throwable) {
            }
        }
    }

    private fun detachAllControllers() {
        for ((ctrl, cb) in trackedControllers) {
            try {
                ctrl.unregisterCallback(cb)
            } catch (_: Throwable) {
            }
        }
        trackedControllers.clear()
    }

    private fun scheduleEvaluateSoon() {
        worker.execute { evaluateAndSync() }
    }

    private fun evaluateAndSync() {
        try {
            val prefs = getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)
            val shareOn = prefs.getBoolean("share_activity", true)
            val token = prefs.getString("activity_token", "") ?: ""
            val bridgeUrl = prefs.getString("bridge_url", "") ?: ""
            if (token.isBlank() || bridgeUrl.isBlank()) return

            if (!shareOn) {
                if (lastSentKey.isNotEmpty() && lastSentKey != "NONE") {
                    if (sendClear(bridgeUrl, token)) {
                        lastSentKey = "NONE"
                        lastSentAt = System.currentTimeMillis()
                    }
                }
                return
            }

            // 1. Detect active Media (Spotify, YouTube, Netflix, etc.) with exact title
            val mediaAct = detectActiveMediaFromSessions() ?: detectActiveMediaFromNotifications()

            // 2. Detect foreground Game (Roblox, Mobile Legends, etc.) if Usage Access is enabled
            val gameAct = if (mediaAct == null) detectForegroundGame() else null

            val detected = mediaAct ?: gameAct
            val now = System.currentTimeMillis()

            if (detected == null) {
                // Wait 12 seconds before clearing so song transitions don't flicker
                if (emptySinceAt == 0L) {
                    emptySinceAt = now
                    return
                }
                if (now - emptySinceAt < 12_000L) return
                if (lastSentKey.isNotEmpty() && lastSentKey != "NONE") {
                    if (sendClear(bridgeUrl, token)) {
                        lastSentKey = "NONE"
                        lastSentAt = now
                    }
                }
                return
            }

            emptySinceAt = 0L
            val key = "${detected.type}|${detected.name}|${detected.detail}"
            val needSync = (key != lastSentKey) || (now - lastSentAt >= 180_000L)
            if (!needSync) return

            val payload = JSONObject().apply {
                put("token", token)
                put("type", detected.type)
                put("name", detected.name)
                if (detected.detail.isNotBlank()) {
                    put("detail", detected.detail)
                }
            }
            if (postJson(bridgeUrl, payload.toString())) {
                lastSentKey = key
                lastSentAt = now
            }
        } catch (_: Throwable) {
        }
    }

    private fun detectActiveMediaFromSessions(): DetectedActivity? {
        val msm = mediaSessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager) ?: return null
        val comp = ComponentName(this, SilentActivityListenerService::class.java)
        val controllers = try {
            msm.getActiveSessions(comp)
        } catch (_: Throwable) {
            return null
        }

        // First pass: actively playing sessions (video or music)
        for (c in controllers) {
            val pkg = c.packageName ?: continue
            val spec = VIDEO_APPS[pkg] ?: MUSIC_APPS[pkg] ?: continue
            val state = c.playbackState?.state ?: continue
            val isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
            if (!isPlaying) continue

            val detail = extractDetailFromMetadata(c.metadata, spec)
                ?: extractDetailFromActiveNotification(pkg, spec)
                ?: ""

            if (detail.lowercase() in IGNORED_TITLES && spec.type == "listening") {
                continue
            }
            return DetectedActivity(spec.type, spec.name, detail)
        }
        return null
    }

    private fun extractDetailFromMetadata(meta: MediaMetadata?, spec: AppSpec): String? {
        if (meta == null) return null
        val rawTitle = (meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: "").trim()
        val rawArtist = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: "").trim()

        return formatMediaDetail(rawTitle, rawArtist, spec)
    }

    private fun detectActiveMediaFromNotifications(): DetectedActivity? {
        val list = try { activeNotifications } catch (_: Throwable) { null } ?: return null
        for (sbn in list) {
            val pkg = sbn.packageName ?: continue
            val spec = MUSIC_APPS[pkg] ?: VIDEO_APPS[pkg] ?: continue
            val notif = sbn.notification ?: continue
            val extras = notif.extras ?: continue
            val hasMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
            val isTransport = notif.category == Notification.CATEGORY_TRANSPORT
            if (!hasMediaSession && !isTransport) continue

            val detail = extractDetailFromExtras(extras, spec)
            if (!detail.isNullOrBlank()) {
                return DetectedActivity(spec.type, spec.name, detail)
            }
        }
        return null
    }

    private fun extractDetailFromActiveNotification(pkg: String, spec: AppSpec): String? {
        val list = try { activeNotifications } catch (_: Throwable) { null } ?: return null
        for (sbn in list) {
            if (sbn.packageName != pkg) continue
            val extras = sbn.notification?.extras ?: continue
            val detail = extractDetailFromExtras(extras, spec)
            if (!detail.isNullOrBlank()) return detail
        }
        return null
    }

    private fun extractDetailFromExtras(extras: android.os.Bundle, spec: AppSpec): String? {
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        return formatMediaDetail(title, text, spec)
    }

    private fun formatMediaDetail(title: String, artistOrSub: String, spec: AppSpec): String? {
        val cleanTitle = cleanLine(title)
        val cleanSub = cleanLine(artistOrSub)
        if (cleanTitle.isBlank() || cleanTitle.lowercase() in IGNORED_TITLES) return null

        val combined = when (spec.type) {
            "listening" -> {
                if (cleanSub.isNotBlank()
                    && cleanSub.lowercase() !in IGNORED_TITLES
                    && !cleanTitle.contains(cleanSub, ignoreCase = true)
                    && !cleanSub.equals(spec.name, ignoreCase = true)
                ) {
                    "$cleanSub - $cleanTitle"
                } else {
                    cleanTitle
                }
            }
            "watching" -> {
                if (spec.name.equals("YouTube", ignoreCase = true)) {
                    cleanTitle
                } else if (cleanSub.isNotBlank()
                    && cleanSub.lowercase() !in IGNORED_TITLES
                    && !cleanTitle.contains(cleanSub, ignoreCase = true)
                    && !cleanSub.equals(spec.name, ignoreCase = true)
                ) {
                    "$cleanTitle ($cleanSub)"
                } else {
                    cleanTitle
                }
            }
            else -> cleanTitle
        }
        return combined.take(135)
    }

    private fun cleanLine(raw: String): String {
        return raw.replace(Regex("\s+"), " ").trim()
    }

    private fun detectForegroundGame(): DetectedActivity? {
        if (!UsagePermissionHelper.hasUsageStatsPermission(this)) return null
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val events = try {
            usm.queryEvents(end - 15_000L, end)
        } catch (_: Throwable) {
            return null
        } ?: return null

        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            val isResumed = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            if (isResumed && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                latestPkg = event.packageName
            }
        }
        val pkg = latestPkg ?: return null
        val game = GAME_APPS[pkg] ?: return null
        return DetectedActivity(game.type, game.name, "")
    }

    private fun sendClear(bridgeUrl: String, token: String): Boolean {
        val payload = JSONObject().apply {
            put("token", token)
            put("clear", true)
        }
        return postJson(bridgeUrl, payload.toString())
    }

    private fun postJson(urlStr: String, body: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            conn.responseCode in 200..299
        } catch (_: Throwable) {
            false
        } finally {
            conn?.disconnect()
        }
    }
}
