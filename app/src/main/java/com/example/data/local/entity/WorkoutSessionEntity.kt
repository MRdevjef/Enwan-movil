package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val sessionId: String,
    val userId: String,
    val routineTitle: String,
    val durationMinutes: Int,
    val totalVolumeKg: Double,
    val completedSets: Int,
    val voltPointsEarned: Long,
    val averageHeartRateBpm: Int? = null,
    val caloriesBurnedKcal: Double = 0.0,
    val isRescueSession: Boolean = false,
    val verificationMultiplier: Double = 1.0,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)
