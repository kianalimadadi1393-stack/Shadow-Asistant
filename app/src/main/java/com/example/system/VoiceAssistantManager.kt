package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class VoiceState { IDLE, LISTENING, PROCESSING, SPEAKING, ERROR }

class VoiceAssistantManager(
    private val context: Context,
    private val onResult: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lastSpokenText: String = ""

    private val _state = MutableStateFlow(VoiceState.IDLE)
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isTtsAvailable = MutableStateFlow(false)
    val isTtsAvailable: StateFlow<Boolean> = _isTtsAvailable.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                _isTtsAvailable.value = ttsReady
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = VoiceState.SPEAKING
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_state.value == VoiceState.SPEAKING) _state.value = VoiceState.IDLE
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_state.value == VoiceState.SPEAKING) _state.value = VoiceState.IDLE
                        }
                    })
                }
            }
        }
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(languageCode: String) {
        if (!hasMicPermission()) {
            _errorMessage.value = if (languageCode == "fa") "مجوز میکروفون صادر نشده است." else "Microphone permission is required."
            _state.value = VoiceState.ERROR
            return
        }
        if (!isRecognitionAvailable()) {
            _errorMessage.value = if (languageCode == "fa") {
                "موتور تشخیص گفتار روی این دستگاه در دسترس نیست."
            } else {
                "Speech recognition service is not available on this device."
            }
            _state.value = VoiceState.ERROR
            return
        }

        stopSpeaking()
        _errorMessage.value = null
        _partialText.value = ""
        _state.value = VoiceState.LISTENING

        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = VoiceState.LISTENING
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _rmsLevel.value = 0f
                        _state.value = VoiceState.PROCESSING
                    }

                    override fun onError(error: Int) {
                        _rmsLevel.value = 0f
                        _errorMessage.value = mapSpeechError(error, languageCode == "fa")
                        _state.value = VoiceState.ERROR
                    }

                    override fun onResults(results: Bundle?) {
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        _partialText.value = text
                        _state.value = VoiceState.IDLE
                        if (text.isNotBlank()) onResult(text)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        _partialText.value = matches?.firstOrNull().orEmpty()
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            val localeTag = if (languageCode == "fa") "fa-IR" else "en-US"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        }.onFailure {
            _errorMessage.value = it.localizedMessage ?: "Failed to start voice listener."
            _state.value = VoiceState.ERROR
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        _rmsLevel.value = 0f
        if (_state.value == VoiceState.LISTENING) _state.value = VoiceState.IDLE
    }

    fun speak(text: String, languageCode: String, speed: Float = 1.0f) {
        if (!ttsReady || text.isBlank()) return
        lastSpokenText = text
        val locale = if (languageCode == "fa") Locale.forLanguageTag("fa-IR") else Locale.US
        tts?.language = locale
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.8f))
        val id = UUID.randomUUID().toString()
        _state.value = VoiceState.SPEAKING
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun repeatLast(languageCode: String, speed: Float = 1.0f) {
        if (lastSpokenText.isNotBlank()) speak(lastSpokenText, languageCode, speed)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        if (_state.value == VoiceState.SPEAKING) _state.value = VoiceState.IDLE
    }

    fun clearError() {
        _errorMessage.value = null
        if (_state.value == VoiceState.ERROR) _state.value = VoiceState.IDLE
    }

    private fun mapSpeechError(error: Int, isPersian: Boolean): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> if (isPersian) "خطا در دریافت صدا از میکروفون." else "Audio recording error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (isPersian) "مجوز میکروفون فعال نیست." else "Microphone permission denied."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            if (isPersian) "تشخیص گفتار این موتور به اینترنت نیاز دارد یا بسته آفلاین نصب نیست." else "Speech engine requires network or an offline language pack."
        SpeechRecognizer.ERROR_NO_MATCH -> if (isPersian) "صدای واضحی تشخیص داده نشد؛ دوباره تلاش کنید." else "No speech matched. Please try again."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> if (isPersian) "زمان شنیدن صدا به پایان رسید." else "Speech input timed out."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> if (isPersian) "سرویس گفتار مشغول است؛ لحظه‌ای صبر کنید." else "Speech recognizer is busy."
        else -> if (isPersian) "خطای تشخیص گفتار (کد $error)" else "Speech recognition error ($error)"
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        runCatching { tts?.shutdown() }
    }
}
