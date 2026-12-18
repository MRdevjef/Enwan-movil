package com.example.data.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.core.network.ConnectivityObserver
import com.example.data.local.EnWanPreferences
import com.example.data.local.dao.CustomAlarmDao
import com.example.data.local.dao.ExerciseDao
import com.example.data.local.dao.ExerciseProgressDao
import com.example.data.local.dao.ShieldUsageDao
import com.example.data.local.dao.StreakStateDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.VoltLedgerDao
import com.example.data.local.dao.WeightLogDao
import com.example.data.local.dao.WorkoutSessionDao
import com.example.data.local.entity.CustomAlarmEntity
import com.example.data.local.entity.ExerciseProgressEntity
import com.example.data.local.entity.ShieldUsageEntity
import com.example.data.local.entity.StreakStateEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.VoltLedgerEntity
import com.example.data.local.entity.WeightLogEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.domain.engine.ExerciseProgressState
import com.example.domain.gamification.GamificationEngine
import com.example.domain.gamification.PercanceReason
import com.example.domain.model.ExerciseModel
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.model.FirestoreStreakState
import com.example.data.remote.model.FirestoreUserProfile
import com.example.data.remote.model.FirestoreWeightLog
import com.example.data.remote.model.FirestoreWorkoutSummary
import com.example.data.sync.SyncWorker
import com.example.domain.math.SportsScienceCalculator
import com.example.domain.model.BiologicalSex
import com.example.domain.model.CoachPersonality
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

@Singleton
class SyncRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val connectivityObserver: ConnectivityObserver,
    private val userProfileDao: UserProfileDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val weightLogDao: WeightLogDao,
    private val streakStateDao: StreakStateDao,
    private val customAlarmDao: CustomAlarmDao,
    private val exerciseDao: ExerciseDao,
    private val exerciseProgressDao: ExerciseProgressDao,
    private val voltLedgerDao: VoltLedgerDao,
    private val shieldUsageDao: ShieldUsageDao,
    private val preferences: EnWanPreferences
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google antes de acceder a Firestore.")
    }

    fun observeProfile(uid: String): Flow<UserProfileEntity?> = userProfileDao.observeProfile(uid)

    fun observeStreak(uid: String): Flow<StreakStateEntity?> = streakStateDao.observeStreak(uid)

    fun observeWorkouts(uid: String): Flow<List<WorkoutSessionEntity>> = workoutSessionDao.observeSessions(uid)

    fun observeWeightLogs(uid: String): Flow<List<WeightLogEntity>> = weightLogDao.observeLogs(uid)

    fun observeAlarms(uid: String): Flow<List<CustomAlarmEntity>> = customAlarmDao.observeAlarms(uid)

    fun observeVoltLedger(uid: String): Flow<List<VoltLedgerEntity>> = voltLedgerDao.observeLedger(uid)

    fun observeShieldUsages(uid: String): Flow<List<ShieldUsageEntity>> = shieldUsageDao.observeUsages(uid)

    fun observePendingSyncCount(uid: String): Flow<Int> = combine(
        userProfileDao.observeProfile(uid),
        streakStateDao.observeStreak(uid),
        workoutSessionDao.observePendingCount(uid),
        weightLogDao.observePendingCount(uid)
    ) { profile, streak, workoutsPending, weightsPending ->
        var count = workoutsPending + weightsPending
        if (profile?.pendingSync == true) count += 1
        if (streak?.pendingSync == true) count += 1
        count
    }

    suspend fun checkOnboardingAndHydrate(uid: String): Result<Boolean> {
        val docPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "La sesión activa no coincide con el usuario solicitado." }

            val userSnapshot = db.collection("users").document(uid).get().await()
            if (userSnapshot.exists()) {
                val remoteProfile = userSnapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (remoteProfile != null) {
                    val equipmentItems = remoteProfile.homeEquipment
                        .mapNotNull { key -> HomeEquipmentItem.entries.firstOrNull { it.key == key } }
                        .toSet()
                        .ifEmpty { setOf(HomeEquipmentItem.PESO_CORPORAL) }
                    val entity = UserProfileEntity(
                        uid = uid,
                        displayName = remoteProfile.displayName,
                        email = remoteProfile.email,
                        biologicalSex = BiologicalSex.fromKey(remoteProfile.biologicalSex).key,
                        ageYears = remoteProfile.ageYears.toInt().coerceIn(14, 100),
                        heightCm = remoteProfile.heightCm.toInt().coerceIn(100, 250),
                        currentWeightKg = remoteProfile.currentWeightKg.coerceIn(25.0, 350.0),
                        bmiValue = remoteProfile.bmiValue.coerceIn(8.0, 100.0),
                        goal = TrainingGoal.fromKey(remoteProfile.goal).key,
                        experienceLevel = ExperienceLevel.fromKey(remoteProfile.experienceLevel).key,
                        environment = TrainingEnvironment.fromKey(remoteProfile.environment).key,
                        homeEquipmentCsv = HomeEquipmentItem.toCsv(equipmentItems),
                        gymLatitude = remoteProfile.gymLatitude,
                        gymLongitude = remoteProfile.gymLongitude,
                        gymRadiusMeters = remoteProfile.gymRadiusMeters.toInt().coerceIn(20, 500),
                        sessionDurationMinutes = remoteProfile.sessionDurationMinutes.toInt().let {
                            if (it in listOf(20, 30, 45, 60)) it else 45
                        },
                        weeklyTargetDays = remoteProfile.weeklyTargetDays.toInt().coerceIn(1, 7),
                        coachPersonality = CoachPersonality.fromKey(remoteProfile.coachPersonality).key,
                        coachExigencyLevel = remoteProfile.coachExigencyLevel.toInt().coerceIn(1, 10),
                        healthDisclaimerAccepted = remoteProfile.healthDisclaimerAccepted,
                        healthDisclaimerAcceptedAtMillis = remoteProfile.healthDisclaimerAcceptedAtMillis,
                        voltPoints = remoteProfile.voltPoints,
                        nutritionInterestOptIn = remoteProfile.nutritionInterestOptIn,
                        nutritionWaitlist = remoteProfile.nutritionWaitlist,
                        onboardingCompleted = remoteProfile.onboardingCompleted,
                        pendingSync = false,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    userProfileDao.upsert(entity)
                    hydrateSubcollections(uid)
                    return Result.success(remoteProfile.onboardingCompleted)
                }
            }

            val localProfile = userProfileDao.getProfileOnce(uid)
            Result.success(localProfile?.onboardingCompleted == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            val localProfile = userProfileDao.getProfileOnce(uid)
            if (localProfile != null) {
                Result.success(localProfile.onboardingCompleted)
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun hydrateSubcollections(uid: String) {
        try {
            val streakSnap = db.collection("users").document(uid)
                .collection("streak_state").document("current").get().await()
            if (streakSnap.exists()) {
                streakSnap.toObject(
                    FirestoreStreakState::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.let { s ->
                    streakStateDao.upsert(
                        StreakStateEntity(
                            userId = uid,
                            currentStreakDays = s.currentStreakDays.toInt(),
                            longestStreakDays = s.longestStreakDays.toInt(),
                            shieldsAvailable = s.shieldsAvailable.toInt(),
                            lastWorkoutEpochDay = s.lastWorkoutEpochDay,
                            lastShieldGrantYearMonth = GamificationEngine.currentYearMonthKey(),
                            pendingSync = false
                        )
                    )
                }
            }

            val weightSnaps = db.collection("users").document(uid)
                .collection("weight_logs").get().await()
            weightSnaps.toObjects(
                FirestoreWeightLog::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).forEach { w ->
                weightLogDao.upsert(
                    WeightLogEntity(
                        logId = w.id,
                        userId = uid,
                        weightKg = w.weightKg,
                        bodyFatPercent = w.bodyFatPercent,
                        note = w.note,
                        recordedAtMillis = w.recordedAtMillis,
                        pendingSync = false
                    )
                )
            }

            val workoutSnaps = db.collection("users").document(uid)
                .collection("workout_summaries").get().await()
            workoutSnaps.toObjects(
                FirestoreWorkoutSummary::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).forEach { ws ->
                workoutSessionDao.upsert(
                    WorkoutSessionEntity(
                        sessionId = ws.id,
                        userId = uid,
                        routineTitle = ws.routineTitle,
                        durationMinutes = ws.durationMinutes.toInt(),
                        totalVolumeKg = ws.totalVolumeKg,
                        completedSets = ws.completedSets.toInt(),
                        voltPointsEarned = ws.voltPointsEarned,
                        averageHeartRateBpm = ws.averageHeartRateBpm?.toInt(),
                        caloriesBurnedKcal = ws.caloriesBurnedKcal,
                        isRescueSession = ws.isRescueSession,
                        completedAtMillis = ws.completedAtMillis,
                        pendingSync = false
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid")
        }
    }

    suspend fun completeOnboarding(
        uid: String,
        displayName: String,
        email: String,
        biologicalSex: BiologicalSex,
        ageYears: Int,
        heightCm: Int,
        weightKg: Double,
        goal: TrainingGoal,
        experience: ExperienceLevel,
        environment: TrainingEnvironment,
        homeEquipment: Set<HomeEquipmentItem>,
        gymLatitude: Double?,
        gymLongitude: Double?,
        sessionDurationMinutes: Int,
        weeklyTargetDays: Int,
        coachPersonality: CoachPersonality,
        coachExigencyLevel: Int,
        healthDisclaimerAcceptedAtMillis: Long,
        nutritionInterestOptIn: Boolean
    ): Result<Unit> {
        val cleanName = displayName.trim().ifBlank { "Atleta EnWan" }.take(80)
        val clampedAge = ageYears.coerceIn(14, 100)
        val clampedWeight = weightKg.coerceIn(25.0, 350.0)
        val clampedHeight = heightCm.coerceIn(100, 250)
        val clampedDays = weeklyTargetDays.coerceIn(1, 7)
        val safeDuration = if (sessionDurationMinutes in listOf(20, 30, 45, 60)) sessionDurationMinutes else 45
        val safeExigency = coachExigencyLevel.coerceIn(1, 10)
        val calculatedBmi = SportsScienceCalculator.calculateBmi(clampedWeight, clampedHeight)?.bmi ?: 22.0
        val equipmentCsv = HomeEquipmentItem.toCsv(homeEquipment)

        val profile = UserProfileEntity(
            uid = uid,
            displayName = cleanName,
            email = email.trim().take(120),
            biologicalSex = biologicalSex.key,
            ageYears = clampedAge,
            heightCm = clampedHeight,
            currentWeightKg = clampedWeight,
            bmiValue = calculatedBmi,
            goal = goal.key,
            experienceLevel = experience.key,
            environment = environment.key,
            homeEquipmentCsv = equipmentCsv,
            gymLatitude = if (environment == TrainingEnvironment.GIMNASIO) gymLatitude else null,
            gymLongitude = if (environment == TrainingEnvironment.GIMNASIO) gymLongitude else null,
            gymRadiusMeters = 80,
            sessionDurationMinutes = safeDuration,
            weeklyTargetDays = clampedDays,
            coachPersonality = coachPersonality.key,
            coachExigencyLevel = safeExigency,
            healthDisclaimerAccepted = true,
            healthDisclaimerAcceptedAtMillis = healthDisclaimerAcceptedAtMillis.coerceAtLeast(1L),
            voltPoints = 100L,
            nutritionInterestOptIn = nutritionInterestOptIn,
            nutritionWaitlist = false,
            onboardingCompleted = true,
            pendingSync = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        val initialStreak = StreakStateEntity(
            userId = uid,
            currentStreakDays = 0,
            longestStreakDays = 0,
            shieldsAvailable = GamificationEngine.MONTHLY_FREE_SHIELDS,
            lastWorkoutEpochDay = 0L,
            lastShieldGrantYearMonth = GamificationEngine.currentYearMonthKey(),
            pendingSync = true
        )
        val initialWeight = WeightLogEntity(
            logId = UUID.randomUUID().toString(),
            userId = uid,
            weightKg = clampedWeight,
            note = "Peso base inicial",
            recordedAtMillis = System.currentTimeMillis(),
            pendingSync = true
        )

        userProfileDao.upsert(profile)
        streakStateDao.upsert(initialStreak)
        weightLogDao.upsert(initialWeight)
        voltLedgerDao.insert(
            VoltLedgerEntity(
                entryId = "welcome_$uid",
                userId = uid,
                deltaPoints = 100L,
                balanceAfter = 100L,
                reason = "Bono de bienvenida EnWan",
                verificationLabel = "Registro inicial",
                createdAtMillis = System.currentTimeMillis()
            )
        )

        if (nutritionInterestOptIn) {
            syncNutritionInterestToCloud(uid, true, goal.key)
        }

        return syncPendingToCloud(uid).map {}
    }

    suspend fun updateCoachAndTrainingSettings(
        uid: String,
        environment: TrainingEnvironment,
        homeEquipment: Set<HomeEquipmentItem>,
        gymLatitude: Double?,
        gymLongitude: Double?,
        sessionDurationMinutes: Int,
        weeklyTargetDays: Int,
        coachPersonality: CoachPersonality,
        coachExigencyLevel: Int
    ): Result<Unit> {
        val current = userProfileDao.getProfileOnce(uid)
            ?: return Result.failure(IllegalStateException("Perfil no encontrado en almacenamiento local."))

        val updated = current.copy(
            environment = environment.key,
            homeEquipmentCsv = HomeEquipmentItem.toCsv(homeEquipment),
            gymLatitude = if (environment == TrainingEnvironment.GIMNASIO) gymLatitude else null,
            gymLongitude = if (environment == TrainingEnvironment.GIMNASIO) gymLongitude else null,
            gymRadiusMeters = 80,
            sessionDurationMinutes = if (sessionDurationMinutes in listOf(20, 30, 45, 60)) sessionDurationMinutes else 45,
            weeklyTargetDays = weeklyTargetDays.coerceIn(1, 7),
            coachPersonality = coachPersonality.key,
            coachExigencyLevel = coachExigencyLevel.coerceIn(1, 10),
            pendingSync = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        userProfileDao.upsert(updated)
        return syncPendingToCloud(uid).map {}
    }

    suspend fun quickSwitchEnvironment(uid: String, environment: TrainingEnvironment): Result<Unit> {
        val current = userProfileDao.getProfileOnce(uid) ?: return Result.success(Unit)
        userProfileDao.upsert(
            current.copy(
                environment = environment.key,
                pendingSync = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return syncPendingToCloud(uid).map {}
    }

    suspend fun getAllExercisesOnce(): List<ExerciseModel> =
        exerciseDao.getByEnvironmentOnce("HOME").map { it.toModel() } +
            exerciseDao.getByEnvironmentOnce("GYM").map { it.toModel() }

    suspend fun getExerciseProgressMap(uid: String): Map<String, ExerciseProgressState> {
        return exerciseProgressDao.getAllForUserOnce(uid)
            .associate { it.exerciseId to it.toDomain() }
    }

    suspend fun saveExerciseProgress(uid: String, state: ExerciseProgressState) {
        exerciseProgressDao.upsert(ExerciseProgressEntity.fromDomain(uid, state))
    }

    suspend fun ensureMonthlyShieldRefill(uid: String) {
        val currentYm = GamificationEngine.currentYearMonthKey()
        val current = streakStateDao.getStreakOnce(uid)
        if (current == null) {
            streakStateDao.upsert(
                StreakStateEntity(
                    userId = uid,
                    currentStreakDays = 0,
                    longestStreakDays = 0,
                    shieldsAvailable = GamificationEngine.MONTHLY_FREE_SHIELDS,
                    lastWorkoutEpochDay = 0L,
                    lastShieldGrantYearMonth = currentYm,
                    pendingSync = true
                )
            )
            return
        }
        val (refilledCount, didRefill) = GamificationEngine.computeRefilledShieldCount(
            currentShields = current.shieldsAvailable,
            lastGrantYearMonth = current.lastShieldGrantYearMonth
        )
        if (didRefill) {
            streakStateDao.upsert(
                current.copy(
                    shieldsAvailable = refilledCount,
                    lastShieldGrantYearMonth = currentYm,
                    pendingSync = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            if (connectivityObserver.isCurrentlyConnected()) {
                syncPendingToCloud(uid)
            }
        }
    }

    suspend fun logWorkoutSession(
        uid: String,
        routineTitle: String,
        durationMinutes: Int,
        totalVolumeKg: Double,
        completedSets: Int,
        averageHeartRateBpm: Int? = null,
        customVoltPoints: Long? = null,
        caloriesBurnedKcal: Double = 0.0,
        isRescueSession: Boolean = false,
        verificationMultiplier: Double = 1.0,
        verificationLabel: String = "Sesión EnWan"
    ): Result<WorkoutSessionEntity> {
        val cleanTitle = routineTitle.trim().ifBlank { "Sesión Alto Voltaje" }.take(100)
        val safeSets = completedSets.coerceIn(1, 200)
        val safeMinutes = durationMinutes.coerceIn(1, 600)
        val safeVolume = totalVolumeKg.coerceIn(0.0, 500000.0)
        val safeHr = averageHeartRateBpm?.coerceIn(30, 240)
        val safeKcal = caloriesBurnedKcal.coerceIn(0.0, 5000.0)

        val earnedVoltPoints = (customVoltPoints ?: (50L + (safeSets * 12L) + (safeVolume / 100.0).roundToLong()))
            .coerceIn(10L, 15000L)

        val now = System.currentTimeMillis()
        val session = WorkoutSessionEntity(
            sessionId = UUID.randomUUID().toString(),
            userId = uid,
            routineTitle = cleanTitle,
            durationMinutes = safeMinutes,
            totalVolumeKg = safeVolume,
            completedSets = safeSets,
            voltPointsEarned = earnedVoltPoints,
            averageHeartRateBpm = safeHr,
            caloriesBurnedKcal = safeKcal,
            isRescueSession = isRescueSession,
            verificationMultiplier = verificationMultiplier.coerceIn(1.0, 3.0),
            completedAtMillis = now,
            pendingSync = true
        )
        workoutSessionDao.upsert(session)

        val existingProfile = userProfileDao.getProfileOnce(uid)
        val newBalance = (existingProfile?.voltPoints ?: 0L) + earnedVoltPoints
        if (existingProfile != null) {
            userProfileDao.upsert(
                existingProfile.copy(
                    voltPoints = newBalance,
                    pendingSync = true,
                    updatedAtMillis = now
                )
            )
        }
        voltLedgerDao.insert(
            VoltLedgerEntity(
                entryId = session.sessionId,
                userId = uid,
                deltaPoints = earnedVoltPoints,
                balanceAfter = newBalance,
                reason = cleanTitle,
                verificationLabel = verificationLabel,
                createdAtMillis = now
            )
        )

        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(now)
        val currentStreak = streakStateDao.getStreakOnce(uid) ?: StreakStateEntity(
            userId = uid,
            currentStreakDays = 0,
            longestStreakDays = 0,
            shieldsAvailable = GamificationEngine.MONTHLY_FREE_SHIELDS,
            lastWorkoutEpochDay = 0L,
            lastShieldGrantYearMonth = GamificationEngine.currentYearMonthKey(now),
            pendingSync = true
        )
        val newStreakDays = when {
            currentStreak.lastWorkoutEpochDay == todayEpochDay -> currentStreak.currentStreakDays.coerceAtLeast(1)
            currentStreak.lastWorkoutEpochDay == todayEpochDay - 1L -> currentStreak.currentStreakDays + 1
            else -> 1
        }
        val earnedBonusShield = if (newStreakDays > 0 && newStreakDays % 7 == 0 &&
            currentStreak.lastWorkoutEpochDay != todayEpochDay
        ) 1 else 0

        streakStateDao.upsert(
            currentStreak.copy(
                currentStreakDays = newStreakDays,
                longestStreakDays = maxOf(currentStreak.longestStreakDays, newStreakDays),
                shieldsAvailable = (currentStreak.shieldsAvailable + earnedBonusShield).coerceAtMost(30),
                lastWorkoutEpochDay = todayEpochDay,
                pendingSync = true,
                updatedAtMillis = now
            )
        )

        if (connectivityObserver.isCurrentlyConnected()) {
            syncPendingToCloud(uid)
        } else {
            enqueueBackgroundSync(uid)
        }

        return Result.success(session)
    }

    suspend fun activatePercanceShield(
        uid: String,
        reason: PercanceReason = PercanceReason.IMPREVISTO
    ): Result<Int> {
        val now = System.currentTimeMillis()
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(now)
        val current = streakStateDao.getStreakOnce(uid)
            ?: return Result.failure(IllegalStateException("Aún no tienes una racha activa."))
        if (current.shieldsAvailable <= 0) {
            return Result.failure(IllegalStateException("No te quedan Escudos de Percance disponibles este mes."))
        }
        val updated = current.copy(
            shieldsAvailable = current.shieldsAvailable - 1,
            lastWorkoutEpochDay = todayEpochDay,
            pendingSync = true,
            updatedAtMillis = now
        )
        streakStateDao.upsert(updated)
        shieldUsageDao.upsert(
            ShieldUsageEntity(
                usageId = "${uid}_$todayEpochDay",
                userId = uid,
                epochDay = todayEpochDay,
                reasonKey = reason.key,
                createdAtMillis = now
            )
        )
        if (connectivityObserver.isCurrentlyConnected()) {
            syncPendingToCloud(uid)
        } else {
            enqueueBackgroundSync(uid)
        }
        return Result.success(updated.shieldsAvailable)
    }

    suspend fun logWeight(uid: String, weightKg: Double, note: String?): Result<Unit> {
        val safeWeight = weightKg.coerceIn(25.0, 350.0)
        val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
        val now = System.currentTimeMillis()
        val entry = WeightLogEntity(
            logId = UUID.randomUUID().toString(),
            userId = uid,
            weightKg = safeWeight,
            note = cleanNote,
            recordedAtMillis = now,
            pendingSync = true
        )
        weightLogDao.upsert(entry)

        userProfileDao.getProfileOnce(uid)?.let { profile ->
            val newBmi = SportsScienceCalculator.calculateBmi(safeWeight, profile.heightCm)?.bmi
                ?: profile.bmiValue
            userProfileDao.upsert(
                profile.copy(
                    currentWeightKg = safeWeight,
                    bmiValue = newBmi,
                    pendingSync = true,
                    updatedAtMillis = now
                )
            )
        }

        return if (connectivityObserver.isCurrentlyConnected()) {
            syncPendingToCloud(uid).map {}
        } else {
            enqueueBackgroundSync(uid)
            Result.success(Unit)
        }
    }

    suspend fun setNutritionInterest(uid: String, interested: Boolean, focusArea: String): Result<Unit> {
        userProfileDao.getProfileOnce(uid)?.let { profile ->
            userProfileDao.upsert(
                profile.copy(
                    nutritionInterestOptIn = interested,
                    nutritionWaitlist = interested || profile.nutritionWaitlist,
                    pendingSync = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        val nutritionResult = syncNutritionInterestToCloud(uid, interested, focusArea)
        val profileResult = syncPendingToCloud(uid).map {}
        return if (nutritionResult.isFailure) nutritionResult else profileResult
    }

    suspend fun requestNutritionWaitlistAccess(uid: String, focusArea: String): Result<Unit> {
        userProfileDao.getProfileOnce(uid)?.let { profile ->
            userProfileDao.upsert(
                profile.copy(
                    nutritionInterestOptIn = true,
                    nutritionWaitlist = true,
                    pendingSync = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        val nutritionResult = syncNutritionInterestToCloud(uid, true, focusArea)
        val profileResult = syncPendingToCloud(uid).map {}
        return if (nutritionResult.isFailure) nutritionResult else profileResult
    }

    suspend fun saveCustomAlarm(alarm: CustomAlarmEntity): CustomAlarmEntity {
        customAlarmDao.upsert(alarm)
        return alarm
    }

    suspend fun getAlarmOnce(alarmId: String): CustomAlarmEntity? =
        customAlarmDao.getAlarmOnce(alarmId)

    suspend fun getEnabledAlarmsOnce(): List<CustomAlarmEntity> =
        customAlarmDao.getEnabledAlarmsOnce()

    suspend fun addLocalAlarm(
        uid: String,
        label: String,
        hour: Int,
        minute: Int,
        sergeantMode: Boolean
    ): CustomAlarmEntity {
        val alarm = CustomAlarmEntity(
            alarmId = UUID.randomUUID().toString(),
            userId = uid,
            label = label.trim().ifBlank { "Entrenamiento EnWan" },
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            daysOfWeekMask = 0b0111110,
            enabled = true,
            sergeantModeEnabled = sergeantMode
        )
        customAlarmDao.upsert(alarm)
        return alarm
    }

    suspend fun toggleAlarm(alarmId: String, enabled: Boolean) {
        customAlarmDao.setEnabled(alarmId, enabled)
    }

    suspend fun deleteAlarm(alarmId: String) {
        customAlarmDao.deleteById(alarmId)
    }

    suspend fun syncPendingToCloud(uid: String): Result<Int> {
        if (!connectivityObserver.isCurrentlyConnected()) {
            enqueueBackgroundSync(uid)
            return Result.success(0)
        }
        var syncedCount = 0
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Usuario autenticado cambió durante la sincronización." }

            val pendingProfiles = userProfileDao.getPendingSync(uid)
            for (profile in pendingProfiles) {
                syncProfileDoc(profile).getOrThrow()
                userProfileDao.markSynced(uid)
                syncedCount++
            }

            streakStateDao.getPendingSync(uid)?.let { streak ->
                syncStreakDoc(streak).getOrThrow()
                streakStateDao.markSynced(uid)
                syncedCount++
            }

            val pendingWorkouts = workoutSessionDao.getPendingSync(uid)
            for (workout in pendingWorkouts) {
                syncWorkoutDoc(workout).getOrThrow()
                workoutSessionDao.markSynced(workout.sessionId)
                syncedCount++
            }

            val pendingWeights = weightLogDao.getPendingSync(uid)
            for (weight in pendingWeights) {
                syncWeightDoc(weight).getOrThrow()
                weightLogDao.markSynced(weight.logId)
                syncedCount++
            }

            preferences.markCloudSynced()
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            enqueueBackgroundSync(uid)
            Result.failure(e)
        }
    }

    private suspend fun syncProfileDoc(profile: UserProfileEntity): Result<Unit> {
        val docRef = db.collection("users").document(profile.uid)
        val docPath = docRef.path
        val equipmentList = HomeEquipmentItem.toKeyList(HomeEquipmentItem.parseCsv(profile.homeEquipmentCsv))
        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to profile.displayName,
                    "email" to profile.email,
                    "biologicalSex" to profile.biologicalSex,
                    "ageYears" to profile.ageYears.toLong(),
                    "heightCm" to profile.heightCm.toLong(),
                    "currentWeightKg" to profile.currentWeightKg,
                    "bmiValue" to profile.bmiValue,
                    "goal" to profile.goal,
                    "experienceLevel" to profile.experienceLevel,
                    "environment" to profile.environment,
                    "homeEquipment" to equipmentList,
                    "gymRadiusMeters" to profile.gymRadiusMeters.toLong(),
                    "sessionDurationMinutes" to profile.sessionDurationMinutes.toLong(),
                    "weeklyTargetDays" to profile.weeklyTargetDays.toLong(),
                    "coachPersonality" to profile.coachPersonality,
                    "coachExigencyLevel" to profile.coachExigencyLevel.toLong(),
                    "healthDisclaimerAccepted" to profile.healthDisclaimerAccepted,
                    "healthDisclaimerAcceptedAtMillis" to profile.healthDisclaimerAcceptedAtMillis,
                    "voltPoints" to profile.voltPoints,
                    "nutritionInterestOptIn" to profile.nutritionInterestOptIn,
                    "nutritionWaitlist" to profile.nutritionWaitlist,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (profile.gymLatitude != null && profile.gymLongitude != null) {
                    updateMap["gymLatitude"] = profile.gymLatitude
                    updateMap["gymLongitude"] = profile.gymLongitude
                } else {
                    updateMap["gymLatitude"] = FieldValue.delete()
                    updateMap["gymLongitude"] = FieldValue.delete()
                }
                docRef.update(updateMap).await()
            } else {
                @Suppress("UNCHECKED_CAST")
                val createMap = mapOf(
                    "userId" to profile.uid,
                    "displayName" to profile.displayName,
                    "email" to profile.email,
                    "biologicalSex" to profile.biologicalSex,
                    "ageYears" to profile.ageYears.toLong(),
                    "heightCm" to profile.heightCm.toLong(),
                    "currentWeightKg" to profile.currentWeightKg,
                    "bmiValue" to profile.bmiValue,
                    "goal" to profile.goal,
                    "experienceLevel" to profile.experienceLevel,
                    "environment" to profile.environment,
                    "homeEquipment" to equipmentList,
                    "gymLatitude" to profile.gymLatitude,
                    "gymLongitude" to profile.gymLongitude,
                    "gymRadiusMeters" to profile.gymRadiusMeters.toLong(),
                    "sessionDurationMinutes" to profile.sessionDurationMinutes.toLong(),
                    "weeklyTargetDays" to profile.weeklyTargetDays.toLong(),
                    "coachPersonality" to profile.coachPersonality,
                    "coachExigencyLevel" to profile.coachExigencyLevel.toLong(),
                    "healthDisclaimerAccepted" to profile.healthDisclaimerAccepted,
                    "healthDisclaimerAcceptedAtMillis" to profile.healthDisclaimerAcceptedAtMillis,
                    "voltPoints" to profile.voltPoints,
                    "nutritionInterestOptIn" to profile.nutritionInterestOptIn,
                    "nutritionWaitlist" to profile.nutritionWaitlist,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncStreakDoc(streak: StreakStateEntity): Result<Unit> {
        val docRef = db.collection("users").document(streak.userId)
            .collection("streak_state").document("current")
        val docPath = docRef.path
        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "currentStreakDays" to streak.currentStreakDays.toLong(),
                        "longestStreakDays" to streak.longestStreakDays.toLong(),
                        "shieldsAvailable" to streak.shieldsAvailable.toLong(),
                        "lastWorkoutEpochDay" to streak.lastWorkoutEpochDay,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to streak.userId,
                        "currentStreakDays" to streak.currentStreakDays.toLong(),
                        "longestStreakDays" to streak.longestStreakDays.toLong(),
                        "shieldsAvailable" to streak.shieldsAvailable.toLong(),
                        "lastWorkoutEpochDay" to streak.lastWorkoutEpochDay,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncWorkoutDoc(workout: WorkoutSessionEntity): Result<Unit> {
        val docRef = db.collection("users").document(workout.userId)
            .collection("workout_summaries").document(workout.sessionId)
        val docPath = docRef.path
        return try {
            val exists = docRef.get().await().exists()
            if (!exists) {
                @Suppress("UNCHECKED_CAST")
                val payload = mapOf(
                    "userId" to workout.userId,
                    "routineTitle" to workout.routineTitle,
                    "durationMinutes" to workout.durationMinutes.toLong(),
                    "totalVolumeKg" to workout.totalVolumeKg,
                    "completedSets" to workout.completedSets.toLong(),
                    "voltPointsEarned" to workout.voltPointsEarned,
                    "averageHeartRateBpm" to workout.averageHeartRateBpm?.toLong(),
                    "caloriesBurnedKcal" to workout.caloriesBurnedKcal,
                    "isRescueSession" to workout.isRescueSession,
                    "completedAtMillis" to workout.completedAtMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncWeightDoc(weight: WeightLogEntity): Result<Unit> {
        val docRef = db.collection("users").document(weight.userId)
            .collection("weight_logs").document(weight.logId)
        val docPath = docRef.path
        return try {
            val exists = docRef.get().await().exists()
            if (!exists) {
                @Suppress("UNCHECKED_CAST")
                val payload = mapOf(
                    "userId" to weight.userId,
                    "weightKg" to weight.weightKg,
                    "bodyFatPercent" to weight.bodyFatPercent,
                    "note" to weight.note,
                    "recordedAtMillis" to weight.recordedAtMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncNutritionInterestToCloud(
        uid: String,
        interested: Boolean,
        focusArea: String
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
            .collection("nutrition_interest").document("status")
        val docPath = docRef.path
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeArea = focusArea.trim().ifBlank { "MANTENER_SALUD" }.take(40)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "interested" to interested,
                        "focusArea" to safeArea,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "interested" to interested,
                        "focusArea" to safeArea,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun enqueueBackgroundSync(uid: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setInputData(workDataOf(SyncWorker.KEY_UID to uid))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "enwan_sync_$uid",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
