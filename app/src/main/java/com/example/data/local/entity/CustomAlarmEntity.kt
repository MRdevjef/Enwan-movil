package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_alarms")
data class CustomAlarmEntity(
    @PrimaryKey val alarmId: String,
    val userId: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val daysOfWeekMask: Int,
    val enabled: Boolean = true,
    val sergeantModeEnabled: Boolean = false,
    val audioSourceType: String = "SYSTEM",
    val audioUriOrPath: String? = null,
    val audioDisplayName: String = "Tono del sistema",
    val createdAtMillis: Long = System.currentTimeMillis()
)
