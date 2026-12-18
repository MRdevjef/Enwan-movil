package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "streak_states")
data class StreakStateEntity(
    @PrimaryKey val userId: String,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val shieldsAvailable: Int,
    val lastWorkoutEpochDay: Long,
    val lastShieldGrantYearMonth: String = "",
    val pendingSync: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
