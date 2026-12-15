package com.ethernetwizard.wizardskeyboard.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

/**
 * Tap-to-talk on-device speech recognizer for Wizards Keyboard.
 * Prefers Android 12+ on-device Tensor recognition with zero network requirement.
 * Never listens in the background and destroys the recognizer on cancel/hide.
 */
class VoiceInputController(
    private val context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onNeedPermission: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var lastPartialText: String = ""
    private var resultDelivered: Boolean = false
    private var finishFallbackRunnable: Runnable? = null

    var isListening: Boolean = false
        private set

    fun toggle() {
        if (isListening) {
            finishListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            onNeedPermission()
            return
        }
        start()
    }

    private fun start() {
        cancel()
        val sr = try { buildRecognizer() } catch (_: RuntimeException) { null }
        if (sr == null) {
            onError("No offline speech recognizer available")
            return
        }
        recognizer = sr
        lastPartialText = ""
        resultDelivered = false

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (recognizer !== sr || resultDelivered) return
                isListening = true
                onListeningChanged(true)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (recognizer !== sr || resultDelivered) return
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    lastPartialText = text
                    onPartialText(text)
                }
            }

            override fun onResults(results: Bundle?) {
                if (recognizer !== sr || resultDelivered) return
                resultDelivered = true
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: lastPartialText
                cleanup()
                if (spoken.isNotBlank()) onFinalText(spoken)
            }

            override fun onError(error: Int) {
                if (recognizer !== sr || resultDelivered) return
                val fallback = lastPartialText.trim()
                cleanup()
                if (fallback.isNotEmpty() &&
                    (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                ) {
                    resultDelivered = true
                    onFinalText(fallback)
                    return
                }
                val label = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission required"
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone busy"
                    else -> "Voice unavailable ($error)"
                }
                onError(label)
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        isListening = true
        onListeningChanged(true)
        try {
            sr.startListening(intent)
        } catch (_: Exception) {
            cleanup()
            onError("Voice start failed")
        }
    }

    private fun buildRecognizer(): SpeechRecognizer? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            return SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        }
        return null
    }

    /**
     * User tapped Mic again while listening: tell recognizer to finalize so onResults fires
     * (with a 650ms fallback to the latest partial transcript if onResults doesn't arrive).
     */
    fun finishListening() {
        if (!isListening) return
        isListening = false
        onListeningChanged(false)
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        cancelFallbackTimer()
        val fallback = Runnable {
            if (!resultDelivered) {
                val pending = lastPartialText.trim()
                resultDelivered = true
                cleanup()
                if (pending.isNotEmpty()) {
                    onFinalText(pending)
                }
            }
        }
        finishFallbackRunnable = fallback
        mainHandler.postDelayed(fallback, 650L)
    }

    /**
     * Immediate teardown on focus loss, keyboard hide, or service destroy (never commits stale text).
     */
    fun cancel() {
        resultDelivered = true
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        cleanup()
    }

    fun stop() = cancel()

    private fun cancelFallbackTimer() {
        finishFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        finishFallbackRunnable = null
    }

    private fun cleanup() {
        cancelFallbackTimer()
        isListening = false
        lastPartialText = ""
        onListeningChanged(false)
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}
