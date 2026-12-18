package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val biologicalSex: String = "MASCULINO",
    val ageYears: Int = 26,
    val heightCm: Int = 175,
    val currentWeightKg: Double = 72.0,
    val bmiValue: Double = 23.5,
    val goal: String = "GANAR_MASA",
    val experienceLevel: String = "INTERMEDIO",
    val environment: String = "CASA",
    val homeEquipmentCsv: String = "PESO_CORPORAL",
    val gymLatitude: Double? = null,
    val gymLongitude: Double? = null,
    val gymRadiusMeters: Int = 80,
    val sessionDurationMinutes: Int = 45,
    val weeklyTargetDays: Int = 4,
    val coachPersonality: String = "EQUILIBRADO",
    val coachExigencyLevel: Int = 5,
    val healthDisclaimerAccepted: Boolean = false,
    val healthDisclaimerAcceptedAtMillis: Long = 0L,
    val voltPoints: Long = 0L,
    val nutritionInterestOptIn: Boolean = false,
    val nutritionWaitlist: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val pendingSync: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
