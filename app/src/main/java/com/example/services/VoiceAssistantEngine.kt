package com.example.services

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class CoreVoiceState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

class VoiceAssistantEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _voiceState = MutableStateFlow(CoreVoiceState.IDLE)
    val voiceState: StateFlow<CoreVoiceState> = _voiceState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechFinished: (() -> Unit)? = null
    private var onVoiceError: ((String) -> Unit)? = null

    init {
        mainHandler.post {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(1.02f)
            tts?.setPitch(0.95f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _voiceState.value = CoreVoiceState.SPEAKING
                }

                override fun onDone(utteranceId: String?) {
                    _voiceState.value = CoreVoiceState.IDLE
                    _rmsLevel.value = 0f
                    mainHandler.post { onSpeechFinished?.invoke() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _voiceState.value = CoreVoiceState.IDLE
                    _rmsLevel.value = 0f
                }
            })
            ttsReady = true
        }
    }

    fun isRecognitionAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        onFinalTranscript = onResult
        onVoiceError = onError
        mainHandler.post {
            stopSpeaking()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _voiceState.value = CoreVoiceState.ERROR
                onError("Speech recognition service is not available on this device.")
                return@post
            }
            destroyRecognizer()
            val instance = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            recognizer = instance
            instance.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _partialTranscript.value = ""
                    _voiceState.value = CoreVoiceState.LISTENING
                }

                override fun onBeginningOfSpeech() {
                    _voiceState.value = CoreVoiceState.LISTENING
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _rmsLevel.value = 0.15f
                }

                override fun onError(error: Int) {
                    _rmsLevel.value = 0f
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network issue during speech recognition."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the core to try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        else -> "Voice input paused."
                    }
                    _voiceState.value = CoreVoiceState.IDLE
                    onVoiceError?.invoke(msg)
                }

                override fun onResults(results: Bundle?) {
                    _rmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim().orEmpty()
                    _partialTranscript.value = spoken
                    if (spoken.isNotEmpty()) {
                        _voiceState.value = CoreVoiceState.THINKING
                        onFinalTranscript?.invoke(spoken)
                    } else {
                        _voiceState.value = CoreVoiceState.IDLE
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) _partialTranscript.value = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            }
            instance.startListening(intent)
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            _rmsLevel.value = 0f
            if (_voiceState.value == CoreVoiceState.LISTENING) {
                _voiceState.value = CoreVoiceState.IDLE
            }
        }
    }

    fun setThinking() {
        _voiceState.value = CoreVoiceState.THINKING
        _rmsLevel.value = 0f
    }

    fun setIdle() {
        _voiceState.value = CoreVoiceState.IDLE
        _rmsLevel.value = 0f
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        val clean = text
            .replace(Regex("[*#`>]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1200)
        if (clean.isEmpty() || !ttsReady) {
            _voiceState.value = CoreVoiceState.IDLE
            onDone?.invoke()
            return
        }
        onSpeechFinished = onDone
        mainHandler.post {
            _voiceState.value = CoreVoiceState.SPEAKING
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { tts?.stop() }
            if (_voiceState.value == CoreVoiceState.SPEAKING) {
                _voiceState.value = CoreVoiceState.IDLE
            }
        }
    }

    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizer()
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsReady = false
        }
    }
}
