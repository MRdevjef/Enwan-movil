package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "volt_ledger")
data class VoltLedgerEntity(
    @PrimaryKey val entryId: String,
    val userId: String,
    val deltaPoints: Long,
    val balanceAfter: Long,
    val reason: String,
    val verificationLabel: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
