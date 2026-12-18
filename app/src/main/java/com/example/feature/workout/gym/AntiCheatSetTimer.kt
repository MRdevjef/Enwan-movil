package com.example.feature.workout.gym

import com.example.domain.model.ExerciseModel
import com.example.domain.model.TrackingType
import kotlin.math.ceil

data class AntiCheatSetStatus(
    val elapsedSeconds: Int,
    val minimumRequiredSeconds: Int
) {
    val isUnlocked: Boolean
        get() = elapsedSeconds >= minimumRequiredSeconds

    val remainingSeconds: Int
        get() = (minimumRequiredSeconds - elapsedSeconds).coerceAtLeast(0)

    val progress: Float
        get() = if (minimumRequiredSeconds <= 0) 1f else {
            (elapsedSeconds.toFloat() / minimumRequiredSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

/**
 * Temporizador fisiológico anti-trampa para Modo Gimnasio (sin cámara).
 * Bloquea el registro de serie hasta que transcurra al menos
 * `reps * minSecondsPerRep * 0.75` segundos reales de ejecución.
 */
object AntiCheatSetTimer {

    fun computeMinimumSetSeconds(
        trackingType: TrackingType,
        targetReps: Int,
        targetDurationSec: Int,
        minSecondsPerRep: Double?
    ): Int {
        return when (trackingType) {
            TrackingType.REPS -> {
                val perRep = (minSecondsPerRep ?: 2.0).coerceIn(1.2, 6.0)
                val raw = ceil(targetReps.coerceAtLeast(1) * perRep * 0.75).toInt()
                raw.coerceIn(8, 120)
            }
            TrackingType.DURATION_SEC -> {
                val raw = ceil(targetDurationSec.coerceAtLeast(10) * 0.75).toInt()
                raw.coerceIn(8, 120)
            }
        }
    }

    fun computeMinimumSetSeconds(
        exercise: ExerciseModel,
        targetReps: Int,
        targetDurationSec: Int
    ): Int = computeMinimumSetSeconds(
        trackingType = exercise.trackingType,
        targetReps = targetReps,
        targetDurationSec = targetDurationSec,
        minSecondsPerRep = exercise.minSecondsPerRep
    )

    fun evaluate(elapsedSeconds: Int, minimumRequiredSeconds: Int): AntiCheatSetStatus {
        return AntiCheatSetStatus(
            elapsedSeconds = elapsedSeconds.coerceAtLeast(0),
            minimumRequiredSeconds = minimumRequiredSeconds.coerceAtLeast(1)
        )
    }
}
