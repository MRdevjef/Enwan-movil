package com.example.feature.workout

import com.example.domain.engine.OverloadDecision
import com.example.domain.engine.PlannedExerciseSet
import com.example.domain.engine.WorkoutDayPlan
import com.example.domain.gamification.GamifiedPointsBreakdown
import com.example.domain.model.ExerciseModel
import com.example.domain.model.TrainingEnvironment
import com.example.feature.workout.gym.AntiCheatSetStatus
import com.example.feature.workout.gym.GymLocationVerificationStatus
import com.example.feature.workout.gym.HeartRateVerificationResult
import kotlin.math.roundToLong

enum class SessionStepKind(val labelEs: String) {
    WARMUP("Calentamiento"),
    MAIN("Bloque Principal"),
    METABOLIC("Final Metabólico"),
    COOLDOWN("Enfriamiento")
}

data class SessionStepItem(
    val kind: SessionStepKind,
    val planned: PlannedExerciseSet
)

enum class WorkoutStage {
    LOADING,
    PRE_EXERCISE_INTRO,
    ACTIVE_EXERCISE,
    REST_COUNTDOWN,
    FATIGUE_FEEDBACK,
    SESSION_SUMMARY,
    ERROR
}

data class CompletedExerciseLog(
    val kind: SessionStepKind = SessionStepKind.MAIN,
    val planned: PlannedExerciseSet,
    val completedSets: Int,
    val completedRepsPerSet: List<Int>,
    val totalDurationSec: Int,
    val usedWeightKg: Double?
)

data class VoltPointsBreakdown(
    val basePoints: Long,
    val gpsMultiplier: Double,
    val heartRateMultiplier: Double,
    val rescueMultiplier: Double,
    val finalPoints: Long
)

object WorkoutPointsCalculator {

    fun calculate(
        completedSets: Int,
        totalVolumeKg: Double,
        gpsVerified: Boolean,
        heartRateVerified: Boolean,
        planMultiplier: Double
    ): VoltPointsBreakdown {
        val safeSets = completedSets.coerceAtLeast(1)
        val safeVolume = totalVolumeKg.coerceAtLeast(0.0)
        val base = 50L + (safeSets * 14L) + (safeVolume / 90.0).roundToLong()

        val gpsMult = if (gpsVerified) 1.5 else 1.0
        val hrMult = if (heartRateVerified) 2.0 else 1.0
        val verificationMult = (gpsMult * hrMult).coerceAtMost(3.0)
        val safePlanMult = planMultiplier.coerceIn(0.25, 2.0)

        val finalPts = (base * verificationMult * safePlanMult).roundToLong().coerceIn(10L, 15_000L)
        return VoltPointsBreakdown(
            basePoints = base,
            gpsMultiplier = gpsMult,
            heartRateMultiplier = hrMult,
            rescueMultiplier = safePlanMult,
            finalPoints = finalPts
        )
    }
}

data class WorkoutSessionUiState(
    val stage: WorkoutStage = WorkoutStage.LOADING,
    val isRescueMode: Boolean = false,
    val environment: TrainingEnvironment = TrainingEnvironment.CASA,
    val dayPlan: WorkoutDayPlan? = null,
    val steps: List<SessionStepItem> = emptyList(),
    val currentStepIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val currentWeightKg: Double? = null,
    val introDurationSec: Int = 8,
    val activeElapsedSeconds: Int = 0,
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 0,
    val useManualHomeFallback: Boolean = false,
    val isVoiceMuted: Boolean = false,
    val isPaused: Boolean = false,
    val coachBannerText: String? = null,
    val antiCheatStatus: AntiCheatSetStatus = AntiCheatSetStatus(0, 12),
    val gpsStatus: GymLocationVerificationStatus = GymLocationVerificationStatus(),
    val heartRateStatus: HeartRateVerificationResult = HeartRateVerificationResult(),
    val swapAlternatives: List<ExerciseModel> = emptyList(),
    val showSwapDialog: Boolean = false,
    val showDiscomfortModal: Boolean = false,
    val selectedFatigueRating: Int = 3,
    val isSavingSummary: Boolean = false,
    val completedSetsTotal: Int = 0,
    val totalVolumeKg: Double = 0.0,
    val totalDurationMinutes: Int = 1,
    val caloriesBurnedKcal: Double = 0.0,
    val pointsBreakdown: VoltPointsBreakdown? = null,
    val gamifiedBreakdown: GamifiedPointsBreakdown? = null,
    val overloadDecisions: List<OverloadDecision> = emptyList(),
    val errorMessage: String? = null
) {
    val currentStep: SessionStepItem?
        get() = steps.getOrNull(currentStepIndex)

    val overallProgress: Float
        get() = if (steps.isEmpty()) 0f else {
            ((currentStepIndex.toFloat()) / steps.size.toFloat()).coerceIn(0f, 1f)
        }
}
