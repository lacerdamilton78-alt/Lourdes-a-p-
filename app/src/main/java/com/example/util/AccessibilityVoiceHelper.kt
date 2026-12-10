package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class AccessibilityVoiceHelper(context: Context) : TextToSpeech.OnInitListener {
  private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
  private var ready = false

  override fun onInit(status: Int) {
    if (status == TextToSpeech.SUCCESS) {
      val result = tts?.setLanguage(Locale.FRANCE)
      if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
        val fallback = tts?.setLanguage(Locale.FRENCH)
        if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
          tts?.setLanguage(Locale.getDefault())
        }
      }
      tts?.setSpeechRate(0.95f)
      ready = true
    }
  }

  fun speak(text: String) {
    if (!ready) return
    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lourdes_a_pied_tts")
  }

  fun stop() {
    tts?.stop()
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    ready = false
  }
}
