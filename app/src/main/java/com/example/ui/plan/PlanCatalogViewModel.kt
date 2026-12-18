package com.example.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthRepository
import com.example.data.repository.SyncRepository
import com.example.domain.engine.WeeklyWorkoutPlan
import com.example.domain.engine.WorkoutPlanGenerator
import com.example.domain.engine.toEngineProfile
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.MuscleGroup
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
import javax.inject.Inject

data class PlanCatalogUiState(
    val uid: String = "",
    val weeklyPlan: WeeklyWorkoutPlan? = null,
    val selectedDayIndex: Int = 0,
    val fullCatalog: List<ExerciseModel> = emptyList(),
    val filteredCatalog: List<ExerciseModel> = emptyList(),
    val searchQuery: String = "",
    val environmentFilter: ExerciseEnvironment? = null,
    val muscleFilter: MuscleGroup? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanCatalogViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val workoutPlanGenerator: WorkoutPlanGenerator
) : ViewModel() {

    private val activeUid = MutableStateFlow(authRepository.currentUser?.uid.orEmpty())
    private val selectedDayIdx = MutableStateFlow(0)
    private val searchQuery = MutableStateFlow("")
    private val environmentFilter = MutableStateFlow<ExerciseEnvironment?>(null)
    private val muscleFilter = MutableStateFlow<MuscleGroup?>(null)

    private val catalogFlow = flow {
        emit(syncRepository.getAllExercisesOnce())
    }

    fun bindUser(uid: String) {
        if (uid.isNotBlank() && activeUid.value != uid) {
            activeUid.value = uid
        }
    }

    val uiState: StateFlow<PlanCatalogUiState> = activeUid.flatMapLatest { uid ->
        if (uid.isBlank()) {
            flowOf(PlanCatalogUiState())
        } else {
            val filtersFlow = combine(
                selectedDayIdx,
                searchQuery,
                environmentFilter,
                muscleFilter
            ) { dayIdx, query, env, muscle ->
                PlanFilterTuple(dayIdx, query, env, muscle)
            }

            combine(
                syncRepository.observeProfile(uid),
                syncRepository.observeWorkouts(uid),
                catalogFlow,
                filtersFlow
            ) { profile, workouts, catalog, filters ->
                val plan = if (profile != null && catalog.isNotEmpty()) {
                    workoutPlanGenerator.generateWeeklyPlan(
                        profile = profile.toEngineProfile(),
                        catalog = catalog
                    )
                } else {
                    null
                }

                val safeDayIdx = if (plan != null && plan.trainingDays.isNotEmpty()) {
                    filters.dayIdx.coerceIn(0, plan.trainingDays.lastIndex)
                } else {
                    0
                }

                val q = filters.query.trim().lowercase()
                val filtered = catalog.filter { ex ->
                    val matchesQuery = q.isBlank() ||
                        ex.name.lowercase().contains(q) ||
                        ex.muscleGroup.displayNameEs.lowercase().contains(q)
                    val matchesEnv = filters.env == null || ex.environment == filters.env
                    val matchesMuscle = filters.muscle == null || ex.muscleGroup == filters.muscle
                    matchesQuery && matchesEnv && matchesMuscle
                }

                val suggestedDefaultDay = if (plan != null && plan.trainingDays.isNotEmpty() && filters.dayIdx == 0) {
                    workouts.size % plan.trainingDays.size
                } else {
                    safeDayIdx
                }

                PlanCatalogUiState(
                    uid = uid,
                    weeklyPlan = plan,
                    selectedDayIndex = suggestedDefaultDay,
                    fullCatalog = catalog,
                    filteredCatalog = filtered,
                    searchQuery = filters.query,
                    environmentFilter = filters.env,
                    muscleFilter = filters.muscle
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PlanCatalogUiState()
    )

    fun selectPlanDay(index: Int) {
        selectedDayIdx.value = index.coerceAtLeast(0)
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectEnvironmentFilter(env: ExerciseEnvironment?) {
        environmentFilter.value = env
    }

    fun selectMuscleFilter(muscle: MuscleGroup?) {
        muscleFilter.value = muscle
    }
}

private data class PlanFilterTuple(
    val dayIdx: Int,
    val query: String,
    val env: ExerciseEnvironment?,
    val muscle: MuscleGroup?
)
