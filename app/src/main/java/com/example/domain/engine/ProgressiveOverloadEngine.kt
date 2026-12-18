package com.example.domain.engine

import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrackingType
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Motor determinista de sobrecarga progresiva y gestión de fatiga (escala 1..5).
 */
@Singleton
class ProgressiveOverloadEngine @Inject constructor() {

    fun evaluateSession(
        exercise: ExerciseModel,
        currentState: ExerciseProgressState,
        completedSets: Int,
        completedRepsPerSet: List<Int>,
        completedDurationSec: Int = currentState.targetWorkSeconds,
        fatigueRating: Int,
        repRangeMin: Int = 8,
        repRangeMax: Int = 12,
        availableCatalog: List<ExerciseModel> = emptyList(),
        availableHomeEquipment: Set<HomeEquipmentItem> = setOf(HomeEquipmentItem.PESO_CORPORAL)
    ): OverloadDecision {
        val fatigue = fatigueRating.coerceIn(1, 5)
        val hitTarget = when (exercise.trackingType) {
            TrackingType.REPS -> {
                completedSets >= currentState.targetSets &&
                    completedRepsPerSet.size >= currentState.targetSets &&
                    completedRepsPerSet.take(currentState.targetSets).all { it >= currentState.targetReps }
            }
            TrackingType.DURATION_SEC -> {
                completedSets >= currentState.targetSets &&
                    completedDurationSec >= currentState.targetWorkSeconds
            }
        }

        val newLowFatigueStreak = if (fatigue <= 2 && hitTarget) {
            currentState.consecutiveLowFatigueCount + 1
        } else {
            0
        }
        val newMaxFatigueStreak = if (fatigue == 5) {
            currentState.consecutiveMaxFatigueCount + 1
        } else {
            0
        }

        // Regla prioritaria de seguridad: 2 sesiones seguidas con fatiga 5 -> Semana de descarga
        if (newMaxFatigueStreak >= 2) {
            return applyDeload(
                exercise = exercise,
                currentState = currentState,
                fatigue = fatigue
            )
        }

        return when (exercise.environment) {
            ExerciseEnvironment.GYM -> evaluateGymDoubleProgression(
                exercise = exercise,
                currentState = currentState,
                hitTarget = hitTarget,
                fatigue = fatigue,
                lowFatigueStreak = newLowFatigueStreak,
                maxFatigueStreak = newMaxFatigueStreak,
                repRangeMin = repRangeMin,
                repRangeMax = repRangeMax
            )
            ExerciseEnvironment.HOME -> evaluateHomeProgression(
                exercise = exercise,
                currentState = currentState,
                hitTarget = hitTarget,
                fatigue = fatigue,
                lowFatigueStreak = newLowFatigueStreak,
                maxFatigueStreak = newMaxFatigueStreak,
                availableCatalog = availableCatalog,
                availableHomeEquipment = availableHomeEquipment
            )
        }
    }

    private fun applyDeload(
        exercise: ExerciseModel,
        currentState: ExerciseProgressState,
        fatigue: Int
    ): OverloadDecision {
        val minWeight = (exercise.minStartWeightKg ?: 0.0).coerceAtLeast(0.0)
        val step = (exercise.weightIncrementKg ?: 2.5).let { if (it > 0.0) it else 2.5 }

        val deloadWeight = if (currentState.currentWeightKg > minWeight && currentState.currentWeightKg > 0.0) {
            val rawReduced = currentState.currentWeightKg * 0.90
            val rounded = (rawReduced / step).roundToInt() * step
            maxOf(minWeight, rounded)
        } else {
            currentState.currentWeightKg
        }

        val deloadSets = if (deloadWeight == currentState.currentWeightKg || exercise.environment == ExerciseEnvironment.HOME) {
            (currentState.targetSets - 1).coerceAtLeast(2)
        } else {
            currentState.targetSets
        }

        val updated = currentState.copy(
            currentWeightKg = deloadWeight,
            targetSets = deloadSets,
            consecutiveLowFatigueCount = 0,
            consecutiveMaxFatigueCount = 0,
            isDeloadWeek = true,
            lastFatigueRating = fatigue
        )

        return OverloadDecision(
            previousState = currentState,
            updatedState = updated,
            actionType = OverloadActionType.DELOAD_REDUCTION,
            nextExerciseId = exercise.id,
            messageEs = "Dos sesiones al límite: activamos descarga (-10% carga o -1 serie) para recuperar fuerte."
        )
    }

    private fun evaluateGymDoubleProgression(
        exercise: ExerciseModel,
        currentState: ExerciseProgressState,
        hitTarget: Boolean,
        fatigue: Int,
        lowFatigueStreak: Int,
        maxFatigueStreak: Int,
        repRangeMin: Int,
        repRangeMax: Int
    ): OverloadDecision {
        val increment = (exercise.weightIncrementKg ?: 0.0).coerceAtLeast(0.0)
        val canIncreaseWeight = increment > 0.0

        if (fatigue <= 3 && hitTarget) {
            // Aceleración si marcó fatiga 1–2 dos sesiones seguidas
            if (lowFatigueStreak >= 2 && canIncreaseWeight) {
                val nextWeight = currentState.currentWeightKg + increment
                val updated = currentState.copy(
                    currentWeightKg = nextWeight,
                    targetReps = repRangeMin,
                    consecutiveLowFatigueCount = 0,
                    consecutiveMaxFatigueCount = maxFatigueStreak,
                    isDeloadWeek = false,
                    lastFatigueRating = fatigue
                )
                return OverloadDecision(
                    previousState = currentState,
                    updatedState = updated,
                    actionType = OverloadActionType.ACCELERATED_WEIGHT_INCREASE,
                    nextExerciseId = exercise.id,
                    messageEs = "¡Nivel sobrado! Aceleramos subida a $nextWeight kg (${repRangeMin} reps)."
                )
            }

            if (exercise.trackingType == TrackingType.REPS) {
                // Tope del rango -> subir peso en weightIncrementKg y reiniciar al piso del rango
                if (currentState.targetReps >= repRangeMax && canIncreaseWeight) {
                    val nextWeight = currentState.currentWeightKg + increment
                    val updated = currentState.copy(
                        currentWeightKg = nextWeight,
                        targetReps = repRangeMin,
                        consecutiveLowFatigueCount = lowFatigueStreak,
                        consecutiveMaxFatigueCount = maxFatigueStreak,
                        isDeloadWeek = false,
                        lastFatigueRating = fatigue
                    )
                    return OverloadDecision(
                        previousState = currentState,
                        updatedState = updated,
                        actionType = OverloadActionType.WEIGHT_INCREASE_DOUBLE_PROGRESSION,
                        nextExerciseId = exercise.id,
                        messageEs = "¡Tope de $repRangeMax reps superado! Subes a $nextWeight kg y reinicias en $repRangeMin reps."
                    )
                }

                val repJump = if (fatigue <= 2) 2 else 1
                val nextReps = (currentState.targetReps + repJump).coerceAtMost(repRangeMax)
                val updated = currentState.copy(
                    targetReps = nextReps,
                    consecutiveLowFatigueCount = lowFatigueStreak,
                    consecutiveMaxFatigueCount = maxFatigueStreak,
                    isDeloadWeek = false,
                    lastFatigueRating = fatigue
                )
                return OverloadDecision(
                    previousState = currentState,
                    updatedState = updated,
                    actionType = OverloadActionType.REPS_INCREASE,
                    nextExerciseId = exercise.id,
                    messageEs = "Progresión limpia: próxima meta $nextReps reps con ${currentState.currentWeightKg} kg."
                )
            } else {
                val nextSeconds = (currentState.targetWorkSeconds + 5).coerceAtMost(60)
                val updated = currentState.copy(
                    targetWorkSeconds = nextSeconds,
                    consecutiveLowFatigueCount = lowFatigueStreak,
                    consecutiveMaxFatigueCount = maxFatigueStreak,
                    isDeloadWeek = false,
                    lastFatigueRating = fatigue
                )
                return OverloadDecision(
                    previousState = currentState,
                    updatedState = updated,
                    actionType = OverloadActionType.REPS_INCREASE,
                    nextExerciseId = exercise.id,
                    messageEs = "Subimos el tiempo bajo tensión a ${nextSeconds}s."
                )
            }
        }

        val consolidated = currentState.copy(
            consecutiveLowFatigueCount = lowFatigueStreak,
            consecutiveMaxFatigueCount = maxFatigueStreak,
            isDeloadWeek = false,
            lastFatigueRating = fatigue
        )
        return OverloadDecision(
            previousState = currentState,
            updatedState = consolidated,
            actionType = OverloadActionType.CONSOLIDATE,
            nextExerciseId = exercise.id,
            messageEs = "Mantenemos carga actual para consolidar técnica y completar todas las reps limpias."
        )
    }

    private fun evaluateHomeProgression(
        exercise: ExerciseModel,
        currentState: ExerciseProgressState,
        hitTarget: Boolean,
        fatigue: Int,
        lowFatigueStreak: Int,
        maxFatigueStreak: Int,
        availableCatalog: List<ExerciseModel>,
        availableHomeEquipment: Set<HomeEquipmentItem>
    ): OverloadDecision {
        if (fatigue <= 3 && hitTarget) {
            val nextProgression = findNextLeverageProgression(
                currentExercise = exercise,
                catalog = availableCatalog,
                availableHomeEquipment = availableHomeEquipment
            )

            // Si completó Semana 3+ o lleva 2 sesiones muy fáciles -> sube de palanca si existe
            if (nextProgression != null && (currentState.progressionWeek >= 3 || lowFatigueStreak >= 2)) {
                val updated = currentState.copy(
                    targetReps = 8,
                    targetWorkSeconds = 40,
                    targetRestSeconds = 20,
                    activeRestEnabled = false,
                    progressionWeek = 1,
                    consecutiveLowFatigueCount = 0,
                    consecutiveMaxFatigueCount = maxFatigueStreak,
                    isDeloadWeek = false,
                    lastFatigueRating = fatigue,
                    activeProgressionExerciseId = nextProgression.id
                )
                return OverloadDecision(
                    previousState = currentState,
                    updatedState = updated,
                    actionType = OverloadActionType.HOME_LEVERAGE_UPGRADE,
                    nextExerciseId = nextProgression.id,
                    messageEs = "¡Nivel desbloqueado! Pasas a ${nextProgression.name} para seguir progresando."
                )
            }

            // Semana 1 (40s/20s pasivo) -> Semana 2 (descanso activo)
            if (currentState.progressionWeek <= 1 && !currentState.activeRestEnabled) {
                val updated = currentState.copy(
                    progressionWeek = 2,
                    activeRestEnabled = true,
                    consecutiveLowFatigueCount = lowFatigueStreak,
                    consecutiveMaxFatigueCount = maxFatigueStreak,
                    isDeloadWeek = false,
                    lastFatigueRating = fatigue
                )
                return OverloadDecision(
                    previousState = currentState,
                    updatedState = updated,
                    actionType = OverloadActionType.HOME_ACTIVE_REST_UNLOCKED,
                    nextExerciseId = exercise.id,
                    messageEs = "Semana 2 desbloqueada: activamos descanso activo entre series."
                )
            }

            // Semana 2 -> Semana 3 (+reps / +tiempo de trabajo)
            val nextReps = (currentState.targetReps + 2).coerceAtMost(22)
            val nextWorkSec = (currentState.targetWorkSeconds + 5).coerceAtMost(60)
            val updated = currentState.copy(
                progressionWeek = (currentState.progressionWeek + 1).coerceAtMost(4),
                targetReps = nextReps,
                targetWorkSeconds = nextWorkSec,
                consecutiveLowFatigueCount = lowFatigueStreak,
                consecutiveMaxFatigueCount = maxFatigueStreak,
                isDeloadWeek = false,
                lastFatigueRating = fatigue
            )
            return OverloadDecision(
                previousState = currentState,
                updatedState = updated,
                actionType = OverloadActionType.HOME_VOLUME_INCREASE,
                nextExerciseId = exercise.id,
                messageEs = "Subimos volumen en casa: $nextReps reps / ${nextWorkSec}s de trabajo."
            )
        }

        val consolidated = currentState.copy(
            consecutiveLowFatigueCount = lowFatigueStreak,
            consecutiveMaxFatigueCount = maxFatigueStreak,
            isDeloadWeek = false,
            lastFatigueRating = fatigue
        )
        return OverloadDecision(
            previousState = currentState,
            updatedState = consolidated,
            actionType = OverloadActionType.CONSOLIDATE,
            nextExerciseId = exercise.id,
            messageEs = "Consolidamos el volumen actual antes de avanzar de variante."
        )
    }

    private fun findNextLeverageProgression(
        currentExercise: ExerciseModel,
        catalog: List<ExerciseModel>,
        availableHomeEquipment: Set<HomeEquipmentItem>
    ): ExerciseModel? {
        return catalog
            .filter {
                it.environment == ExerciseEnvironment.HOME &&
                    it.progressionGroupId == currentExercise.progressionGroupId &&
                    it.progressionOrder > currentExercise.progressionOrder &&
                    it.canPerformAtHome(availableHomeEquipment)
            }
            .minByOrNull { it.progressionOrder }
    }
}
