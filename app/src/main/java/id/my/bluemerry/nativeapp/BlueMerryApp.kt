package id.my.bluemerry.nativeapp

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import com.onesignal.OneSignal
import id.my.bluemerry.nativeapp.data.network.BlueMerryApiClient
import id.my.bluemerry.nativeapp.service.BackgroundNotifWorker
import id.my.bluemerry.nativeapp.service.SpotifyBroadcastTracker
import id.my.bluemerry.nativeapp.util.ChatNotificationHelper

class BlueMerryApp : Application(), ImageLoaderFactory {

    lateinit var api: BlueMerryApiClient
        private set

    companion object {
        const val PREFS_NAME = "bm_native_prefs"
    }

    override fun onCreate() {
        super.onCreate()
        api = BlueMerryApiClient(this)
        removeLegacyDetectorNotificationChannel()
        ChatNotificationHelper.ensureChannels(this)
        BackgroundNotifWorker.schedule(this)
        SpotifyBroadcastTracker.register(this)

        val appId = BuildConfig.ONESIGNAL_APP_ID.trim()
        if (appId.isNotEmpty()) {
            try {
                OneSignal.initWithContext(this, appId)
            } catch (_: Throwable) {
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { api.okHttp }
            .components {
                add(SvgDecoder.Factory())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    private fun removeLegacyDetectorNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val nm = getSystemService(NotificationManager::class.java) ?: return
                nm.deleteNotificationChannel("bm_native_activity_detector")
                nm.deleteNotificationChannel("bm_activity_detector")
                nm.cancel(2501)
                nm.cancel(2502)
            } catch (_: Throwable) {
            }
        }
    }
}
