package com.example.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.R
import com.example.core.network.ConnectivityObserver
import com.example.core.network.NetworkConnectivityObserver
import com.example.data.local.EnWanDatabase
import com.example.data.local.dao.CustomAlarmDao
import com.example.data.local.dao.ExerciseDao
import com.example.data.local.dao.ExerciseProgressDao
import com.example.data.local.dao.ShieldUsageDao
import com.example.data.local.dao.StreakStateDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.dao.VoltLedgerDao
import com.example.data.local.dao.WeightLogDao
import com.example.data.local.dao.WorkoutSessionDao
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.enWanDataStore: DataStore<Preferences> by preferencesDataStore(name = "enwan_prefs")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideEnWanDatabase(@ApplicationContext context: Context): EnWanDatabase {
        return Room.databaseBuilder(
            context,
            EnWanDatabase::class.java,
            "enwan_local.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }

    @Provides
    fun provideUserProfileDao(db: EnWanDatabase): UserProfileDao = db.userProfileDao()

    @Provides
    fun provideWorkoutSessionDao(db: EnWanDatabase): WorkoutSessionDao = db.workoutSessionDao()

    @Provides
    fun provideWeightLogDao(db: EnWanDatabase): WeightLogDao = db.weightLogDao()

    @Provides
    fun provideStreakStateDao(db: EnWanDatabase): StreakStateDao = db.streakStateDao()

    @Provides
    fun provideCustomAlarmDao(db: EnWanDatabase): CustomAlarmDao = db.customAlarmDao()

    @Provides
    fun provideExerciseDao(db: EnWanDatabase): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideExerciseProgressDao(db: EnWanDatabase): ExerciseProgressDao = db.exerciseProgressDao()

    @Provides
    fun provideVoltLedgerDao(db: EnWanDatabase): VoltLedgerDao = db.voltLedgerDao()

    @Provides
    fun provideShieldUsageDao(db: EnWanDatabase): ShieldUsageDao = db.shieldUsageDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.enWanDataStore

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = Firebase.auth

    @Provides
    @Singleton
    fun provideFirebaseFirestore(@ApplicationContext context: Context): FirebaseFirestore {
        val databaseId = context.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(databaseId)
    }

    @Provides
    @Singleton
    fun provideConnectivityObserver(
        impl: NetworkConnectivityObserver
    ): ConnectivityObserver = impl
}
