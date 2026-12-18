package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.engine.ExerciseProgressState

@Entity(tableName = "exercise_progress")
data class ExerciseProgressEntity(
    @PrimaryKey val progressKey: String,
    val userId: String,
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
    val activeProgressionExerciseId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): ExerciseProgressState = ExerciseProgressState(
        exerciseId = exerciseId,
        currentWeightKg = currentWeightKg,
        manualBaselineWeightKg = manualBaselineWeightKg,
        targetReps = targetReps,
        targetSets = targetSets,
        targetWorkSeconds = targetWorkSeconds,
        targetRestSeconds = targetRestSeconds,
        activeRestEnabled = activeRestEnabled,
        progressionWeek = progressionWeek,
        consecutiveLowFatigueCount = consecutiveLowFatigueCount,
        consecutiveMaxFatigueCount = consecutiveMaxFatigueCount,
        isDeloadWeek = isDeloadWeek,
        lastFatigueRating = lastFatigueRating,
        activeProgressionExerciseId = activeProgressionExerciseId
    )

    companion object {
        fun key(userId: String, exerciseId: String): String = "${userId}_$exerciseId"

        fun fromDomain(userId: String, state: ExerciseProgressState): ExerciseProgressEntity =
            ExerciseProgressEntity(
                progressKey = key(userId, state.exerciseId),
                userId = userId,
                exerciseId = state.exerciseId,
                currentWeightKg = state.currentWeightKg,
                manualBaselineWeightKg = state.manualBaselineWeightKg,
                targetReps = state.targetReps,
                targetSets = state.targetSets,
                targetWorkSeconds = state.targetWorkSeconds,
                targetRestSeconds = state.targetRestSeconds,
                activeRestEnabled = state.activeRestEnabled,
                progressionWeek = state.progressionWeek,
                consecutiveLowFatigueCount = state.consecutiveLowFatigueCount,
                consecutiveMaxFatigueCount = state.consecutiveMaxFatigueCount,
                isDeloadWeek = state.isDeloadWeek,
                lastFatigueRating = state.lastFatigueRating,
                activeProgressionExerciseId = state.activeProgressionExerciseId,
                updatedAtMillis = System.currentTimeMillis()
            )
    }
}
