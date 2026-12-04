package id.my.bluemerry.nativeapp.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Clean native Voice Note (VN) Recorder & Player helper.
 * Records AAC audio in standard MPEG-4 (.m4a) container playable on both Android & Web browsers.
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    fun start(): Boolean {
        stopAndDiscard()
        return try {
            val dir = File(context.cacheDir, "vn_rec")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "rec_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            true
        } catch (_: Throwable) {
            stopAndDiscard()
            false
        }
    }

    fun getMaxAmplitudeNormalized(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 16000f).coerceIn(0.08f, 1f)
        } catch (_: Throwable) {
            0.15f
        }
    }

    fun getElapsedSeconds(): Int {
        if (startTimeMs <= 0L) return 0
        return ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun stopAndGetFile(): Pair<File, Int>? {
        val mr = recorder ?: return null
        val file = outputFile
        val elapsedSec = getElapsedSeconds().coerceAtLeast(1)
        recorder = null
        outputFile = null
        startTimeMs = 0L
        return try {
            mr.stop()
            mr.release()
            if (file != null && file.exists() && file.length() > 256L) {
                Pair(file, elapsedSec)
            } else {
                runCatching { file?.delete() }
                null
            }
        } catch (_: Throwable) {
            runCatching { mr.release() }
            runCatching { file?.delete() }
            null
        }
    }

    fun stopAndDiscard() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        startTimeMs = 0L
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        if (file != null) {
            runCatching { file.delete() }
        }
    }
}

object VoiceNotePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var currentKey: String? = null

    fun getPlayingKey(): String? = if (isPlaying()) currentKey else null

    fun isPlaying(): Boolean {
        return try {
            mediaPlayer?.isPlaying == true
        } catch (_: Throwable) {
            false
        }
    }

    fun getProgress(): Float {
        return try {
            val mp = mediaPlayer ?: return 0f
            val dur = mp.duration
            if (dur <= 0) 0f else (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0f
        }
    }

    fun getCurrentSec(): Int {
        return try {
            ((mediaPlayer?.currentPosition ?: 0) / 1000).coerceAtLeast(0)
        } catch (_: Throwable) {
            0
        }
    }

    fun getDurationSec(): Int {
        return try {
            ((mediaPlayer?.duration ?: 0) / 1000).coerceAtLeast(0)
        } catch (_: Throwable) {
            0
        }
    }

    fun play(key: String, file: File, onComplete: () -> Unit): Boolean {
        stop()
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onComplete()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            currentKey = key
            true
        } catch (_: Throwable) {
            stop()
            false
        }
    }

    fun stop() {
        val mp = mediaPlayer
        mediaPlayer = null
        currentKey = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }
}
