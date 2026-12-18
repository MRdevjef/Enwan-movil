package com.example.ui.workout

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Motor local 100% nativo (ToneGenerator + Android TextToSpeech, cero IA)
 * para la cuenta regresiva "3, 2, 1, ¡Vamos!" antes de iniciar la serie.
 */
internal class PreExerciseCountdownCueEngine(context: Context) {

    private var ttsReady = false
    private val tts: TextToSpeech? = runCatching {
        TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }.apply {
            val esMx = Locale.forLanguageTag("es-MX")
            val result = setLanguage(esMx)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                setLanguage(Locale.forLanguageTag("es-ES"))
            }
            setSpeechRate(1.08f)
        }
    }.getOrNull()

    private val toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    }.getOrNull()

    fun playCountdownTick(second: Int) {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
        }
        if (ttsReady) {
            runCatching {
                tts?.speak(second.toString(), TextToSpeech.QUEUE_FLUSH, null, "cue_$second")
            }
        }
    }

    fun playGoCue() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 180)
        }
        if (ttsReady) {
            runCatching {
                tts?.speak("¡Vamos!", TextToSpeech.QUEUE_FLUSH, null, "cue_go")
            }
        }
    }

    fun release() {
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        runCatching { toneGenerator?.release() }
    }
}
