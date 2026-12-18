package com.example.data.remote.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val biologicalSex: String = "MASCULINO",
    val ageYears: Long = 26L,
    val heightCm: Long = 175L,
    val currentWeightKg: Double = 72.0,
    val bmiValue: Double = 23.5,
    val goal: String = "GANAR_MASA",
    val experienceLevel: String = "INTERMEDIO",
    val environment: String = "CASA",
    val homeEquipment: List<String> = listOf("PESO_CORPORAL"),
    val gymLatitude: Double? = null,
    val gymLongitude: Double? = null,
    val gymRadiusMeters: Long = 80L,
    val sessionDurationMinutes: Long = 45L,
    val weeklyTargetDays: Long = 4L,
    val coachPersonality: String = "EQUILIBRADO",
    val coachExigencyLevel: Long = 5L,
    val healthDisclaimerAccepted: Boolean = false,
    val healthDisclaimerAcceptedAtMillis: Long = 0L,
    val voltPoints: Long = 0L,
    val nutritionInterestOptIn: Boolean = false,
    val nutritionWaitlist: Boolean = false,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreWorkoutSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val routineTitle: String = "",
    val durationMinutes: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val completedSets: Long = 0L,
    val voltPointsEarned: Long = 0L,
    val averageHeartRateBpm: Long? = null,
    val caloriesBurnedKcal: Double = 0.0,
    val isRescueSession: Boolean = false,
    val completedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreWeightLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 0.0,
    val bodyFatPercent: Double? = null,
    val note: String? = null,
    val recordedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStreakState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentStreakDays: Long = 0L,
    val longestStreakDays: Long = 0L,
    val shieldsAvailable: Long = 0L,
    val lastWorkoutEpochDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreNutritionInterest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val interested: Boolean = false,
    val focusArea: String = "MANTENER_SALUD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
