package com.example.data.local

import android.content.Context
import com.example.data.local.dao.ExerciseDao
import com.example.data.local.entity.ExerciseEntity
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.HomeEquipmentItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseCatalogLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val exerciseDao: ExerciseDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    private val seedMutex = Mutex()

    @Volatile
    private var cachedHomeCatalog: List<ExerciseModel>? = null

    @Volatile
    private var cachedGymCatalog: List<ExerciseModel>? = null

    fun loadHomeCatalog(): List<ExerciseModel> {
        cachedHomeCatalog?.let { return it }
        return parseCatalogAsset(HOME_CATALOG_ASSET).also { cachedHomeCatalog = it }
    }

    fun loadGymCatalog(): List<ExerciseModel> {
        cachedGymCatalog?.let { return it }
        return parseCatalogAsset(GYM_CATALOG_ASSET).also { cachedGymCatalog = it }
    }

    fun loadAllCatalogs(): List<ExerciseModel> = loadHomeCatalog() + loadGymCatalog()

    fun getCatalog(environment: ExerciseEnvironment): List<ExerciseModel> {
        return when (environment) {
            ExerciseEnvironment.HOME -> loadHomeCatalog()
            ExerciseEnvironment.GYM -> loadGymCatalog()
        }
    }

    suspend fun seedDatabaseIfNeeded(): Int = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            val currentCount = exerciseDao.getCount()
            val homeExisting = exerciseDao.getByEnvironmentOnce(ExerciseEnvironment.HOME.name).size
            val gymExisting = exerciseDao.getByEnvironmentOnce(ExerciseEnvironment.GYM.name).size

            if (currentCount >= TOTAL_EXPECTED_EXERCISES &&
                homeExisting >= EXPECTED_PER_ENVIRONMENT &&
                gymExisting >= EXPECTED_PER_ENVIRONMENT
            ) {
                return@withLock currentCount
            }

            val allEntities = loadAllCatalogs().map(ExerciseEntity::fromModel)
            exerciseDao.upsertAll(allEntities)
            allEntities.size
        }
    }

    fun observeExercisesByEnvironment(environment: ExerciseEnvironment): Flow<List<ExerciseModel>> {
        return exerciseDao.observeByEnvironment(environment.name)
            .map { entities -> entities.map(ExerciseEntity::toModel) }
    }

    suspend fun getExercisesByEnvironmentOnce(environment: ExerciseEnvironment): List<ExerciseModel> {
        seedDatabaseIfNeeded()
        return withContext(Dispatchers.IO) {
            exerciseDao.getByEnvironmentOnce(environment.name).map(ExerciseEntity::toModel)
        }
    }

    fun filterAvailableHomeExercises(availableEquipment: Set<HomeEquipmentItem>): List<ExerciseModel> {
        return loadHomeCatalog().filter { it.canPerformAtHome(availableEquipment) }
    }

    private fun parseCatalogAsset(assetFileName: String): List<ExerciseModel> {
        val raw = context.assets.open(assetFileName)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        return json.decodeFromString<List<ExerciseModel>>(raw)
    }

    companion object {
        const val HOME_CATALOG_ASSET = "exercises_home.json"
        const val GYM_CATALOG_ASSET = "exercises_gym.json"
        const val EXPECTED_PER_ENVIRONMENT = 60
        const val TOTAL_EXPECTED_EXERCISES = 120
    }
}
