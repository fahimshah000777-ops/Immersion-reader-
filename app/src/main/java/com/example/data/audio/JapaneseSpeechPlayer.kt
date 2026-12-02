package com.example.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class SpeechUiState(
  val isReady: Boolean = false,
  val isJapaneseAvailable: Boolean = false,
  val isSpeaking: Boolean = false,
  val fallbackMessage: String? = null,
)

class JapaneseSpeechPlayer(context: Context) {

  private val _state = MutableStateFlow(SpeechUiState())
  val state: StateFlow<SpeechUiState> = _state.asStateFlow()

  private var tts: TextToSpeech? = null

  init {
    tts = TextToSpeech(context.applicationContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        val engine = tts
        val langResult = engine?.setLanguage(Locale.JAPAN) ?: TextToSpeech.LANG_NOT_SUPPORTED
        val available = langResult != TextToSpeech.LANG_MISSING_DATA &&
          langResult != TextToSpeech.LANG_NOT_SUPPORTED
        engine?.setSpeechRate(0.92f)
        engine?.setOnUtteranceProgressListener(
          object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
              _state.value = _state.value.copy(isSpeaking = true, fallbackMessage = null)
            }

            override fun onDone(utteranceId: String?) {
              _state.value = _state.value.copy(isSpeaking = false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
              _state.value = _state.value.copy(
                isSpeaking = false,
                fallbackMessage = "Audio playback unavailable on this device.",
              )
            }
          },
        )
        _state.value = SpeechUiState(
          isReady = true,
          isJapaneseAvailable = available,
          isSpeaking = false,
          fallbackMessage = null,
        )
      } else {
        _state.value = SpeechUiState(
          isReady = true,
          isJapaneseAvailable = false,
          isSpeaking = false,
          fallbackMessage = "Speech engine unavailable on this device.",
        )
      }
    }
  }

  fun speak(text: String, readingFallback: String = "") {
    val current = _state.value
    val engine = tts
    if (!current.isReady || engine == null || !current.isJapaneseAvailable) {
      val hint = if (readingFallback.isNotBlank()) " ($readingFallback)" else ""
      _state.value = current.copy(
        isSpeaking = false,
        fallbackMessage = "ja-JP audio unavailable on this device — read aloud: $text$hint",
      )
      return
    }
    _state.value = current.copy(fallbackMessage = null)
    val utteranceId = "shiori_${UUID.randomUUID()}"
    val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    if (result == TextToSpeech.ERROR) {
      _state.value = _state.value.copy(
        isSpeaking = false,
        fallbackMessage = "Unable to play audio on this device.",
      )
    }
  }

  fun clearFallbackMessage() {
    _state.value = _state.value.copy(fallbackMessage = null)
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
  }
}
