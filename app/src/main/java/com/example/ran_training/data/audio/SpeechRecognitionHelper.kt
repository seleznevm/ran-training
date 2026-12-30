package com.example.ran_training.data.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.ran_training.domain.model.StimulusLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reliable Android SpeechRecognizer wrapper for live stimulus naming & automatic error detection.
 * Prefers on-device offline recognition and gracefully falls back if an offline pack is missing.
 * Uses delayed main-thread restarts to avoid ERROR_RECOGNIZER_BUSY loops on MIUI/Google ASR.
 */
class SpeechRecognitionHelper(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var isListening = false
    private var preferOffline = true
    private var currentLanguage: StimulusLanguage = StimulusLanguage.EN

    private val _lastRecognizedText = MutableStateFlow("")
    val lastRecognizedText: StateFlow<String> = _lastRecognizedText.asStateFlow()

    private val _fullTranscript = MutableStateFlow("")
    val fullTranscript: StateFlow<String> = _fullTranscript.asStateFlow()

    private val _fullTranscriptCandidates = MutableStateFlow<List<String>>(emptyList())
    val fullTranscriptCandidates: StateFlow<List<String>> = _fullTranscriptCandidates.asStateFlow()

    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val finalizedSegments = mutableListOf<String>()

    private val _isAvailable = MutableStateFlow(SpeechRecognizer.isRecognitionAvailable(context))
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    fun start(language: StimulusLanguage) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _isAvailable.value = false
                return@post
            }
            currentLanguage = language
            stopInternal()
            finalizedSegments.clear()
            _lastRecognizedText.value = ""
            _fullTranscript.value = ""
            _fullTranscriptCandidates.value = emptyList()

            val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull() ?: return@post
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isActive.value = true
                    Log.d(TAG, "onReadyForSpeech (offline=$preferOffline)")
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    Log.w(TAG, "onError code=$error preferOffline=$preferOffline")
                    if (!isListening) return
                    // If offline pack is not installed on device, fall back to standard SpeechRecognizer
                    if (preferOffline && (
                            error == SpeechRecognizer.ERROR_NETWORK ||
                                error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                                error == SpeechRecognizer.ERROR_CLIENT ||
                                error == SpeechRecognizer.ERROR_SERVER ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
                            )
                    ) {
                        preferOffline = false
                    }
                    val delayMs = if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 450L else 220L
                    scheduleRestart(delayMs)
                }

                override fun onResults(results: Bundle?) {
                    extractText(results, isFinal = true)
                    if (isListening) {
                        scheduleRestart(180L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    extractText(partialResults, isFinal = false)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            isListening = true
            startListeningInternal()
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            if (isListening) {
                startListeningInternal()
            }
        }, delayMs)
    }

    private fun startListeningInternal() {
        val sr = recognizer ?: return
        val localeTag = when (currentLanguage) {
            StimulusLanguage.EN -> "en-US"
            StimulusLanguage.RU -> "ru-RU"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        }
        runCatching { sr.startListening(intent) }
    }

    private fun extractText(bundle: Bundle?, isFinal: Boolean) {
        val list = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val top = list.firstOrNull() ?: return
        Log.d(TAG, "result(final=$isFinal): $list")
        _lastRecognizedText.value = top
        if (isFinal) {
            finalizedSegments.add(top)
            val joined = finalizedSegments.joinToString(" ")
            _fullTranscript.value = joined
            val base = finalizedSegments.dropLast(1)
            _fullTranscriptCandidates.value = list.map { alt -> (base + alt).joinToString(" ") }
        } else {
            val combined = (finalizedSegments + top).joinToString(" ")
            _fullTranscript.value = combined
            _fullTranscriptCandidates.value = list.map { alt -> (finalizedSegments + alt).joinToString(" ") }
        }
    }

    fun stop() {
        mainHandler.post { stopInternal() }
    }

    private fun stopInternal() {
        isListening = false
        _isActive.value = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    companion object {
        private const val TAG = "RanASR"
    }
}
