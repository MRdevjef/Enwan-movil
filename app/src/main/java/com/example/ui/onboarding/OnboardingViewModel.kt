package com.example.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.location.GymLocationHelper
import com.example.data.repository.SyncRepository
import com.example.domain.math.BmiAssessment
import com.example.domain.math.SportsScienceCalculator
import com.example.domain.model.BiologicalSex
import com.example.domain.model.CoachPersonality
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class OnboardingUiState(
    val currentStep: Int = 0,
    val healthDisclaimerAccepted: Boolean = false,
    val healthDisclaimerAcceptedAtMillis: Long = 0L,
    val displayName: String = "",
    val biologicalSex: BiologicalSex = BiologicalSex.MASCULINO,
    val ageInput: String = "26",
    val heightInput: String = "175",
    val weightInput: String = "72.0",
    val selectedGoal: TrainingGoal = TrainingGoal.GANAR_MASA,
    val selectedExperience: ExperienceLevel = ExperienceLevel.INTERMEDIO,
    val environment: TrainingEnvironment = TrainingEnvironment.CASA,
    val homeEquipment: Set<HomeEquipmentItem> = setOf(HomeEquipmentItem.PESO_CORPORAL),
    val gymLatitudeInput: String = "",
    val gymLongitudeInput: String = "",
    val gymSkippedForLater: Boolean = false,
    val isFetchingLocation: Boolean = false,
    val locationStatusMessage: String? = null,
    val sessionDurationMinutes: Int = 45,
    val weeklyTargetDays: Int = 4,
    val coachPersonality: CoachPersonality = CoachPersonality.EQUILIBRADO,
    val coachExigencyLevel: Int = 5,
    val nutritionInterestOptIn: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val totalSteps: Int = 6

    val liveBmi: BmiAssessment?
        get() {
            val weight = weightInput.replace(",", ".").toDoubleOrNull() ?: return null
            val height = heightInput.toIntOrNull() ?: return null
            return SportsScienceCalculator.calculateBmi(weight, height)
        }

    val parsedGymCoordinates: Pair<Double, Double>?
        get() {
            val lat = gymLatitudeInput.replace(",", ".").toDoubleOrNull() ?: return null
            val lng = gymLongitudeInput.replace(",", ".").toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
            return lat to lng
        }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val gymLocationHelper: GymLocationHelper,
    auth: FirebaseAuth
) : ViewModel() {

    private val currentUser = auth.currentUser

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            displayName = currentUser?.displayName.orEmpty().ifBlank { "Atleta EnWan" }
        )
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun toggleDisclaimerAccepted(accepted: Boolean) {
        _uiState.update {
            it.copy(
                healthDisclaimerAccepted = accepted,
                healthDisclaimerAcceptedAtMillis = if (accepted) System.currentTimeMillis() else 0L,
                errorMessage = null
            )
        }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value.take(80), errorMessage = null) }
    }

    fun onBiologicalSexSelect(sex: BiologicalSex) {
        _uiState.update { it.copy(biologicalSex = sex, errorMessage = null) }
    }

    fun onAgeChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(ageInput = filtered, errorMessage = null) }
    }

    fun onHeightChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(heightInput = filtered, errorMessage = null) }
    }

    fun onWeightChange(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
        _uiState.update { it.copy(weightInput = cleaned, errorMessage = null) }
    }

    fun onGoalSelect(goal: TrainingGoal) {
        _uiState.update { it.copy(selectedGoal = goal, errorMessage = null) }
    }

    fun onExperienceSelect(level: ExperienceLevel) {
        _uiState.update { it.copy(selectedExperience = level, errorMessage = null) }
    }

    fun onEnvironmentSelect(env: TrainingEnvironment) {
        _uiState.update { it.copy(environment = env, errorMessage = null) }
    }

    fun onEquipmentToggle(item: HomeEquipmentItem) {
        if (item.isAlwaysActive) return
        _uiState.update { state ->
            val updated = state.homeEquipment.toMutableSet()
            if (updated.contains(item)) {
                updated.remove(item)
            } else {
                updated.add(item)
            }
            updated.add(HomeEquipmentItem.PESO_CORPORAL)
            state.copy(homeEquipment = updated, errorMessage = null)
        }
    }

    fun onGymLatitudeChange(value: String) {
        _uiState.update {
            it.copy(
                gymLatitudeInput = value.take(18),
                gymSkippedForLater = false,
                errorMessage = null
            )
        }
    }

    fun onGymLongitudeChange(value: String) {
        _uiState.update {
            it.copy(
                gymLongitudeInput = value.take(18),
                gymSkippedForLater = false,
                errorMessage = null
            )
        }
    }

    fun skipGymLocationForLater() {
        _uiState.update {
            it.copy(
                gymLatitudeInput = "",
                gymLongitudeInput = "",
                gymSkippedForLater = true,
                locationStatusMessage = "Configurarás tu geocerca de 80 m más adelante desde el perfil.",
                errorMessage = null
            )
        }
    }

    fun captureCurrentGymLocation() {
        if (_uiState.value.isFetchingLocation) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingLocation = true,
                    locationStatusMessage = "Obteniendo coordenadas GPS...",
                    errorMessage = null
                )
            }
            gymLocationHelper.fetchCurrentLocation().fold(
                onSuccess = { coords ->
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            gymLatitudeInput = String.format(Locale.US, "%.5f", coords.latitude),
                            gymLongitudeInput = String.format(Locale.US, "%.5f", coords.longitude),
                            gymSkippedForLater = false,
                            locationStatusMessage = "Ubicación fijada con radio de 80 m para detectar llegada."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            locationStatusMessage = err.localizedMessage
                                ?: "No pudimos leer tu GPS ahora. Puedes escribir coordenadas o configurar después."
                        )
                    }
                }
            )
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                locationStatusMessage = "Sin permiso de ubicación. Toca \"Configurar después\" o ingresa coordenadas manualmente."
            )
        }
    }

    fun onDurationSelect(minutes: Int) {
        if (minutes in listOf(20, 30, 45, 60)) {
            _uiState.update { it.copy(sessionDurationMinutes = minutes, errorMessage = null) }
        }
    }

    fun onWeeklyDaysSelect(days: Int) {
        if (days in listOf(3, 4, 5, 6)) {
            _uiState.update { it.copy(weeklyTargetDays = days, errorMessage = null) }
        }
    }

    fun onCoachPersonalitySelect(personality: CoachPersonality) {
        _uiState.update { state ->
            val suggestedExigency = if (personality == CoachPersonality.MODO_SARGENTO && state.coachExigencyLevel < 8) {
                8
            } else {
                state.coachExigencyLevel
            }
            state.copy(
                coachPersonality = personality,
                coachExigencyLevel = suggestedExigency,
                errorMessage = null
            )
        }
    }

    fun onExigencyLevelChange(level: Int) {
        _uiState.update { it.copy(coachExigencyLevel = level.coerceIn(1, 10), errorMessage = null) }
    }

    fun onNutritionToggle(enabled: Boolean) {
        _uiState.update { it.copy(nutritionInterestOptIn = enabled) }
    }

    fun goToPreviousStep() {
        _uiState.update { state ->
            if (state.currentStep > 0) {
                state.copy(currentStep = state.currentStep - 1, errorMessage = null)
            } else {
                state
            }
        }
    }

    fun goToNextStep() {
        val state = _uiState.value
        val validationError = validateStep(state.currentStep, state)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        if (state.currentStep < state.totalSteps - 1) {
            _uiState.update {
                it.copy(currentStep = it.currentStep + 1, errorMessage = null)
            }
        }
    }

    private fun validateStep(step: Int, state: OnboardingUiState): String? {
        return when (step) {
            0 -> if (!state.healthDisclaimerAccepted) {
                "Confirma la casilla de aptitud física para continuar."
            } else null
            1 -> {
                if (state.displayName.trim().isEmpty()) return "Escribe tu nombre o apodo deportivo."
                val age = state.ageInput.toIntOrNull()
                if (age == null || age !in 14..100) return "Ingresa una edad válida entre 14 y 100 años."
                val height = state.heightInput.toIntOrNull()
                if (height == null || height !in 100..250) return "Ingresa una estatura válida entre 100 y 250 cm."
                val weight = state.weightInput.replace(",", ".").toDoubleOrNull()
                if (weight == null || weight < 25.0 || weight > 350.0) {
                    return "Ingresa un peso válido entre 25 y 350 kg."
                }
                null
            }
            4 -> {
                if (state.environment == TrainingEnvironment.GIMNASIO &&
                    (state.gymLatitudeInput.isNotBlank() || state.gymLongitudeInput.isNotBlank()) &&
                    state.parsedGymCoordinates == null
                ) {
                    "Revisa las coordenadas del gimnasio o toca \"Configurar después\"."
                } else null
            }
            else -> null
        }
    }

    fun submitOnboarding(onCompleted: () -> Unit) {
        val state = _uiState.value
        val uid = currentUser?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Sesión no válida. Vuelve a iniciar con Google.") }
            return
        }
        val step0Err = validateStep(0, state)
        val step1Err = validateStep(1, state)
        val step4Err = validateStep(4, state)
        val firstErr = step0Err ?: step1Err ?: step4Err
        if (firstErr != null) {
            _uiState.update { it.copy(errorMessage = firstErr) }
            return
        }

        val age = state.ageInput.toInt()
        val height = state.heightInput.toInt()
        val weight = state.weightInput.replace(",", ".").toDouble()
        val coords = if (state.environment == TrainingEnvironment.GIMNASIO) state.parsedGymCoordinates else null

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = syncRepository.completeOnboarding(
                uid = uid,
                displayName = state.displayName,
                email = currentUser.email.orEmpty(),
                biologicalSex = state.biologicalSex,
                ageYears = age,
                heightCm = height,
                weightKg = weight,
                goal = state.selectedGoal,
                experience = state.selectedExperience,
                environment = state.environment,
                homeEquipment = state.homeEquipment,
                gymLatitude = coords?.first,
                gymLongitude = coords?.second,
                sessionDurationMinutes = state.sessionDurationMinutes,
                weeklyTargetDays = state.weeklyTargetDays,
                coachPersonality = state.coachPersonality,
                coachExigencyLevel = state.coachExigencyLevel,
                healthDisclaimerAcceptedAtMillis = state.healthDisclaimerAcceptedAtMillis.takeIf { it > 0L }
                    ?: System.currentTimeMillis(),
                nutritionInterestOptIn = state.nutritionInterestOptIn
            )
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    onCompleted()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage
                                ?: "Guardado en tu dispositivo. Se sincronizará al estabilizarse la señal."
                        )
                    }
                    onCompleted()
                }
            )
        }
    }
}
