package com.example.domain.engine

import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.BiologicalSex
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.MuscleGroup
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal

data class EngineUserProfile(
    val uid: String = "",
    val biologicalSex: BiologicalSex,
    val ageYears: Int,
    val heightCm: Int = 175,
    val bodyWeightKg: Double,
    val goal: TrainingGoal,
    val experienceLevel: ExperienceLevel,
    val environment: TrainingEnvironment,
    val availableHomeEquipment: Set<HomeEquipmentItem> = setOf(HomeEquipmentItem.PESO_CORPORAL),
    val daysPerWeek: Int,
    val sessionMinutes: Int
) {
    val catalogEnvironment: ExerciseEnvironment
        get() = when (environment) {
            TrainingEnvironment.CASA -> ExerciseEnvironment.HOME
            TrainingEnvironment.GIMNASIO -> ExerciseEnvironment.GYM
        }
}

fun UserProfileEntity.toEngineProfile(): EngineUserProfile = EngineUserProfile(
    uid = uid,
    biologicalSex = BiologicalSex.fromKey(biologicalSex),
    ageYears = ageYears,
    heightCm = heightCm,
    bodyWeightKg = currentWeightKg,
    goal = TrainingGoal.fromKey(goal),
    experienceLevel = ExperienceLevel.fromKey(experienceLevel),
    environment = TrainingEnvironment.fromKey(environment),
    availableHomeEquipment = HomeEquipmentItem.parseCsv(homeEquipmentCsv),
    daysPerWeek = weeklyTargetDays.coerceIn(3, 6),
    sessionMinutes = sessionDurationMinutes
)

enum class SplitType(val displayNameEs: String) {
    FULL_BODY_ABC("Full Body A/B/C"),
    UPPER_LOWER("Torso / Pierna"),
    PPL_HYBRID("Push / Pull / Legs / Upper / Lower"),
    EXPRESS_RESCUE_10("Rescate Exprés 10 min")
}

data class PlannedExerciseSet(
    val exercise: ExerciseModel,
    val sets: Int,
    val targetReps: Int,
    val targetDurationSec: Int,
    val workSeconds: Int,
    val restSeconds: Int,
    val activeRest: Boolean = false,
    val repRangeMin: Int = 8,
    val repRangeMax: Int = 12,
    val suggestedWeightKg: Double? = null,
    val progressionWeek: Int = 1,
    val coachingNote: String = ""
)

data class WorkoutDayPlan(
    val dayIndex: Int,
    val splitType: SplitType,
    val dayTitle: String,
    val targetMuscles: List<MuscleGroup>,
    val isActiveRecoveryDay: Boolean = false,
    val warmupMinutes: Int,
    val mainMinutes: Int,
    val metabolicMinutes: Int,
    val cooldownMinutes: Int,
    val totalMinutes: Int,
    val warmup: List<PlannedExerciseSet>,
    val mainBlock: List<PlannedExerciseSet>,
    val metabolicBlock: List<PlannedExerciseSet>,
    val cooldown: List<PlannedExerciseSet>,
    val voltPointsMultiplier: Double = 1.0,
    val preservesStreakWithoutShield: Boolean = false
)

data class WeeklyWorkoutPlan(
    val splitType: SplitType,
    val trainingDays: List<WorkoutDayPlan>,
    val activeRecoveryDaysCount: Int,
    val rationaleEs: String
)

data class ExerciseProgressState(
    val exerciseId: String,
    val currentWeightKg: Double = 0.0,
    val manualBaselineWeightKg: Double? = null,
    val targetReps: Int = 10,
    val targetSets: Int = 3,
    val targetWorkSeconds: Int = 40,
    val targetRestSeconds: Int = 20,
    val activeRestEnabled: Boolean = false,
    val progressionWeek: Int = 1,
    val consecutiveLowFatigueCount: Int = 0,
    val consecutiveMaxFatigueCount: Int = 0,
    val isDeloadWeek: Boolean = false,
    val lastFatigueRating: Int? = null,
    val activeProgressionExerciseId: String? = null
)

enum class OverloadActionType {
    WEIGHT_INCREASE_DOUBLE_PROGRESSION,
    ACCELERATED_WEIGHT_INCREASE,
    REPS_INCREASE,
    HOME_ACTIVE_REST_UNLOCKED,
    HOME_VOLUME_INCREASE,
    HOME_LEVERAGE_UPGRADE,
    DELOAD_REDUCTION,
    CONSOLIDATE
}

data class OverloadDecision(
    val previousState: ExerciseProgressState,
    val updatedState: ExerciseProgressState,
    val actionType: OverloadActionType,
    val nextExerciseId: String,
    val messageEs: String
)
