package com.example.domain.math

import com.example.domain.model.ExperienceLevel
import com.example.domain.model.TrainingGoal
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class MetExerciseSegment(
    val metValue: Double,
    val durationSeconds: Int
)

data class WeightProjectionResult(
    val goal: TrainingGoal,
    val effectiveWeeklyDays: Double,
    val currentWeightKg: Double,
    val projected3MonthMinKg: Double,
    val projected3MonthMaxKg: Double,
    val projectedWeeklyVolumeKg: Double,
    val headlineText: String,
    val detailText: String,
    val disclaimerText: String = MEDICAL_DISCLAIMER
) {
    companion object {
        const val MEDICAL_DISCLAIMER =
            "Proyección matemática orientativa, no constituye diagnóstico médico"
    }
}

/**
 * Cálculos deterministas de gasto energético MET y proyecciones matemáticas a 3 meses.
 */
object WeightProjectionCalculator {

    private const val WEEKS_IN_THREE_MONTHS = 12.0

    fun calculateExerciseKcal(
        metValue: Double,
        userWeightKg: Double,
        durationSeconds: Int
    ): Double {
        if (durationSeconds <= 0) return 0.0
        val safeMet = metValue.coerceIn(1.0, 18.0)
        val safeWeight = userWeightKg.coerceIn(25.0, 350.0)
        return safeMet * safeWeight * (durationSeconds / 3600.0)
    }

    fun calculateSessionKcal(
        segments: List<MetExerciseSegment>,
        userWeightKg: Double
    ): Double {
        val total = segments.sumOf { seg ->
            calculateExerciseKcal(seg.metValue, userWeightKg, seg.durationSeconds)
        }
        return (total * 10.0).roundToInt() / 10.0
    }

    fun estimateWeeklyConsistencyDays(
        sessionTimestampsMillis: List<Long>,
        weeklyTargetDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        val fourWeeksAgo = nowMillis - TimeUnit.DAYS.toMillis(28)
        val recentDays = sessionTimestampsMillis
            .filter { it in fourWeeksAgo..nowMillis }
            .map { TimeUnit.MILLISECONDS.toDays(it) }
            .distinct()
            .size

        if (recentDays == 0) {
            return (weeklyTargetDays.coerceIn(1, 7) * 0.75)
        }
        val activeWeeks = 4.0
        val rawAvg = recentDays / activeWeeks
        return ((rawAvg * 10.0).roundToInt() / 10.0).coerceIn(1.0, 7.0)
    }

    fun projectThreeMonths(
        goal: TrainingGoal,
        experienceLevel: ExperienceLevel,
        currentWeightKg: Double,
        weeklyTargetDays: Int,
        recentSessionTimestamps: List<Long>,
        recentSessionVolumesKg: List<Double>,
        nowMillis: Long = System.currentTimeMillis()
    ): WeightProjectionResult {
        val safeWeight = currentWeightKg.coerceIn(25.0, 350.0)
        val consistencyDays = estimateWeeklyConsistencyDays(
            sessionTimestampsMillis = recentSessionTimestamps,
            weeklyTargetDays = weeklyTargetDays,
            nowMillis = nowMillis
        )
        val consistencyRatio = (consistencyDays / weeklyTargetDays.coerceAtLeast(1).toDouble())
            .coerceIn(0.45, 1.15)
        val roundedDaysDisplay = ((consistencyDays * 10.0).roundToInt() / 10.0)
            .let { if (it % 1.0 == 0.0) "${it.toInt()}" else String.format(Locale.US, "%.1f", it) }

        val avgSessionVolume = recentSessionVolumesKg
            .filter { it > 0.0 }
            .takeLast(6)
            .let { if (it.isEmpty()) safeWeight * 18.0 else it.average() }
        val projectedWeeklyVolume = (avgSessionVolume * consistencyDays * 10.0).roundToInt() / 10.0

        return when (goal) {
            TrainingGoal.PERDER_PESO -> {
                val minWeeklyLoss = 0.35 * consistencyRatio
                val maxWeeklyLoss = 0.60 * consistencyRatio
                val minWeight = (safeWeight - maxWeeklyLoss * WEEKS_IN_THREE_MONTHS).coerceAtLeast(35.0)
                val maxWeight = (safeWeight - minWeeklyLoss * WEEKS_IN_THREE_MONTHS).coerceAtLeast(35.0)
                val roundedMin = (minWeight * 10.0).roundToInt() / 10.0
                val roundedMax = (maxWeight * 10.0).roundToInt() / 10.0
                val midpoint = (((roundedMin + roundedMax) / 2.0) * 10.0).roundToInt() / 10.0

                WeightProjectionResult(
                    goal = goal,
                    effectiveWeeklyDays = consistencyDays,
                    currentWeightKg = safeWeight,
                    projected3MonthMinKg = roundedMin,
                    projected3MonthMaxKg = roundedMax,
                    projectedWeeklyVolumeKg = projectedWeeklyVolume,
                    headlineText = String.format(
                        Locale.US,
                        "Si mantienes este ritmo de %s días/semana, en 3 meses podrías estar cerca de %.1f kg (rango %.1f–%.1f kg).",
                        roundedDaysDisplay,
                        midpoint,
                        roundedMin,
                        roundedMax
                    ),
                    detailText = "Estimación calculada con un ritmo saludable de 0.35–0.60 kg/semana ajustado a tu constancia real."
                )
            }

            TrainingGoal.GANAR_MASA -> {
                val (baseMinGainPerWeek, baseMaxGainPerWeek) = when (experienceLevel) {
                    ExperienceLevel.PRINCIPIANTE -> 0.18 to 0.28
                    ExperienceLevel.INTERMEDIO -> 0.10 to 0.18
                    ExperienceLevel.AVANZADO -> 0.05 to 0.10
                }
                val minWeight = safeWeight + (baseMinGainPerWeek * consistencyRatio * WEEKS_IN_THREE_MONTHS)
                val maxWeight = safeWeight + (baseMaxGainPerWeek * consistencyRatio * WEEKS_IN_THREE_MONTHS)
                val roundedMin = (minWeight * 10.0).roundToInt() / 10.0
                val roundedMax = (maxWeight * 10.0).roundToInt() / 10.0
                val leanGainMid = (((roundedMin + roundedMax) / 2.0 - safeWeight) * 10.0).roundToInt() / 10.0

                WeightProjectionResult(
                    goal = goal,
                    effectiveWeeklyDays = consistencyDays,
                    currentWeightKg = safeWeight,
                    projected3MonthMinKg = roundedMin,
                    projected3MonthMaxKg = roundedMax,
                    projectedWeeklyVolumeKg = projectedWeeklyVolume,
                    headlineText = String.format(
                        Locale.US,
                        "Con %s días/semana y volumen cercano a %.0f kg/sem, en 3 meses podrías sumar +%.1f kg magros (%.1f–%.1f kg).",
                        roundedDaysDisplay,
                        projectedWeeklyVolume,
                        leanGainMid.coerceAtLeast(0.3),
                        roundedMin,
                        roundedMax
                    ),
                    detailText = "Prioriza sobrecarga progresiva constante y descanso suficiente entre bloques."
                )
            }

            TrainingGoal.MANTENER_SALUD -> {
                val minWeight = (safeWeight - 0.8).coerceAtLeast(35.0)
                val maxWeight = safeWeight + 0.8
                val roundedMin = (minWeight * 10.0).roundToInt() / 10.0
                val roundedMax = (maxWeight * 10.0).roundToInt() / 10.0

                WeightProjectionResult(
                    goal = goal,
                    effectiveWeeklyDays = consistencyDays,
                    currentWeightKg = safeWeight,
                    projected3MonthMinKg = roundedMin,
                    projected3MonthMaxKg = roundedMax,
                    projectedWeeklyVolumeKg = projectedWeeklyVolume,
                    headlineText = String.format(
                        Locale.US,
                        "A este ritmo de %s días/semana, mantendrás tu peso estable cerca de %.1f kg mejorando resistencia y energía.",
                        roundedDaysDisplay,
                        safeWeight
                    ),
                    detailText = "Tu enfoque optimiza salud metabólica, movilidad articular y vitalidad semanal."
                )
            }
        }
    }
}
