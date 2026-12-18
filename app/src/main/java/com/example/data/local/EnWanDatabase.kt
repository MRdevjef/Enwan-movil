package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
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
import com.example.data.local.entity.ExerciseEntity
import com.example.data.local.entity.ExerciseProgressEntity
import com.example.data.local.entity.ShieldUsageEntity
import com.example.data.local.entity.StreakStateEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.VoltLedgerEntity
import com.example.data.local.entity.WeightLogEntity
import com.example.data.local.entity.WorkoutSessionEntity

@Database(
    entities = [
        UserProfileEntity::class,
        WorkoutSessionEntity::class,
        WeightLogEntity::class,
        StreakStateEntity::class,
        CustomAlarmEntity::class,
        ExerciseEntity::class,
        ExerciseProgressEntity::class,
        VoltLedgerEntity::class,
        ShieldUsageEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class EnWanDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun weightLogDao(): WeightLogDao
    abstract fun streakStateDao(): StreakStateDao
    abstract fun customAlarmDao(): CustomAlarmDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun exerciseProgressDao(): ExerciseProgressDao
    abstract fun voltLedgerDao(): VoltLedgerDao
    abstract fun shieldUsageDao(): ShieldUsageDao
}
