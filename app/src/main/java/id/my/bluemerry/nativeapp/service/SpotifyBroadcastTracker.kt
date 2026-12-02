package id.my.bluemerry.nativeapp.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import id.my.bluemerry.nativeapp.BlueMerryApp
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Play-Protect-safe media broadcast listener.
 * Receives song title updates from Spotify when "Device Broadcast Status" is enabled
 * in Spotify Settings — requires ZERO sensitive permissions and ZERO notifications.
 */
object SpotifyBroadcastTracker {

    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var registered = false
    @Volatile private var currentTrack: String = ""
    @Volatile private var currentArtist: String = ""
    @Volatile private var isPlaying: Boolean = false
    @Volatile private var lastSentKey: String = ""

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val ctx = context?.applicationContext ?: return
            val action = intent?.action ?: return

            when (action) {
                "com.spotify.music.metadatachanged" -> {
                    currentTrack = clean(intent.getStringExtra("track").orEmpty())
                    currentArtist = clean(intent.getStringExtra("artist").orEmpty())
                    if (currentTrack.isNotBlank()) {
                        isPlaying = true
                        syncAsync(ctx)
                    }
                }
                "com.spotify.music.playbackstatechanged" -> {
                    isPlaying = intent.getBooleanExtra("playing", false)
                    syncAsync(ctx)
                }
                "com.android.music.metachanged" -> {
                    val tr = clean(intent.getStringExtra("track").orEmpty())
                    val ar = clean(intent.getStringExtra("artist").orEmpty())
                    if (tr.isNotBlank()) {
                        currentTrack = tr
                        currentArtist = ar
                        isPlaying = intent.getBooleanExtra("playing", true)
                        syncAsync(ctx)
                    }
                }
                "com.android.music.playstatechanged" -> {
                    isPlaying = intent.getBooleanExtra("playing", false)
                    syncAsync(ctx)
                }
            }
        }
    }

    fun register(context: Context) {
        if (registered) return
        val appCtx = context.applicationContext
        val filter = IntentFilter().apply {
            addAction("com.spotify.music.metadatachanged")
            addAction("com.spotify.music.playbackstatechanged")
            addAction("com.android.music.metachanged")
            addAction("com.android.music.playstatechanged")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                appCtx.registerReceiver(receiver, filter)
            }
            registered = true
        } catch (_: Throwable) {
        }
    }

    fun clearCachedState() {
        lastSentKey = ""
    }

    private fun syncAsync(context: Context) {
        val playingNow = isPlaying
        val track = currentTrack
        val artist = currentArtist

        worker.execute {
            try {
                val prefs = context.getSharedPreferences(BlueMerryApp.PREFS_NAME, Context.MODE_PRIVATE)
                val shareOn = prefs.getBoolean("share_activity", true)
                val token = prefs.getString("activity_token", "") ?: ""
                val bridgeUrl = prefs.getString("bridge_url", "") ?: ""
                if (token.isBlank() || bridgeUrl.isBlank()) return@execute

                if (!shareOn || !playingNow || track.isBlank()) {
                    if (lastSentKey.isNotEmpty() && lastSentKey != "NONE") {
                        val clearPayload = JSONObject().apply {
                            put("token", token)
                            put("clear", true)
                        }
                        if (postJson(bridgeUrl, clearPayload.toString())) {
                            lastSentKey = "NONE"
                        }
                    }
                    return@execute
                }

                val detail = if (artist.isNotBlank() && !track.contains(artist, ignoreCase = true)) {
                    "$artist - $track"
                } else {
                    track
                }.take(135)

                val key = "listening|Spotify|$detail"
                if (key == lastSentKey) return@execute

                val payload = JSONObject().apply {
                    put("token", token)
                    put("type", "listening")
                    put("name", "Spotify")
                    put("detail", detail)
                }
                if (postJson(bridgeUrl, payload.toString())) {
                    lastSentKey = key
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun clean(raw: String): String {
        return raw.replace(Regex("\\s+"), " ").trim()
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
