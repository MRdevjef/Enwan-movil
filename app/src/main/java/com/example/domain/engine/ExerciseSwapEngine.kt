package com.example.domain.engine

import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.TrainingEnvironment
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Motor instantáneo de reemplazo (Swap) por máquina ocupada o molestia articular,
 * manteniendo patrón biomecánico, nivel compatible y duración total de la rutina.
 */
@Singleton
class ExerciseSwapEngine @Inject constructor() {

    fun findSwapAlternatives(
        exerciseToReplace: ExerciseModel,
        currentSessionExerciseIds: Set<String>,
        profile: EngineUserProfile,
        catalog: List<ExerciseModel>,
        maxResults: Int = 3
    ): List<ExerciseModel> {
        return catalog
            .asSequence()
            .filter { candidate ->
                candidate.id != exerciseToReplace.id &&
                    candidate.id !in currentSessionExerciseIds &&
                    candidate.environment == exerciseToReplace.environment &&
                    candidate.swapGroup == exerciseToReplace.swapGroup &&
                    isEquipmentAvailable(candidate, profile)
            }
            .sortedWith(
                compareBy<ExerciseModel>(
                    { abs(it.difficulty - exerciseToReplace.difficulty) },
                    { if (it.trackingType == exerciseToReplace.trackingType) 0 else 1 },
                    { if (it.movementPattern == exerciseToReplace.movementPattern) 0 else 1 },
                    { it.progressionOrder }
                )
            )
            .take(maxResults.coerceIn(1, 3))
            .toList()
    }

    fun swapExerciseInPlan(
        dayPlan: WorkoutDayPlan,
        exerciseIdToReplace: String,
        replacement: ExerciseModel,
        profile: EngineUserProfile,
        startingWeightCalculator: StartingWeightCalculator,
        progressMap: Map<String, ExerciseProgressState> = emptyMap()
    ): WorkoutDayPlan {
        fun replaceInBlock(block: List<PlannedExerciseSet>): List<PlannedExerciseSet> {
            return block.map { planned ->
                if (planned.exercise.id != exerciseIdToReplace) {
                    planned
                } else {
                    val savedState = progressMap[replacement.id]
                    val newWeight = if (profile.environment == TrainingEnvironment.GIMNASIO) {
                        val baseline = savedState?.manualBaselineWeightKg
                            ?: savedState?.currentWeightKg?.takeIf { it > 0.0 }
                        startingWeightCalculator.calculateInitialWeightKg(
                            exercise = replacement,
                            profile = profile,
                            manualOverrideKg = baseline
                        ).takeIf { it > 0.0 }
                    } else {
                        null
                    }
                    planned.copy(
                        exercise = replacement,
                        suggestedWeightKg = newWeight,
                        coachingNote = "Reemplazo instantáneo por ${planned.exercise.name}."
                    )
                }
            }
        }

        // La duración total y tiempos de bloque permanecen idénticos
        return dayPlan.copy(
            warmup = replaceInBlock(dayPlan.warmup),
            mainBlock = replaceInBlock(dayPlan.mainBlock),
            metabolicBlock = replaceInBlock(dayPlan.metabolicBlock),
            cooldown = replaceInBlock(dayPlan.cooldown)
        )
    }

    private fun isEquipmentAvailable(
        exercise: ExerciseModel,
        profile: EngineUserProfile
    ): Boolean {
        return when (exercise.environment) {
            ExerciseEnvironment.HOME -> exercise.canPerformAtHome(profile.availableHomeEquipment)
            ExerciseEnvironment.GYM -> true
        }
    }
}
