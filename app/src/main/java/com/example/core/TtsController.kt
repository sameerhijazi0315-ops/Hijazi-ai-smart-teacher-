package com.example.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class TtsController(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = try {
        TextToSpeech(appContext, this)
    } catch (_: Exception) {
        null
    }
    private var initialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeUtteranceId = MutableStateFlow<String?>(null)
    val activeUtteranceId: StateFlow<String?> = _activeUtteranceId.asStateFlow()

    private val _lastText = MutableStateFlow("")
    private var currentSpeed = 1.0f

    override fun onInit(status: Int) {
        initialized = status == TextToSpeech.SUCCESS
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                _activeUtteranceId.value = utteranceId
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                if (_activeUtteranceId.value == utteranceId) {
                    _activeUtteranceId.value = null
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                if (_activeUtteranceId.value == utteranceId) {
                    _activeUtteranceId.value = null
                }
            }
        })
    }

    fun setSpeechRate(rate: Float) {
        currentSpeed = rate.coerceIn(0.5f, 2.0f)
        if (initialized) {
            tts?.setSpeechRate(currentSpeed)
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        tagId: String = UUID.randomUUID().toString()
    ) {
        if (!initialized || text.isBlank()) return
        val engine = tts ?: return
        val cleanText = text
            .replace(Regex("[#*_`>]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3800)

        val locale = language.toJavaLocale()
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(AppLanguage.EN.toJavaLocale())
        }
        engine.setSpeechRate(currentSpeed)
        _lastText.value = cleanText
        _activeUtteranceId.value = tagId
        _isSpeaking.value = true
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, tagId)
    }

    fun repeat(language: AppLanguage) {
        if (_lastText.value.isNotBlank()) {
            speak(_lastText.value, language)
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        _activeUtteranceId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
    }
}
