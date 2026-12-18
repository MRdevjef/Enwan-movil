package com.example.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.network.ConnectivityObserver
import com.example.data.auth.AuthRepository
import com.example.data.local.EnWanPreferences
import com.example.data.local.entity.CustomAlarmEntity
import com.example.data.local.entity.StreakStateEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.WeightLogEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.repository.SyncRepository
import com.example.domain.engine.WorkoutDayPlan
import com.example.domain.engine.WorkoutPlanGenerator
import com.example.domain.engine.toEngineProfile
import com.example.domain.gamification.PercanceReason
import com.example.domain.math.MetExerciseSegment
import com.example.domain.math.WeightProjectionCalculator
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NutritionTipItem(
    val title: String,
    val detail: String
)

data class HomeUiState(
    val uid: String = "",
    val profile: UserProfileEntity? = null,
    val streak: StreakStateEntity? = null,
    val todayPlan: WorkoutDayPlan? = null,
    val todayEstimatedKcal: Int = 0,
    val nutritionTips: List<NutritionTipItem> = emptyList(),
    val recentWorkouts: List<WorkoutSessionEntity> = emptyList(),
    val weightLogs: List<WeightLogEntity> = emptyList(),
    val alarms: List<CustomAlarmEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val isOnline: Boolean = true,
    val midSetProtectionActive: Boolean = false,
    val isJoiningWaitlist: Boolean = false,
    val statusBanner: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val preferences: EnWanPreferences,
    private val workoutPlanGenerator: WorkoutPlanGenerator
) : ViewModel() {

    private val activeUid = MutableStateFlow(authRepository.currentUser?.uid.orEmpty())
    private val statusBanner = MutableStateFlow<String?>(null)
    private val isJoiningWaitlist = MutableStateFlow(false)

    private val exerciseCatalogFlow = flow {
        emit(syncRepository.getAllExercisesOnce())
    }

    fun bindUser(uid: String) {
        if (uid.isNotBlank() && activeUid.value != uid) {
            activeUid.value = uid
        }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                syncRepository.ensureMonthlyShieldRefill(uid)
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = activeUid.flatMapLatest { uid ->
        if (uid.isBlank()) {
            flowOf(HomeUiState())
        } else {
            val baseStreams = combine(
                syncRepository.observeProfile(uid),
                syncRepository.observeStreak(uid),
                syncRepository.observeWorkouts(uid),
                syncRepository.observeWeightLogs(uid),
                syncRepository.observeAlarms(uid)
            ) { profile, streak, workouts, weights, alarms ->
                HomeDataTuple(profile, streak, workouts, weights, alarms)
            }

            val metaStreams = combine(
                syncRepository.observePendingSyncCount(uid),
                connectivityObserver.isConnected,
                preferences.preferences,
                exerciseCatalogFlow,
                isJoiningWaitlist
            ) { pendingCount, isOnline, prefs, catalog, joiningWaitlist ->
                HomeMetaTuple(pendingCount, isOnline, prefs.midSetProtectionActive, catalog, joiningWaitlist)
            }

            combine(baseStreams, metaStreams, statusBanner) { tuple, meta, banner ->
                val profile = tuple.profile
                val catalog = meta.catalog
                val todayPlan = if (profile != null && catalog.isNotEmpty()) {
                    val weekly = workoutPlanGenerator.generateWeeklyPlan(
                        profile = profile.toEngineProfile(),
                        catalog = catalog
                    )
                    if (weekly.trainingDays.isEmpty()) {
                        null
                    } else {
                        val idx = tuple.workouts.size % weekly.trainingDays.size
                        weekly.trainingDays[idx]
                    }
                } else {
                    null
                }

                val estimatedKcal = if (profile != null && todayPlan != null) {
                    val segments = (todayPlan.warmup + todayPlan.mainBlock + todayPlan.metabolicBlock + todayPlan.cooldown)
                        .map { set ->
                            MetExerciseSegment(
                                metValue = set.exercise.metValue,
                                durationSeconds = (set.sets * set.workSeconds).coerceAtLeast(30)
                            )
                        }
                    WeightProjectionCalculator.calculateSessionKcal(segments, profile.currentWeightKg).toInt()
                } else {
                    0
                }

                val goal = TrainingGoal.fromKey(profile?.goal)
                val weightKg = profile?.currentWeightKg ?: 72.0

                HomeUiState(
                    uid = uid,
                    profile = profile,
                    streak = tuple.streak,
                    todayPlan = todayPlan,
                    todayEstimatedKcal = estimatedKcal,
                    nutritionTips = buildFixedNutritionTips(goal, weightKg),
                    recentWorkouts = tuple.workouts.take(3),
                    weightLogs = tuple.weights.take(5),
                    alarms = tuple.alarms,
                    pendingSyncCount = meta.pendingCount,
                    isOnline = meta.isOnline,
                    midSetProtectionActive = meta.midSetProtectionActive,
                    isJoiningWaitlist = meta.joiningWaitlist,
                    statusBanner = banner
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeUiState()
    )

    fun quickSwitchEnvironment(environment: TrainingEnvironment) {
        val uid = activeUid.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            syncRepository.quickSwitchEnvironment(uid, environment).onSuccess {
                statusBanner.value = if (environment == TrainingEnvironment.CASA) {
                    "Modo Casa activado. Rutina ajustada a tu equipo doméstico."
                } else {
                    "Modo Gimnasio activado. Cargas listas para máquinas y barras."
                }
            }
        }
    }

    fun activatePercanceShield(reason: PercanceReason) {
        val uid = activeUid.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            syncRepository.activatePercanceShield(uid, reason).fold(
                onSuccess = { remaining ->
                    statusBanner.value = "${reason.supportiveMessageEs} Te quedan $remaining escudo(s)."
                },
                onFailure = { err ->
                    statusBanner.value = err.message ?: "No fue posible activar el Escudo."
                }
            )
        }
    }

    fun joinNutritionWaitlist() {
        val uid = activeUid.value
        if (uid.isBlank() || isJoiningWaitlist.value) return
        val goalKey = uiState.value.profile?.goal ?: TrainingGoal.MANTENER_SALUD.key
        viewModelScope.launch {
            isJoiningWaitlist.value = true
            syncRepository.requestNutritionWaitlistAccess(uid, goalKey).fold(
                onSuccess = {
                    statusBanner.value = "¡Listo! Quedaste anotado para acceso anticipado a Nutrición EnWan."
                },
                onFailure = {
                    statusBanner.value = "Guardado localmente; se sincronizará con Firestore al volver la red."
                }
            )
            isJoiningWaitlist.value = false
        }
    }

    fun forceCloudSync() {
        val uid = activeUid.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            syncRepository.syncPendingToCloud(uid).fold(
                onSuccess = { synced ->
                    statusBanner.value = if (synced > 0) {
                        "Sincronizados $synced registro(s) con Firestore."
                    } else {
                        "Todo tu progreso está al día en la nube."
                    }
                },
                onFailure = {
                    statusBanner.value = "Pendiente de sincronizar: WorkManager reintentará automáticamente."
                }
            )
        }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            preferences.setMidSetProtection(false)
            authRepository.signOut(context)
        }
    }

    private fun buildFixedNutritionTips(goal: TrainingGoal, weightKg: Double): List<NutritionTipItem> {
        val safeWeight = weightKg.coerceIn(35.0, 220.0)
        val litersWater = ((safeWeight * 0.035) * 10).toInt() / 10.0

        return when (goal) {
            TrainingGoal.GANAR_MASA -> {
                val minProt = (safeWeight * 1.6).toInt()
                val maxProt = (safeWeight * 2.0).toInt()
                listOf(
                    NutritionTipItem(
                        title = "Hidratación activa (~${litersWater} L/día)",
                        detail = "El músculo hidratado rinde más y recupera mejor entre series pesadas."
                    ),
                    NutritionTipItem(
                        title = "Proteína orientativa: ${minProt}–${maxProt} g diarios",
                        detail = "Reparte 3 a 4 tomas sólidas (huevo, pollo, pescado, legumbres o yogur griego)."
                    ),
                    NutritionTipItem(
                        title = "Constancia sin atracones",
                        detail = "Un superávit ligero y constante construye músculo limpio sin fatiga digestiva."
                    )
                )
            }

            TrainingGoal.PERDER_PESO -> {
                val minProt = (safeWeight * 1.4).toInt()
                val maxProt = (safeWeight * 1.8).toInt()
                listOf(
                    NutritionTipItem(
                        title = "Hidratación antes de cada comida (~${litersWater} L/día)",
                        detail = "Ayuda a controlar el apetito real y sostiene tu energía durante el déficit."
                    ),
                    NutritionTipItem(
                        title = "Proteína protectora: ${minProt}–${maxProt} g diarios",
                        detail = "Mantiene tu masa muscular firme y aumenta la saciedad en cada plato."
                    ),
                    NutritionTipItem(
                        title = "Regla del 80/20 sostenible",
                        detail = "Prioriza alimentos reales y fibra el 80% del tiempo; la constancia vence a las dietas extremas."
                    )
                )
            }

            TrainingGoal.MANTENER_SALUD -> {
                val minProt = (safeWeight * 1.2).toInt()
                val maxProt = (safeWeight * 1.5).toInt()
                listOf(
                    NutritionTipItem(
                        title = "Hidratación constante (~${litersWater} L/día)",
                        detail = "Un vaso al despertar y otro tras entrenar mantienen foco, articulaciones y energía."
                    ),
                    NutritionTipItem(
                        title = "Proteína base: ${minProt}–${maxProt} g diarios",
                        detail = "Incluye una fuente de proteína y color vegetal en tu desayuno, comida y cena."
                    ),
                    NutritionTipItem(
                        title = "Horarios predecibles",
                        detail = "Comer a horas regulares estabiliza tu descanso nocturno y tu rendimiento físico."
                    )
                )
            }
        }
    }
}

private data class HomeDataTuple(
    val profile: UserProfileEntity?,
    val streak: StreakStateEntity?,
    val workouts: List<WorkoutSessionEntity>,
    val weights: List<WeightLogEntity>,
    val alarms: List<CustomAlarmEntity>
)

private data class HomeMetaTuple(
    val pendingCount: Int,
    val isOnline: Boolean,
    val midSetProtectionActive: Boolean,
    val catalog: List<com.example.domain.model.ExerciseModel>,
    val joiningWaitlist: Boolean
)
