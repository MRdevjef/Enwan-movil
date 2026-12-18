package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shield_usages")
data class ShieldUsageEntity(
    @PrimaryKey val usageId: String,
    val userId: String,
    val epochDay: Long,
    val reasonKey: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
