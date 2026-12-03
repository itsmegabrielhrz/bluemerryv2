package id.my.bluemerry.nativeapp.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ApkDownloadResult(
    val ok: Boolean,
    val apkFile: File? = null,
    val error: String = ""
)

object ApkUpdateInstaller {

    private val downloadClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionName: String,
        onProgress: (Int) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates")
            if (!updatesDir.exists()) {
                updatesDir.mkdirs()
            } else {
                // Clean old cached APKs so storage never bloats and filenames never collide
                updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            }

            val safeVer = versionName.replace(Regex("[^0-9A-Za-z._-]"), "_").ifBlank { "latest" }
            val tempFile = File(updatesDir, "BlueMerry-v$safeVer.apk.part")
            val finalFile = File(updatesDir, "BlueMerry-v$safeVer.apk")

            val req = Request.Builder()
                .url(downloadUrl)
                .get()
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .build()

            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext ApkDownloadResult(false, error = "Gagal mengunduh APK (HTTP ${resp.code})")
                }
                val body = resp.body ?: return@withContext ApkDownloadResult(false, error = "Respons unduhan APK kosong.")
                val totalBytes = body.contentLength()
                var downloaded = 0L
                var lastPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { out ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    withContext(Dispatchers.Main) { onProgress(pct) }
                                }
                            }
                        }
                        out.flush()
                    }
                }
            }

            if (!tempFile.exists() || tempFile.length() < 1024L) {
                runCatching { tempFile.delete() }
                return@withContext ApkDownloadResult(false, error = "Berkas APK terunduh tidak valid atau rusak.")
            }

            // Basic ZIP/APK magic header check ('P', 'K')
            val header = ByteArray(2)
            tempFile.inputStream().use { it.read(header) }
            if (header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                runCatching { tempFile.delete() }
                return@withContext ApkDownloadResult(
                    false,
                    error = "Tautan tidak mengarah ke file APK langsung (bukan arsip APK yang valid)."
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            withContext(Dispatchers.Main) { onProgress(100) }
            ApkDownloadResult(true, apkFile = finalFile)
        } catch (e: Throwable) {
            ApkDownloadResult(false, error = "Gagal mengunduh update: ${e.message ?: "Periksa koneksi internet"}")
        }
    }

    fun launchPackageInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
