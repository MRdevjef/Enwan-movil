package com.example.feature.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.CoachMoment
import com.example.core.audio.CoachVoiceEngine
import com.example.data.auth.AuthRepository
import com.example.data.local.EnWanPreferences
import com.example.data.local.entity.UserProfileEntity
import com.example.data.repository.SyncRepository
import com.example.domain.engine.EngineUserProfile
import com.example.domain.engine.ExerciseProgressState
import com.example.domain.engine.ExerciseSwapEngine
import com.example.domain.engine.OverloadDecision
import com.example.domain.engine.ProgressiveOverloadEngine
import com.example.domain.engine.StartingWeightCalculator
import com.example.domain.engine.WorkoutPlanGenerator
import com.example.domain.engine.toEngineProfile
import com.example.domain.gamification.GamificationEngine
import com.example.domain.gamification.SessionPointsInput
import com.example.domain.math.MetExerciseSegment
import com.example.domain.math.WeightProjectionCalculator
import com.example.domain.model.CoachPersonality
import com.example.domain.model.ExerciseModel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrackingType
import com.example.domain.model.TrainingEnvironment
import com.example.feature.workout.gym.AntiCheatSetTimer
import com.example.feature.workout.gym.GymLocationVerifier
import com.example.feature.workout.gym.HealthConnectHeartRateReader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max

@HiltViewModel
class WorkoutSessionViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val preferences: EnWanPreferences,
    private val workoutPlanGenerator: WorkoutPlanGenerator,
    private val startingWeightCalculator: StartingWeightCalculator,
    private val progressiveOverloadEngine: ProgressiveOverloadEngine,
    private val exerciseSwapEngine: ExerciseSwapEngine,
    private val coachVoiceEngine: CoachVoiceEngine,
    private val gymLocationVerifier: GymLocationVerifier,
    private val healthConnectReader: HealthConnectHeartRateReader
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutSessionUiState())
    val uiState: StateFlow<WorkoutSessionUiState> = _uiState.asStateFlow()

    private var profileEntity: UserProfileEntity? = null
    private var engineProfile: EngineUserProfile? = null
    private var catalog: List<ExerciseModel> = emptyList()
    private var progressMap: MutableMap<String, ExerciseProgressState> = mutableMapOf()
    private var sessionStartedMillis: Long = System.currentTimeMillis()
    private var setTimerJob: Job? = null
    private var restTimerJob: Job? = null

    private val currentExerciseCompletedReps = mutableListOf<Int>()
    private var currentExerciseDurationAccumulatedSec = 0
    private val completedLogs = mutableListOf<CompletedExerciseLog>()
    private var cameraVerifiedSetsCount = 0

    private val coachPersonality: CoachPersonality
        get() = CoachPersonality.fromKey(profileEntity?.coachPersonality)

    fun startSession(rescueMode: Boolean) {
        if (_uiState.value.dayPlan != null && _uiState.value.isRescueMode == rescueMode &&
            _uiState.value.stage != WorkoutStage.LOADING && _uiState.value.stage != WorkoutStage.ERROR
        ) {
            return
        }

        val uid = authRepository.currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            _uiState.update {
                it.copy(stage = WorkoutStage.ERROR, errorMessage = "Inicia sesión para cargar tu rutina.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(stage = WorkoutStage.LOADING, isRescueMode = rescueMode, errorMessage = null) }
            sessionStartedMillis = System.currentTimeMillis()
            completedLogs.clear()
            currentExerciseCompletedReps.clear()
            cameraVerifiedSetsCount = 0

            val profile = syncRepository.observeProfile(uid).firstOrNull()
            if (profile == null) {
                _uiState.update {
                    it.copy(stage = WorkoutStage.ERROR, errorMessage = "No encontramos tu perfil en almacenamiento local.")
                }
                return@launch
            }

            val allExercises = syncRepository.getAllExercisesOnce()
            if (allExercises.isEmpty()) {
                _uiState.update {
                    it.copy(stage = WorkoutStage.ERROR, errorMessage = "El catálogo de ejercicios aún se está preparando.")
                }
                return@launch
            }

            val savedProgress = syncRepository.getExerciseProgressMap(uid).toMutableMap()
            val pastWorkouts = syncRepository.observeWorkouts(uid).firstOrNull().orEmpty()

            profileEntity = profile
            val engineProf = profile.toEngineProfile()
            engineProfile = engineProf
            catalog = allExercises
            progressMap = savedProgress

            val dayPlan = if (rescueMode) {
                workoutPlanGenerator.generateTenMinuteRescueWorkout(
                    profile = engineProf,
                    catalog = allExercises,
                    progressMap = savedProgress
                )
            } else {
                val weekly = workoutPlanGenerator.generateWeeklyPlan(
                    profile = engineProf,
                    catalog = allExercises,
                    progressMap = savedProgress
                )
                val dayIdx = if (weekly.trainingDays.isEmpty()) 0 else pastWorkouts.size % weekly.trainingDays.size
                weekly.trainingDays.getOrNull(dayIdx)
            }

            if (dayPlan == null) {
                _uiState.update {
                    it.copy(stage = WorkoutStage.ERROR, errorMessage = "No fue posible construir la sesión.")
                }
                return@launch
            }

            val steps = buildList {
                dayPlan.warmup.forEach { add(SessionStepItem(SessionStepKind.WARMUP, it)) }
                dayPlan.mainBlock.forEach { add(SessionStepItem(SessionStepKind.MAIN, it)) }
                dayPlan.metabolicBlock.forEach { add(SessionStepItem(SessionStepKind.METABOLIC, it)) }
                dayPlan.cooldown.forEach { add(SessionStepItem(SessionStepKind.COOLDOWN, it)) }
            }

            if (steps.isEmpty()) {
                _uiState.update {
                    it.copy(stage = WorkoutStage.ERROR, errorMessage = "La sesión generada no contiene ejercicios.")
                }
                return@launch
            }

            preferences.setMidSetProtection(true, dayPlan.dayTitle)

            val env = if (rescueMode) TrainingEnvironment.CASA else engineProf.environment
            val initialBanner = coachVoiceEngine.speakMomentCue(coachPersonality, CoachMoment.SESSION_START)

            val firstWeight = steps.first().planned.suggestedWeightKg
            _uiState.update {
                it.copy(
                    stage = WorkoutStage.PRE_EXERCISE_INTRO,
                    isRescueMode = rescueMode,
                    environment = env,
                    dayPlan = dayPlan,
                    steps = steps,
                    currentStepIndex = 0,
                    currentSetNumber = 1,
                    currentWeightKg = firstWeight,
                    coachBannerText = initialBanner,
                    heartRateStatus = it.heartRateStatus.copy(
                        isSupportedOnDevice = healthConnectReader.isAvailable()
                    )
                )
            }

            if (env == TrainingEnvironment.GIMNASIO) {
                refreshGymLocation()
                refreshHeartRate()
            }
        }
    }

    fun onIntroCompleted() {
        val state = _uiState.value
        val step = state.currentStep ?: return
        currentExerciseCompletedReps.clear()
        currentExerciseDurationAccumulatedSec = 0

        val weight = step.planned.suggestedWeightKg
        val minAntiCheatSec = AntiCheatSetTimer.computeMinimumSetSeconds(
            exercise = step.planned.exercise,
            targetReps = step.planned.targetReps,
            targetDurationSec = step.planned.targetDurationSec
        )

        _uiState.update {
            it.copy(
                stage = WorkoutStage.ACTIVE_EXERCISE,
                currentSetNumber = 1,
                currentWeightKg = weight,
                activeElapsedSeconds = 0,
                isPaused = false,
                antiCheatStatus = AntiCheatSetTimer.evaluate(0, minAntiCheatSec)
            )
        }

        if (state.environment == TrainingEnvironment.GIMNASIO && weight != null && weight > 0.0) {
            coachVoiceEngine.speakDirect(
                "${step.planned.exercise.name}, ${weight.toInt()} kilos, ${step.planned.targetReps} repeticiones.",
                coachPersonality
            )
        } else {
            coachVoiceEngine.speakDirect(step.planned.exercise.name, coachPersonality)
        }

        startActiveSetTimer(minAntiCheatSec)
    }

    fun onIntroDurationChanged(seconds: Int) {
        _uiState.update { it.copy(introDurationSec = seconds) }
    }

    fun onRepBeep(isMilestone: Boolean) {
        coachVoiceEngine.playRepBeep(isMilestone)
        if (!isMilestone) {
            // Motivación ocasional a mitad de serie sin repetir
            if (Math.random() < 0.25) {
                val cue = coachVoiceEngine.speakMomentCue(coachPersonality, CoachMoment.MID_SET, minCooldownMillis = 7_500L)
                _uiState.update { it.copy(coachBannerText = cue) }
            }
        }
    }

    fun onLongPauseDetected() {
        val cue = coachVoiceEngine.speakMomentCue(coachPersonality, CoachMoment.LONG_PAUSE, minCooldownMillis = 8_000L)
        _uiState.update { it.copy(coachBannerText = cue) }
    }

    fun toggleManualHomeFallback() {
        _uiState.update { it.copy(useManualHomeFallback = !it.useManualHomeFallback) }
    }

    fun toggleVoiceMuted() {
        val next = !_uiState.value.isVoiceMuted
        coachVoiceEngine.setMuted(next)
        _uiState.update { it.copy(isVoiceMuted = next) }
    }

    fun adjustGymWeight(deltaKg: Double) {
        val step = _uiState.value.currentStep ?: return
        val current = _uiState.value.currentWeightKg ?: return
        val minWeight = (step.planned.exercise.minStartWeightKg ?: 0.0).coerceAtLeast(2.5)
        val updatedWeight = (current + deltaKg).coerceAtLeast(minWeight)
        val uid = authRepository.currentUser?.uid.orEmpty()

        val updatedState = startingWeightCalculator.recordManualBaseline(
            existingState = progressMap[step.planned.exercise.id],
            exercise = step.planned.exercise,
            actualLiftedKg = updatedWeight
        )
        progressMap[step.planned.exercise.id] = updatedState

        _uiState.update { it.copy(currentWeightKg = updatedState.currentWeightKg) }
        if (uid.isNotBlank()) {
            viewModelScope.launch {
                syncRepository.saveExerciseProgress(uid, updatedState)
            }
        }
    }

    fun completeActiveSet(
        completedRepsOrSeconds: Int? = null,
        verifiedByCamera: Boolean = false
    ) {
        setTimerJob?.cancel()
        val state = _uiState.value
        val step = state.currentStep ?: return
        val planned = step.planned

        if (verifiedByCamera) {
            cameraVerifiedSetsCount += 1
        }

        val recordedCount = completedRepsOrSeconds ?: if (planned.exercise.trackingType == TrackingType.REPS) {
            planned.targetReps
        } else {
            planned.targetDurationSec
        }
        currentExerciseCompletedReps.add(recordedCount)
        currentExerciseDurationAccumulatedSec += max(state.activeElapsedSeconds, planned.workSeconds)

        val weightUsed = state.currentWeightKg ?: 0.0
        val addedVolume = if (planned.exercise.trackingType == TrackingType.REPS && weightUsed > 0.0) {
            recordedCount * weightUsed
        } else {
            0.0
        }

        val newCompletedSetsTotal = state.completedSetsTotal + 1
        val newVolume = state.totalVolumeKg + addedVolume
        val cue = coachVoiceEngine.speakMomentCue(coachPersonality, CoachMoment.SET_COMPLETE)

        if (state.currentSetNumber < planned.sets) {
            // Iniciar descanso hacia la siguiente serie
            val restSec = planned.restSeconds.coerceIn(10, 180)
            _uiState.update {
                it.copy(
                    stage = WorkoutStage.REST_COUNTDOWN,
                    completedSetsTotal = newCompletedSetsTotal,
                    totalVolumeKg = newVolume,
                    restRemainingSeconds = restSec,
                    restTotalSeconds = restSec,
                    coachBannerText = cue
                )
            }
            startRestCountdown()
        } else {
            // Terminó todas las series de este ejercicio
            completedLogs.add(
                CompletedExerciseLog(
                    kind = step.kind,
                    planned = planned,
                    completedSets = currentExerciseCompletedReps.size,
                    completedRepsPerSet = currentExerciseCompletedReps.toList(),
                    totalDurationSec = currentExerciseDurationAccumulatedSec,
                    usedWeightKg = state.currentWeightKg
                )
            )
            _uiState.update {
                it.copy(
                    completedSetsTotal = newCompletedSetsTotal,
                    totalVolumeKg = newVolume,
                    coachBannerText = cue
                )
            }
            advanceToNextExercise()
        }
    }

    fun addRestSeconds(extraSec: Int = 15) {
        _uiState.update {
            val next = (it.restRemainingSeconds + extraSec).coerceAtMost(240)
            it.copy(
                restRemainingSeconds = next,
                restTotalSeconds = max(it.restTotalSeconds, next)
            )
        }
    }

    fun skipRestAndStartNextSet() {
        restTimerJob?.cancel()
        beginNextSetAfterRest()
    }

    private fun beginNextSetAfterRest() {
        val state = _uiState.value
        val step = state.currentStep ?: return
        val nextSet = state.currentSetNumber + 1
        val minAntiCheatSec = AntiCheatSetTimer.computeMinimumSetSeconds(
            exercise = step.planned.exercise,
            targetReps = step.planned.targetReps,
            targetDurationSec = step.planned.targetDurationSec
        )
        _uiState.update {
            it.copy(
                stage = WorkoutStage.ACTIVE_EXERCISE,
                currentSetNumber = nextSet,
                activeElapsedSeconds = 0,
                isPaused = false,
                antiCheatStatus = AntiCheatSetTimer.evaluate(0, minAntiCheatSec)
            )
        }
        startActiveSetTimer(minAntiCheatSec)
    }

    private fun advanceToNextExercise() {
        val state = _uiState.value
        val nextIndex = state.currentStepIndex + 1
        if (nextIndex < state.steps.size) {
            val nextStep = state.steps[nextIndex]
            _uiState.update {
                it.copy(
                    stage = WorkoutStage.PRE_EXERCISE_INTRO,
                    currentStepIndex = nextIndex,
                    currentSetNumber = 1,
                    currentWeightKg = nextStep.planned.suggestedWeightKg,
                    activeElapsedSeconds = 0
                )
            }
        } else {
            setTimerJob?.cancel()
            restTimerJob?.cancel()
            _uiState.update { it.copy(stage = WorkoutStage.FATIGUE_FEEDBACK) }
            if (state.environment == TrainingEnvironment.GIMNASIO) {
                refreshGymLocation()
                refreshHeartRate()
            }
        }
    }

    fun openSwapModal() {
        val state = _uiState.value
        val step = state.currentStep ?: return
        val prof = engineProfile ?: return
        setTimerJob?.cancel()

        val currentIds = state.steps.map { it.planned.exercise.id }.toSet()
        val alternatives = exerciseSwapEngine.findSwapAlternatives(
            exerciseToReplace = step.planned.exercise,
            currentSessionExerciseIds = currentIds,
            profile = prof,
            catalog = catalog,
            maxResults = 3
        )
        _uiState.update {
            it.copy(
                isPaused = true,
                showDiscomfortModal = false,
                swapAlternatives = alternatives,
                showSwapDialog = true
            )
        }
    }

    fun closeSwapModal() {
        _uiState.update { it.copy(showSwapDialog = false, isPaused = false) }
        if (_uiState.value.stage == WorkoutStage.ACTIVE_EXERCISE) {
            val minReq = _uiState.value.antiCheatStatus.minimumRequiredSeconds
            startActiveSetTimer(minReq)
        }
    }

    fun applyExerciseSwap(replacement: ExerciseModel) {
        val state = _uiState.value
        val step = state.currentStep ?: return
        val currentPlan = state.dayPlan ?: return
        val prof = engineProfile ?: return

        val updatedPlan = exerciseSwapEngine.swapExerciseInPlan(
            dayPlan = currentPlan,
            exerciseIdToReplace = step.planned.exercise.id,
            replacement = replacement,
            profile = prof,
            startingWeightCalculator = startingWeightCalculator,
            progressMap = progressMap
        )
        val updatedSteps = buildList {
            updatedPlan.warmup.forEach { add(SessionStepItem(SessionStepKind.WARMUP, it)) }
            updatedPlan.mainBlock.forEach { add(SessionStepItem(SessionStepKind.MAIN, it)) }
            updatedPlan.metabolicBlock.forEach { add(SessionStepItem(SessionStepKind.METABOLIC, it)) }
            updatedPlan.cooldown.forEach { add(SessionStepItem(SessionStepKind.COOLDOWN, it)) }
        }
        val newWeight = updatedSteps.getOrNull(state.currentStepIndex)?.planned?.suggestedWeightKg

        _uiState.update {
            it.copy(
                dayPlan = updatedPlan,
                steps = updatedSteps,
                currentSetNumber = 1,
                currentWeightKg = newWeight,
                showSwapDialog = false,
                isPaused = false,
                stage = WorkoutStage.PRE_EXERCISE_INTRO,
                coachBannerText = "Reemplazo listo: ${replacement.name}"
            )
        }
    }

    fun openDiscomfortPauseModal() {
        setTimerJob?.cancel()
        _uiState.update { it.copy(isPaused = true, showDiscomfortModal = true) }
    }

    fun resumeFromPause() {
        _uiState.update { it.copy(isPaused = false, showDiscomfortModal = false) }
        if (_uiState.value.stage == WorkoutStage.ACTIVE_EXERCISE) {
            startActiveSetTimer(_uiState.value.antiCheatStatus.minimumRequiredSeconds)
        }
    }

    fun skipCurrentExerciseForDiscomfort() {
        setTimerJob?.cancel()
        _uiState.update { it.copy(isPaused = false, showDiscomfortModal = false) }
        advanceToNextExercise()
    }

    fun refreshGymLocation() {
        val profile = profileEntity ?: return
        viewModelScope.launch {
            val status = gymLocationVerifier.verifyAtGym(
                gymLatitude = profile.gymLatitude,
                gymLongitude = profile.gymLongitude,
                configuredRadiusMeters = profile.gymRadiusMeters
            )
            _uiState.update { it.copy(gpsStatus = status) }
        }
    }

    fun refreshHeartRate() {
        viewModelScope.launch {
            val hr = healthConnectReader.verifyWorkoutHeartRate(
                windowStartMillis = sessionStartedMillis,
                windowEndMillis = System.currentTimeMillis()
            )
            _uiState.update { it.copy(heartRateStatus = hr) }
        }
    }

    fun selectFatigueRating(rating: Int) {
        _uiState.update { it.copy(selectedFatigueRating = rating.coerceIn(1, 5)) }
    }

    fun finalizeSessionAndSave() {
        val state = _uiState.value
        val uid = authRepository.currentUser?.uid.orEmpty()
        val plan = state.dayPlan ?: return
        if (uid.isBlank() || state.isSavingSummary) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSummary = true) }

            if (state.environment == TrainingEnvironment.GIMNASIO) {
                refreshHeartRate()
            }
            val latestState = _uiState.value

            val homeEquip = HomeEquipmentItem.parseCsv(profileEntity?.homeEquipmentCsv)
            val decisions = mutableListOf<OverloadDecision>()

            completedLogs
                .filter { it.planned.exercise.phase.name == "MAIN" }
                .forEach { log ->
                    val existing = progressMap[log.planned.exercise.id] ?: ExerciseProgressState(
                        exerciseId = log.planned.exercise.id,
                        currentWeightKg = log.usedWeightKg ?: 0.0,
                        targetReps = log.planned.targetReps,
                        targetSets = log.planned.sets,
                        targetWorkSeconds = log.planned.workSeconds,
                        targetRestSeconds = log.planned.restSeconds,
                        activeRestEnabled = log.planned.activeRest,
                        progressionWeek = log.planned.progressionWeek
                    )
                    val decision = progressiveOverloadEngine.evaluateSession(
                        exercise = log.planned.exercise,
                        currentState = existing,
                        completedSets = log.completedSets,
                        completedRepsPerSet = log.completedRepsPerSet,
                        completedDurationSec = log.totalDurationSec,
                        fatigueRating = latestState.selectedFatigueRating,
                        repRangeMin = log.planned.repRangeMin,
                        repRangeMax = log.planned.repRangeMax,
                        availableCatalog = catalog,
                        availableHomeEquipment = homeEquip
                    )
                    decisions.add(decision)
                    syncRepository.saveExerciseProgress(uid, decision.updatedState)
                }

            val legacyBreakdown = WorkoutPointsCalculator.calculate(
                completedSets = latestState.completedSetsTotal.coerceAtLeast(1),
                totalVolumeKg = latestState.totalVolumeKg,
                gpsVerified = latestState.gpsStatus.gpsVerified,
                heartRateVerified = latestState.heartRateStatus.heartRateVerified,
                planMultiplier = plan.voltPointsMultiplier
            )

            val streakDays = syncRepository.observeStreak(uid).firstOrNull()?.currentStreakDays ?: 0
            val warmupCompleted = completedLogs.count { it.kind == SessionStepKind.WARMUP }
            val mainCompleted = completedLogs.count {
                it.kind == SessionStepKind.MAIN || it.kind == SessionStepKind.METABOLIC
            }
            val cooldownCompleted = completedLogs.count { it.kind == SessionStepKind.COOLDOWN }
            val fullCompleted = completedLogs.size >= latestState.steps.size && latestState.steps.isNotEmpty()

            val gamified = GamificationEngine.calculateSessionPoints(
                SessionPointsInput(
                    warmupExercisesCompleted = warmupCompleted,
                    mainExercisesCompleted = mainCompleted,
                    cooldownExercisesCompleted = cooldownCompleted,
                    fullSessionCompleted = fullCompleted,
                    environment = latestState.environment,
                    cameraPoseVerified = latestState.environment == TrainingEnvironment.CASA && cameraVerifiedSetsCount > 0,
                    gpsVerified = latestState.gpsStatus.gpsVerified,
                    heartRateVerified = latestState.heartRateStatus.heartRateVerified,
                    currentStreakDays = streakDays,
                    planMultiplier = plan.voltPointsMultiplier
                )
            )

            val metSegments = completedLogs.map { log ->
                MetExerciseSegment(
                    metValue = log.planned.exercise.metValue,
                    durationSeconds = log.totalDurationSec.coerceAtLeast(15)
                )
            }
            val userWeightKg = profileEntity?.currentWeightKg ?: 72.0
            val caloriesKcal = WeightProjectionCalculator.calculateSessionKcal(metSegments, userWeightKg)

            val durationMins = ((System.currentTimeMillis() - sessionStartedMillis) / 60_000L)
                .toInt()
                .coerceIn(1, 240)

            syncRepository.logWorkoutSession(
                uid = uid,
                routineTitle = plan.dayTitle,
                durationMinutes = durationMins,
                totalVolumeKg = latestState.totalVolumeKg,
                completedSets = latestState.completedSetsTotal.coerceAtLeast(1),
                averageHeartRateBpm = latestState.heartRateStatus.averageBpm,
                customVoltPoints = gamified.totalPoints,
                caloriesBurnedKcal = caloriesKcal,
                isRescueSession = latestState.isRescueMode,
                verificationMultiplier = gamified.verificationMultiplier,
                verificationLabel = gamified.verificationTier.shortBadge
            )
            preferences.setMidSetProtection(false)

            val celebration = coachVoiceEngine.speakMomentCue(coachPersonality, CoachMoment.CELEBRATION)

            _uiState.update {
                it.copy(
                    stage = WorkoutStage.SESSION_SUMMARY,
                    isSavingSummary = false,
                    totalDurationMinutes = durationMins,
                    caloriesBurnedKcal = caloriesKcal,
                    pointsBreakdown = legacyBreakdown,
                    gamifiedBreakdown = gamified,
                    overloadDecisions = decisions,
                    coachBannerText = celebration
                )
            }
        }
    }

    fun abortSession() {
        setTimerJob?.cancel()
        restTimerJob?.cancel()
        coachVoiceEngine.stopSpeaking()
        viewModelScope.launch {
            preferences.setMidSetProtection(false)
        }
    }

    private fun startActiveSetTimer(minRequiredSec: Int) {
        setTimerJob?.cancel()
        setTimerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _uiState.value
                if (current.stage != WorkoutStage.ACTIVE_EXERCISE || current.isPaused) break
                val nextElapsed = current.activeElapsedSeconds + 1
                _uiState.update {
                    it.copy(
                        activeElapsedSeconds = nextElapsed,
                        antiCheatStatus = AntiCheatSetTimer.evaluate(nextElapsed, minRequiredSec)
                    )
                }
            }
        }
    }

    private fun startRestCountdown() {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _uiState.value
                if (current.stage != WorkoutStage.REST_COUNTDOWN) break
                val nextRem = (current.restRemainingSeconds - 1).coerceAtLeast(0)
                _uiState.update { it.copy(restRemainingSeconds = nextRem) }
                if (nextRem in 0..3) {
                    coachVoiceEngine.playRestTick(nextRem, coachPersonality)
                }
                if (nextRem == 0) {
                    delay(350L)
                    beginNextSetAfterRest()
                    break
                }
            }
        }
    }

    override fun onCleared() {
        setTimerJob?.cancel()
        restTimerJob?.cancel()
        coachVoiceEngine.stopSpeaking()
        super.onCleared()
    }
}
