package com.example.domain.engine

import com.example.domain.model.BiologicalSex
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExperienceLevel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Calculadora determinista de peso inicial seguro para Modo Gimnasio (100% matemática, cero IA).
 */
@Singleton
class StartingWeightCalculator @Inject constructor() {

    fun calculateInitialWeightKg(
        exercise: ExerciseModel,
        profile: EngineUserProfile,
        manualOverrideKg: Double? = null
    ): Double {
        if (exercise.environment == ExerciseEnvironment.HOME) return 0.0

        val minSafeWeight = (exercise.minStartWeightKg ?: 0.0).coerceAtLeast(0.0)
        val increment = (exercise.weightIncrementKg ?: DEFAULT_INCREMENT_KG)
            .let { if (it > 0.0) it else DEFAULT_INCREMENT_KG }

        // Si el usuario ya ajustó manualmente un peso levantado real, se respeta como su nueva línea base
        if (manualOverrideKg != null && manualOverrideKg > 0.0) {
            return roundToRealisticGymWeight(
                rawWeightKg = manualOverrideKg,
                incrementKg = increment,
                minWeightKg = minSafeWeight
            )
        }

        val ratio = when (profile.biologicalSex) {
            BiologicalSex.MASCULINO -> exercise.baseStrengthRatioMale ?: 0.0
            BiologicalSex.FEMENINO -> exercise.baseStrengthRatioFemale ?: 0.0
        }

        // Ejercicios puramente corporales o estiramientos de gimnasio sin carga externa
        if (ratio <= 0.0 && minSafeWeight <= 0.0) {
            return 0.0
        }

        val levelFactor = levelMultiplier(profile.experienceLevel)
        val ageFactor = ageAdjustmentFactor(profile.ageYears)

        val estimatedRawWeight = if (ratio > 0.0) {
            profile.bodyWeightKg.coerceAtLeast(35.0) * ratio * levelFactor * ageFactor
        } else {
            // Aislamientos con carga base fija (elevaciones laterales, poleas ligeras, etc.)
            val isoLevelFactor = when (profile.experienceLevel) {
                ExperienceLevel.PRINCIPIANTE -> 1.00
                ExperienceLevel.INTERMEDIO -> 1.35
                ExperienceLevel.AVANZADO -> 1.70
            }
            minSafeWeight * isoLevelFactor * ageFactor
        }

        return roundToRealisticGymWeight(
            rawWeightKg = estimatedRawWeight,
            incrementKg = increment,
            minWeightKg = minSafeWeight
        )
    }

    fun recordManualBaseline(
        existingState: ExerciseProgressState?,
        exercise: ExerciseModel,
        actualLiftedKg: Double
    ): ExerciseProgressState {
        val minSafeWeight = (exercise.minStartWeightKg ?: 0.0).coerceAtLeast(0.0)
        val increment = (exercise.weightIncrementKg ?: DEFAULT_INCREMENT_KG)
            .let { if (it > 0.0) it else DEFAULT_INCREMENT_KG }
        val normalized = roundToRealisticGymWeight(
            rawWeightKg = actualLiftedKg,
            incrementKg = increment,
            minWeightKg = minSafeWeight
        )

        val base = existingState ?: ExerciseProgressState(exerciseId = exercise.id)
        return base.copy(
            currentWeightKg = normalized,
            manualBaselineWeightKg = normalized
        )
    }

    fun levelMultiplier(level: ExperienceLevel): Double = when (level) {
        ExperienceLevel.PRINCIPIANTE -> 0.60
        ExperienceLevel.INTERMEDIO -> 0.85
        ExperienceLevel.AVANZADO -> 1.05
    }

    fun ageAdjustmentFactor(ageYears: Int): Double {
        if (ageYears <= 40) return 1.0
        val fiveYearBrackets = (ageYears - 40) / 5
        return (1.0 - fiveYearBrackets * 0.05).coerceAtLeast(0.65)
    }

    fun roundToRealisticGymWeight(
        rawWeightKg: Double,
        incrementKg: Double = DEFAULT_INCREMENT_KG,
        minWeightKg: Double = 0.0
    ): Double {
        if (rawWeightKg <= 0.0 && minWeightKg <= 0.0) return 0.0
        val step = if (incrementKg > 0.0) incrementKg else DEFAULT_INCREMENT_KG
        val rounded = (rawWeightKg / step).roundToInt() * step
        return maxOf(minWeightKg, rounded)
    }

    companion object {
        const val DEFAULT_INCREMENT_KG = 2.5
    }
}
