package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey val logId: String,
    val userId: String,
    val weightKg: Double,
    val bodyFatPercent: Double? = null,
    val note: String? = null,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)
