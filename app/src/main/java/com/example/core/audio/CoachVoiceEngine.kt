package com.example.core.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import com.example.domain.model.CoachPersonality
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class CoachMoment {
    SESSION_START,
    MID_SET,
    LONG_PAUSE,
    SET_COMPLETE,
    CELEBRATION,
    FORM_TIP
}

/**
 * Banco determinista y sin repeticiones de frases motivacionales y técnicas
 * del entrenador en español neutro (100% local, cero IA).
 */
object CoachCueBank {

    val cuesByPersonality: Map<CoachPersonality, Map<CoachMoment, List<String>>> = mapOf(
        CoachPersonality.AMIGABLE to mapOf(
            CoachMoment.SESSION_START to listOf(
                "¡Qué gusto verte por aquí! Vamos paso a paso y disfrutemos cada serie.",
                "Hoy sumamos energía para tu cuerpo. Respira hondo y arranquemos con calma."
            ),
            CoachMoment.MID_SET to listOf(
                "Vas increíble, mantén tu respiración fluida en cada repetición.",
                "Excelente control, tú marcas el ritmo y lo estás haciendo genial."
            ),
            CoachMoment.LONG_PAUSE to listOf(
                "Tómate un respiro si lo necesitas; cuando estés listo retomamos juntos.",
                "Sin prisa, sacude un poco los brazos y volvemos a la siguiente repetición."
            ),
            CoachMoment.SET_COMPLETE to listOf(
                "¡Serie completada! Hidrátate un sorbo y aprovecha tu descanso.",
                "Muy bien trabajado, diste un gran paso en esta serie."
            ),
            CoachMoment.CELEBRATION to listOf(
                "¡Lo lograste! Terminaste tu entrenamiento y sumaste Puntos Rayo reales.",
                "¡Brillante sesión! Tu cuerpo y tu racha te lo van a agradecer hoy."
            ),
            CoachMoment.FORM_TIP to listOf(
                "Recuerda bajar suave y mantener tu espalda cómoda y firme.",
                "Cuida la postura antes que la prisa; cada repetición limpia cuenta doble."
            )
        ),
        CoachPersonality.EQUILIBRADO to mapOf(
            CoachMoment.SESSION_START to listOf(
                "Todo listo. Técnica limpia desde la primera repetición y enfoque total.",
                "Arrancamos la sesión. Controla el tempo y respeta los tiempos de descanso."
            ),
            CoachMoment.MID_SET to listOf(
                "Controla la fase excéntrica y empuja con firmeza en la subida.",
                "Buen ritmo, mantén el abdomen activo y el rango completo de movimiento."
            ),
            CoachMoment.LONG_PAUSE to listOf(
                "Pausa detectada. Ajusta postura, estabiliza el torso y continúa la serie.",
                "No te enfríes: recupera el aire en tres segundos y cierra la serie."
            ),
            CoachMoment.SET_COMPLETE to listOf(
                "Serie sólida. Aprovecha el descanso para bajar pulsaciones y preparar la siguiente.",
                "Objetivo cumplido en esta serie. Mantén esa consistencia."
            ),
            CoachMoment.CELEBRATION to listOf(
                "Sesión completada con precisión. Has generado nueva sobrecarga progresiva.",
                "Excelente disciplina hoy. Tus datos ya quedaron registrados en tu historial."
            ),
            CoachMoment.FORM_TIP to listOf(
                "Alinea hombros y cadera antes de iniciar cada repetición.",
                "Evita rebotes en el punto bajo; domina el peso y la trayectoria."
            )
        ),
        CoachPersonality.RETADOR to mapOf(
            CoachMoment.SESSION_START to listOf(
                "Hoy venimos a romper marcas personales. Vamos por esos Puntos Rayo.",
                "Tu yo de ayer puso la vara; hoy la vamos a superar desde el minuto uno."
            ),
            CoachMoment.MID_SET to listOf(
                "¡No aflojes ahora! Ahí es donde se construye la fuerza real.",
                "Explosivo arriba, sólido abajo. Queda combustible para dos reps más."
            ),
            CoachMoment.LONG_PAUSE to listOf(
                "El reloj sigue corriendo. Saca el orgullo y termina esas repeticiones.",
                "¿Pausa tan pronto? Demuéstrame que tienes otra marcha guardada."
            ),
            CoachMoment.SET_COMPLETE to listOf(
                "¡Eso es! Serie en la bolsa. Prepárate porque la siguiente sube el nivel.",
                "Buena marca. Descansa lo justo y vuelve más fuerte."
            ),
            CoachMoment.CELEBRATION to listOf(
                "¡Récord de actitud! Acabas de dominar la sesión completa.",
                "Así se entrena en Alto Voltaje. Tu racha sigue imparable."
            ),
            CoachMoment.FORM_TIP to listOf(
                "Rango completo o no cuenta. Baja profundo y empuja como un rayo.",
                "Cero trampa con el impulso; fuerza pura en cada centímetro."
            )
        ),
        CoachPersonality.MODO_SARGENTO to mapOf(
            CoachMoment.SESSION_START to listOf(
                "¡Se acabaron las excusas! Postura firme y a trabajar desde el primer segundo.",
                "¡Arriba! Nadie va a entrenar por ti hoy. Enciende ese motor ya."
            ),
            CoachMoment.MID_SET to listOf(
                "¡No te detengas! Aprieta el abdomen y empuja hasta completar la serie.",
                "¡Más limpio y más firme! El cansancio es solo ruido en la cabeza."
            ),
            CoachMoment.LONG_PAUSE to listOf(
                "¡Ey! ¿Quién autorizó esa pausa larga? Muévete y termina la serie.",
                "¡Despierta! Deja de mirar el suelo y dame las repeticiones que faltan."
            ),
            CoachMoment.SET_COMPLETE to listOf(
                "Serie cumplida. Tienes segundos contados de descanso, no te sientes a dormir.",
                "Bien hecho, soldado. Respira rápido y alístate para la siguiente ronda."
            ),
            CoachMoment.CELEBRATION to listOf(
                "¡Misión cumplida! Demostraste carácter y disciplina de acero.",
                "¡Eso quería ver! Hoy venciste a la pereza y blindaste tu racha."
            ),
            CoachMoment.FORM_TIP to listOf(
                "¡Espalda recta y mirada al frente! Técnica impecable o repetimos.",
                "¡Nada de medias repeticiones! Completa todo el recorrido."
            )
        )
    )

    val totalPhraseCount: Int = cuesByPersonality.values.sumOf { momentMap ->
        momentMap.values.sumOf { it.size }
    }
}

/**
 * Selector determinista sin repeticiones consecutivas (testeable en JVM sin Android).
 */
class NonRepeatingCuePicker {
    private val lastIndexByBucket = mutableMapOf<Pair<CoachPersonality, CoachMoment>, Int>()

    fun nextCue(personality: CoachPersonality, moment: CoachMoment, seedOffset: Int = 0): String {
        val list = CoachCueBank.cuesByPersonality[personality]?.get(moment)
            ?: CoachCueBank.cuesByPersonality[CoachPersonality.EQUILIBRADO]?.get(moment)
            ?: return "¡Vamos con todo!"
        if (list.size == 1) return list.first()

        val key = personality to moment
        val previous = lastIndexByBucket[key]
        val nextIndex = if (previous == null) {
            kotlin.math.abs(seedOffset) % list.size
        } else {
            (previous + 1 + (kotlin.math.abs(seedOffset) % (list.size - 1))) % list.size
        }
        lastIndexByBucket[key] = nextIndex
        return list[nextIndex]
    }
}

/**
 * Motor local de voz del entrenador usando TextToSpeech nativo + ToneGenerator.
 */
@Singleton
class CoachVoiceEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val picker = NonRepeatingCuePicker()
    private var ttsReady = false
    private var isMuted = false
    private var lastSpokenAtMillis = 0L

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
        }
    }.getOrNull()

    private val toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    }.getOrNull()

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            runCatching { tts?.stop() }
        }
    }

    fun isVoiceMuted(): Boolean = isMuted

    fun speakMomentCue(
        personality: CoachPersonality,
        moment: CoachMoment,
        seedOffset: Int = 0,
        minCooldownMillis: Long = 2_500L
    ): String {
        val phrase = picker.nextCue(personality, moment, seedOffset)
        val now = System.currentTimeMillis()
        if (!isMuted && now - lastSpokenAtMillis >= minCooldownMillis) {
            lastSpokenAtMillis = now
            speakText(phrase, personality)
        }
        return phrase
    }

    fun speakDirect(text: String, personality: CoachPersonality, queueFlush: Boolean = true) {
        if (isMuted || text.isBlank()) return
        speakText(text, personality, queueFlush)
    }

    fun playRepBeep(isMilestone: Boolean = false) {
        if (isMuted) return
        runCatching {
            val tone = if (isMilestone) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
            toneGenerator?.startTone(tone, if (isMilestone) 160 else 90)
        }
    }

    fun playRestTick(remainingSec: Int, personality: CoachPersonality) {
        if (isMuted) return
        if (remainingSec in 1..3) {
            runCatching {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
            }
            speakText(remainingSec.toString(), personality, queueFlush = true)
        } else if (remainingSec == 0) {
            runCatching {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            }
            val cue = if (personality.isSargeMode) "¡Al puesto, ya!" else "¡Siguiente serie!"
            speakText(cue, personality, queueFlush = true)
        }
    }

    private fun speakText(
        text: String,
        personality: CoachPersonality,
        queueFlush: Boolean = true
    ) {
        if (!ttsReady) return
        val (rate, pitch) = when (personality) {
            CoachPersonality.AMIGABLE -> 1.00f to 1.05f
            CoachPersonality.EQUILIBRADO -> 1.05f to 1.00f
            CoachPersonality.RETADOR -> 1.12f to 0.98f
            CoachPersonality.MODO_SARGENTO -> 1.18f to 0.90f
        }
        runCatching {
            tts?.setSpeechRate(rate)
            tts?.setPitch(pitch)
            val mode = if (queueFlush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text, mode, null, "enwan_coach_${System.nanoTime()}")
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }
}
