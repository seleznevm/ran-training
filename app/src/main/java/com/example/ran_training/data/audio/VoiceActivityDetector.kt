package com.example.ran_training.data.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Lightweight, 100% offline Voice Activity Detector (VAD) using PCM 16-bit AudioRecord.
 *
 * Detects:
 * - Speech onset (RMS above threshold for >= [MIN_SPEECH_ONSET_MS]) -> triggers auto-start
 * - Trailing silence (RMS below threshold for >= [TRAILING_SILENCE_STOP_MS] after active speech) -> triggers auto-stop
 */
class VoiceActivityDetector {

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _isSpeechDetected = MutableStateFlow(false)
    val isSpeechDetected: StateFlow<Boolean> = _isSpeechDetected.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    fun startMonitoring(
        scope: CoroutineScope,
        onSpeechStarted: () -> Unit,
        onTrailingSilenceAfterSpeech: () -> Unit
    ): Boolean {
        stop()
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return false

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        }.getOrNull() ?: return false

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        audioRecord = recorder
        return runCatching {
            recorder.startRecording()
            recordJob = scope.launch(Dispatchers.IO) {
                val buffer = ShortArray(FRAME_SAMPLES)
                var hasTriggeredStart = false
                var speechAccumMs = 0L
                var silenceAccumMs = 0L
                var totalSpeakingMs = 0L

                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) continue

                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val v = buffer[i].toDouble() / Short.MAX_VALUE.toDouble()
                        sumSq += v * v
                    }
                    val rms = sqrt(sumSq / read).toFloat()
                    val normalized = (rms * 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized

                    val frameMs = (read * 1000L) / SAMPLE_RATE
                    val speaking = rms >= SPEECH_RMS_THRESHOLD
                    _isSpeechDetected.value = speaking

                    if (speaking) {
                        speechAccumMs += frameMs
                        silenceAccumMs = 0L
                        if (hasTriggeredStart) {
                            totalSpeakingMs += frameMs
                        }
                        if (!hasTriggeredStart && speechAccumMs >= MIN_SPEECH_ONSET_MS) {
                            hasTriggeredStart = true
                            onSpeechStarted()
                        }
                    } else {
                        speechAccumMs = 0L
                        if (hasTriggeredStart) {
                            silenceAccumMs += frameMs
                            if (totalSpeakingMs >= MIN_ACTIVE_SESSION_MS && silenceAccumMs >= TRAILING_SILENCE_STOP_MS) {
                                onTrailingSilenceAfterSpeech()
                                break
                            }
                        }
                    }
                }
            }
            true
        }.getOrElse {
            stop()
            false
        }
    }

    fun stop() {
        recordJob?.cancel()
        recordJob = null
        runCatching {
            audioRecord?.stop()
        }
        runCatching {
            audioRecord?.release()
        }
        audioRecord = null
        _rmsLevel.value = 0f
        _isSpeechDetected.value = false
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val FRAME_SAMPLES = 800 // 50ms frames
        private const val SPEECH_RMS_THRESHOLD = 0.035f
        private const val MIN_SPEECH_ONSET_MS = 150L
        private const val MIN_ACTIVE_SESSION_MS = 1_500L
        private const val TRAILING_SILENCE_STOP_MS = 2_500L
    }
}
