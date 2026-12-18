package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.CustomAlarmEntity
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.ExerciseProgressEntity
import com.example.data.local.entity.ShieldUsageEntity
import com.example.data.local.entity.StreakStateEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.VoltLedgerEntity
import com.example.data.local.entity.WeightLogEntity
import com.example.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    suspend fun getProfileOnce(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profiles WHERE uid = :uid AND pendingSync = 1")
    suspend fun getPendingSync(uid: String): List<UserProfileEntity>

    @Query("UPDATE user_profiles SET pendingSync = 0 WHERE uid = :uid")
    suspend fun markSynced(uid: String)
}

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions WHERE userId = :uid ORDER BY completedAtMillis DESC")
    fun observeSessions(uid: String): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE userId = :uid AND pendingSync = 1")
    fun observePendingCount(uid: String): Flow<Int>

    @Query("SELECT * FROM workout_sessions WHERE userId = :uid AND pendingSync = 1")
    suspend fun getPendingSync(uid: String): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: WorkoutSessionEntity)

    @Query("UPDATE workout_sessions SET pendingSync = 0 WHERE sessionId = :sessionId")
    suspend fun markSynced(sessionId: String)
}

@Dao
interface WeightLogDao {
    @Query("SELECT * FROM weight_logs WHERE userId = :uid ORDER BY recordedAtMillis DESC")
    fun observeLogs(uid: String): Flow<List<WeightLogEntity>>

    @Query("SELECT COUNT(*) FROM weight_logs WHERE userId = :uid AND pendingSync = 1")
    fun observePendingCount(uid: String): Flow<Int>

    @Query("SELECT * FROM weight_logs WHERE userId = :uid AND pendingSync = 1")
    suspend fun getPendingSync(uid: String): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: WeightLogEntity)

    @Query("UPDATE weight_logs SET pendingSync = 0 WHERE logId = :logId")
    suspend fun markSynced(logId: String)
}

@Dao
interface StreakStateDao {
    @Query("SELECT * FROM streak_states WHERE userId = :uid LIMIT 1")
    fun observeStreak(uid: String): Flow<StreakStateEntity?>

    @Query("SELECT * FROM streak_states WHERE userId = :uid LIMIT 1")
    suspend fun getStreakOnce(uid: String): StreakStateEntity?

    @Query("SELECT * FROM streak_states WHERE userId = :uid AND pendingSync = 1 LIMIT 1")
    suspend fun getPendingSync(uid: String): StreakStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(streak: StreakStateEntity)

    @Query("UPDATE streak_states SET pendingSync = 0 WHERE userId = :uid")
    suspend fun markSynced(uid: String)
}

@Dao
interface CustomAlarmDao {
    @Query("SELECT * FROM custom_alarms WHERE userId = :uid ORDER BY hour ASC, minute ASC")
    fun observeAlarms(uid: String): Flow<List<CustomAlarmEntity>>

    @Query("SELECT * FROM custom_alarms WHERE alarmId = :alarmId LIMIT 1")
    suspend fun getAlarmOnce(alarmId: String): CustomAlarmEntity?

    @Query("SELECT * FROM custom_alarms WHERE enabled = 1")
    suspend fun getEnabledAlarmsOnce(): List<CustomAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: CustomAlarmEntity)

    @Query("UPDATE custom_alarms SET enabled = :enabled WHERE alarmId = :alarmId")
    suspend fun setEnabled(alarmId: String, enabled: Boolean)

    @Query("DELETE FROM custom_alarms WHERE alarmId = :alarmId")
    suspend fun deleteById(alarmId: String)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY id ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE environment = :environment ORDER BY id ASC")
    fun observeByEnvironment(environment: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE environment = :environment ORDER BY id ASC")
    suspend fun getByEnvironmentOnce(environment: String): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(exercises: List<ExerciseEntity>)
}

@Dao
interface ExerciseProgressDao {
    @Query("SELECT * FROM exercise_progress WHERE userId = :uid")
    fun observeAllForUser(uid: String): Flow<List<ExerciseProgressEntity>>

    @Query("SELECT * FROM exercise_progress WHERE userId = :uid")
    suspend fun getAllForUserOnce(uid: String): List<ExerciseProgressEntity>

    @Query("SELECT * FROM exercise_progress WHERE progressKey = :progressKey LIMIT 1")
    suspend fun getByKey(progressKey: String): ExerciseProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: ExerciseProgressEntity)
}

@Dao
interface VoltLedgerDao {
    @Query("SELECT * FROM volt_ledger WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeLedger(uid: String): Flow<List<VoltLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: VoltLedgerEntity)
}

@Dao
interface ShieldUsageDao {
    @Query("SELECT * FROM shield_usages WHERE userId = :uid ORDER BY epochDay DESC")
    fun observeUsages(uid: String): Flow<List<ShieldUsageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(usage: ShieldUsageEntity)
}
