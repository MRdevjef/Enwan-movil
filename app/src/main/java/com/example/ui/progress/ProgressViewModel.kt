package com.example.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthRepository
import com.example.data.local.EnWanPreferences
import com.example.data.local.entity.ShieldUsageEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.local.entity.VoltLedgerEntity
import com.example.data.local.entity.WeightLogEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.data.repository.SyncRepository
import com.example.domain.gamification.PercanceReason
import com.example.domain.math.WeightProjectionCalculator
import com.example.domain.math.WeightProjectionResult
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.TrainingGoal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

enum class HeatmapDayStatus(val labelEs: String) {
    REST("Día de descanso"),
    SHIELD("Escudo de Percance activo"),
    RESCUE_10M("Rescate Exprés 10 min"),
    FULL_WORKOUT("Entrenamiento completo")
}

data class HeatmapDayCell(
    val epochDay: Long,
    val formattedDate: String,
    val status: HeatmapDayStatus,
    val detailLabel: String
)

object HeatmapCalendarBuilder {

    fun buildLastDays(
        totalDays: Int = 84,
        sessions: List<WorkoutSessionEntity>,
        shieldUsages: List<ShieldUsageEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<HeatmapDayCell> {
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(nowMillis)
        val startEpochDay = todayEpochDay - (totalDays - 1).coerceAtLeast(0)

        val sessionsByDay = sessions.groupBy { TimeUnit.MILLISECONDS.toDays(it.completedAtMillis) }
        val shieldsByDay = shieldUsages.associateBy { it.epochDay }
        val dateFormat = SimpleDateFormat("dd MMM", Locale("es", "ES"))

        return (startEpochDay..todayEpochDay).map { day ->
            val daySessions = sessionsByDay[day].orEmpty()
            val shield = shieldsByDay[day]
            val millisForDay = TimeUnit.DAYS.toMillis(day) + TimeUnit.HOURS.toMillis(12)
            val dateStr = dateFormat.format(Date(millisForDay))

            val hasFull = daySessions.any { !it.isRescueSession }
            val hasRescue = daySessions.any { it.isRescueSession }

            when {
                hasFull -> {
                    val kcal = daySessions.sumOf { it.caloriesBurnedKcal }.toInt()
                    val pts = daySessions.sumOf { it.voltPointsEarned }
                    HeatmapDayCell(
                        epochDay = day,
                        formattedDate = dateStr,
                        status = HeatmapDayStatus.FULL_WORKOUT,
                        detailLabel = "${daySessions.size} sesión · $kcal kcal · +$pts ⚡"
                    )
                }

                hasRescue -> {
                    val pts = daySessions.sumOf { it.voltPointsEarned }
                    HeatmapDayCell(
                        epochDay = day,
                        formattedDate = dateStr,
                        status = HeatmapDayStatus.RESCUE_10M,
                        detailLabel = "Rescate 10 min · +$pts ⚡ (racha protegida)"
                    )
                }

                shield != null -> {
                    val reasonLabel = PercanceReason.fromKey(shield.reasonKey).labelEs
                    HeatmapDayCell(
                        epochDay = day,
                        formattedDate = dateStr,
                        status = HeatmapDayStatus.SHIELD,
                        detailLabel = "Escudo: $reasonLabel"
                    )
                }

                else -> HeatmapDayCell(
                    epochDay = day,
                    formattedDate = dateStr,
                    status = HeatmapDayStatus.REST,
                    detailLabel = "Descanso / Sin registro"
                )
            }
        }
    }
}

data class ProgressUiState(
    val uid: String = "",
    val profile: UserProfileEntity? = null,
    val weightLogsChronological: List<WeightLogEntity> = emptyList(),
    val checkInIntervalDays: Int = 7,
    val daysSinceLastWeight: Int = 0,
    val isWeightCheckInDue: Boolean = false,
    val projection: WeightProjectionResult? = null,
    val weeklyKcalTotal: Double = 0.0,
    val weeklySessionsCount: Int = 0,
    val recentSessions: List<WorkoutSessionEntity> = emptyList(),
    val heatmapCells: List<HeatmapDayCell> = emptyList(),
    val voltLedger: List<VoltLedgerEntity> = emptyList(),
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val preferences: EnWanPreferences
) : ViewModel() {

    private val activeUid = MutableStateFlow(authRepository.currentUser?.uid.orEmpty())
    private val statusMessage = MutableStateFlow<String?>(null)

    fun bindUser(uid: String) {
        if (uid.isNotBlank() && activeUid.value != uid) {
            activeUid.value = uid
        }
    }

    val uiState: StateFlow<ProgressUiState> = activeUid.flatMapLatest { uid ->
        if (uid.isBlank()) {
            flowOf(ProgressUiState())
        } else {
            val dataFlow = combine(
                syncRepository.observeProfile(uid),
                syncRepository.observeWeightLogs(uid),
                syncRepository.observeWorkouts(uid),
                syncRepository.observeShieldUsages(uid),
                syncRepository.observeVoltLedger(uid)
            ) { profile, weights, workouts, shields, ledger ->
                ProgressDataTuple(profile, weights, workouts, shields, ledger)
            }

            combine(dataFlow, preferences.preferences, statusMessage) { data, prefs, msg ->
                val now = System.currentTimeMillis()
                val chronoWeights = data.weights.sortedBy { it.recordedAtMillis }
                val latestWeightTime = chronoWeights.lastOrNull()?.recordedAtMillis ?: now
                val daysSince = TimeUnit.MILLISECONDS.toDays((now - latestWeightTime).coerceAtLeast(0L)).toInt()
                val interval = prefs.weightCheckInIntervalDays
                val isDue = chronoWeights.isEmpty() || daysSince >= interval

                val sevenDaysAgo = now - TimeUnit.DAYS.toMillis(7)
                val weeklyWorkouts = data.workouts.filter { it.completedAtMillis >= sevenDaysAgo }
                val weeklyKcal = weeklyWorkouts.sumOf { it.caloriesBurnedKcal }

                val projection = data.profile?.let { prof ->
                    WeightProjectionCalculator.projectThreeMonths(
                        goal = TrainingGoal.fromKey(prof.goal),
                        experienceLevel = ExperienceLevel.fromKey(prof.experienceLevel),
                        currentWeightKg = prof.currentWeightKg,
                        weeklyTargetDays = prof.weeklyTargetDays,
                        recentSessionTimestamps = data.workouts.map { it.completedAtMillis },
                        recentSessionVolumesKg = data.workouts.map { it.totalVolumeKg },
                        nowMillis = now
                    )
                }

                val heatmap = HeatmapCalendarBuilder.buildLastDays(
                    totalDays = 84,
                    sessions = data.workouts,
                    shieldUsages = data.shields,
                    nowMillis = now
                )

                ProgressUiState(
                    uid = uid,
                    profile = data.profile,
                    weightLogsChronological = chronoWeights,
                    checkInIntervalDays = interval,
                    daysSinceLastWeight = daysSince,
                    isWeightCheckInDue = isDue,
                    projection = projection,
                    weeklyKcalTotal = weeklyKcal,
                    weeklySessionsCount = weeklyWorkouts.size,
                    recentSessions = data.workouts.take(8),
                    heatmapCells = heatmap,
                    voltLedger = data.ledger.take(10),
                    statusMessage = msg
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProgressUiState()
    )

    fun setWeightReminderInterval(days: Int) {
        viewModelScope.launch {
            preferences.setWeightCheckInIntervalDays(days)
            statusMessage.value = "Recordatorio de pesaje ajustado cada $days días."
        }
    }

    fun recordWeight(weightKg: Double, note: String?) {
        val uid = activeUid.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            syncRepository.logWeight(uid, weightKg, note).onSuccess {
                statusMessage.value = "Pesaje de $weightKg kg guardado y proyectado."
            }
        }
    }

    fun dismissMessage() {
        statusMessage.value = null
    }
}

private data class ProgressDataTuple(
    val profile: UserProfileEntity?,
    val weights: List<WeightLogEntity>,
    val workouts: List<WorkoutSessionEntity>,
    val shields: List<ShieldUsageEntity>,
    val ledger: List<VoltLedgerEntity>
)
