package com.example.ran_training.data.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.ran_training.domain.repository.AudioRecorder
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Android [MediaRecorder]-based local audio recorder saving `.m4a` files into
 * app-private `filesDir/recordings/`. Compatible with API 26+.
 */
class AndroidAudioRecorder(
    private val context: Context
) : AudioRecorder {

    private val lock = Any()
    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recording: Boolean = false

    private val recordingsDir: File
        get() = File(context.filesDir, RECORDINGS_DIR_NAME).apply { mkdirs() }

    override fun isRecording(): Boolean = synchronized(lock) { recording }

    override fun startRecording(outputFileName: String): Result<String> = synchronized(lock) {
        if (recording) {
            return Result.failure(IllegalStateException("Recording is already in progress."))
        }

        val sanitized = sanitizeFileName(outputFileName)
        val fileName = if (sanitized.endsWith(".m4a", ignoreCase = true)) {
            sanitized
        } else {
            "$sanitized.m4a"
        }
        val outputFile = File(recordingsDir, fileName)

        return runCatching {
            val recorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(AUDIO_BIT_RATE)
                setAudioSamplingRate(AUDIO_SAMPLE_RATE)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            currentOutputFile = outputFile
            recording = true
            outputFile.absolutePath
        }.onFailure {
            cleanupRecorderInternal(deleteFile = true, targetFile = outputFile)
        }
    }

    override fun stopRecording(): Result<String?> = synchronized(lock) {
        if (!recording || mediaRecorder == null) {
            return Result.success(null)
        }

        val file = currentOutputFile
        return runCatching {
            mediaRecorder?.stop()
            file?.absolutePath
        }.also {
            releaseRecorderOnly()
            recording = false
            currentOutputFile = null
        }.onFailure {
            // MediaRecorder.stop() throws RuntimeException if recording was too short;
            // clean up any corrupt partial file.
            if (file != null && file.exists()) {
                runCatching { file.delete() }
            }
        }
    }

    override fun cancelRecording() {
        synchronized(lock) {
            val file = currentOutputFile
            if (recording) {
                runCatching { mediaRecorder?.stop() }
            }
            cleanupRecorderInternal(deleteFile = true, targetFile = file)
        }
    }

    override fun release() {
        synchronized(lock) {
            if (recording) {
                runCatching { mediaRecorder?.stop() }
            }
            releaseRecorderOnly()
            recording = false
            currentOutputFile = null
        }
    }

    /**
     * Deletes a specific recording file if it resides inside the app's recordings directory.
     */
    fun deleteRecording(path: String): Boolean {
        if (path.isBlank()) return false
        return runCatching {
            val file = File(path)
            val dirCanonical = recordingsDir.canonicalPath
            val fileCanonical = file.canonicalPath
            if (fileCanonical.startsWith(dirCanonical) && file.exists()) {
                file.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    /**
     * Removes recordings older than [maxAgeDays] from app-private storage.
     * Returns the count of deleted files.
     */
    fun cleanupOldRecordings(maxAgeDays: Int): Int {
        if (maxAgeDays < 0) return 0
        val cutoffMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(maxAgeDays.toLong())
        val activePath = synchronized(lock) { currentOutputFile?.absolutePath }
        val files = recordingsDir.listFiles() ?: return 0
        var deletedCount = 0
        for (file in files) {
            if (file.isFile && file.absolutePath != activePath && file.lastModified() < cutoffMs) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deletedCount++
                }
            }
        }
        return deletedCount
    }

    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    private fun cleanupRecorderInternal(deleteFile: Boolean, targetFile: File?) {
        releaseRecorderOnly()
        recording = false
        currentOutputFile = null
        if (deleteFile && targetFile != null && targetFile.exists()) {
            runCatching { targetFile.delete() }
        }
    }

    private fun releaseRecorderOnly() {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')
        return cleaned.ifEmpty { "recording_${System.currentTimeMillis()}" }
    }

    companion object {
        private const val RECORDINGS_DIR_NAME = "recordings"
        private const val AUDIO_BIT_RATE = 64_000
        private const val AUDIO_SAMPLE_RATE = 22_050
    }
}
