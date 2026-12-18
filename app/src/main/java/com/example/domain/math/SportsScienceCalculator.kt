package com.example.domain.math

import kotlin.math.pow
import kotlin.math.roundToInt

data class BmiAssessment(
    val bmi: Double,
    val formattedBmi: String,
    val label: String,
    val friendlyNote: String
)

data class ExigencyTierInfo(
    val level: Int,
    val title: String,
    val behaviorSummary: String,
    val isHighIntensity: Boolean
)

object SportsScienceCalculator {

    fun calculateBmi(weightKg: Double, heightCm: Int): BmiAssessment? {
        if (weightKg < 25.0 || weightKg > 350.0 || heightCm < 100 || heightCm > 250) {
            return null
        }
        val heightMeters = heightCm / 100.0
        val rawBmi = weightKg / heightMeters.pow(2.0)
        val rounded = (rawBmi * 10.0).roundToInt() / 10.0
        val (label, note) = when {
            rounded < 18.5 -> "Contextura ligera" to
                "Ideal para construir base de fuerza, masa magra y reservas de energía."
            rounded < 25.0 -> "Rango equilibrado" to
                "Excelente punto de partida para progresar en potencia y composición corporal."
            rounded < 30.0 -> "Base sólida" to
                "Combinaremos fuerza con densidad metabólica para ganar agilidad y definición."
            else -> "Progresión cuidada" to
                "Priorizaremos técnica limpia, bajo impacto articular y constancia semanal."
        }
        return BmiAssessment(
            bmi = rounded,
            formattedBmi = String.format(java.util.Locale.US, "%.1f", rounded),
            label = label,
            friendlyNote = note
        )
    }

    fun describeExigency(level: Int): ExigencyTierInfo {
        val clamped = level.coerceIn(1, 10)
        return when (clamped) {
            in 1..3 -> ExigencyTierInfo(
                level = clamped,
                title = "Suave · Sin presión (1–3)",
                behaviorSummary = "Recordatorios amables, botón de posponer libre y descansos flexibles entre series.",
                isHighIntensity = false
            )
            in 4..7 -> ExigencyTierInfo(
                level = clamped,
                title = "Media · Firmeza técnica (4–7)",
                behaviorSummary = "Insistencia moderada al iniciar, avisos si alargas tus descansos y ritmo constante.",
                isHighIntensity = false
            )
            else -> ExigencyTierInfo(
                level = clamped,
                title = "Máxima · Implacable (8–10)",
                behaviorSummary = "Alarma persistente, avisos de voz frecuentes en descanso y sin botón fácil de posponer.",
                isHighIntensity = true
            )
        }
    }
}
