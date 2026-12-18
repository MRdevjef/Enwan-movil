package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.location.GymLocationHelper
import com.example.data.repository.SyncRepository
import com.example.domain.model.CoachPersonality
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrainingEnvironment
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class CoachSettingsUiState(
    val isLoaded: Boolean = false,
    val environment: TrainingEnvironment = TrainingEnvironment.CASA,
    val homeEquipment: Set<HomeEquipmentItem> = setOf(HomeEquipmentItem.PESO_CORPORAL),
    val gymLatitudeInput: String = "",
    val gymLongitudeInput: String = "",
    val isFetchingLocation: Boolean = false,
    val locationStatusMessage: String? = null,
    val sessionDurationMinutes: Int = 45,
    val weeklyTargetDays: Int = 4,
    val coachPersonality: CoachPersonality = CoachPersonality.EQUILIBRADO,
    val coachExigencyLevel: Int = 5,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val parsedGymCoordinates: Pair<Double, Double>?
        get() {
            val lat = gymLatitudeInput.replace(",", ".").toDoubleOrNull() ?: return null
            val lng = gymLongitudeInput.replace(",", ".").toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
            return lat to lng
        }
}

@HiltViewModel
class CoachSettingsViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val gymLocationHelper: GymLocationHelper,
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(CoachSettingsUiState())
    val uiState: StateFlow<CoachSettingsUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            val profile = syncRepository.observeProfile(uid).firstOrNull()
            if (profile != null) {
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        environment = TrainingEnvironment.fromKey(profile.environment),
                        homeEquipment = HomeEquipmentItem.parseCsv(profile.homeEquipmentCsv),
                        gymLatitudeInput = profile.gymLatitude?.let { lat ->
                            String.format(Locale.US, "%.5f", lat)
                        }.orEmpty(),
                        gymLongitudeInput = profile.gymLongitude?.let { lng ->
                            String.format(Locale.US, "%.5f", lng)
                        }.orEmpty(),
                        sessionDurationMinutes = if (profile.sessionDurationMinutes in listOf(20, 30, 45, 60)) {
                            profile.sessionDurationMinutes
                        } else 45,
                        weeklyTargetDays = profile.weeklyTargetDays.coerceIn(3, 6),
                        coachPersonality = CoachPersonality.fromKey(profile.coachPersonality),
                        coachExigencyLevel = profile.coachExigencyLevel.coerceIn(1, 10)
                    )
                }
            } else {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    fun onEnvironmentSelect(env: TrainingEnvironment) {
        _uiState.update { it.copy(environment = env, errorMessage = null) }
    }

    fun onEquipmentToggle(item: HomeEquipmentItem) {
        if (item.isAlwaysActive) return
        _uiState.update { state ->
            val updated = state.homeEquipment.toMutableSet()
            if (updated.contains(item)) updated.remove(item) else updated.add(item)
            updated.add(HomeEquipmentItem.PESO_CORPORAL)
            state.copy(homeEquipment = updated, errorMessage = null)
        }
    }

    fun onGymLatitudeChange(value: String) {
        _uiState.update { it.copy(gymLatitudeInput = value.take(18), errorMessage = null) }
    }

    fun onGymLongitudeChange(value: String) {
        _uiState.update { it.copy(gymLongitudeInput = value.take(18), errorMessage = null) }
    }

    fun skipGymLocationForLater() {
        _uiState.update {
            it.copy(
                gymLatitudeInput = "",
                gymLongitudeInput = "",
                locationStatusMessage = "Geocerca limpiada. Podrás fijarla cuando estés en tu gimnasio.",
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
                            locationStatusMessage = "Ubicación fijada con radio de 80 m."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            locationStatusMessage = err.localizedMessage
                                ?: "No pudimos leer tu GPS ahora."
                        )
                    }
                }
            )
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                locationStatusMessage = "Permiso de ubicación denegado. Puedes escribir coordenadas manuales."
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
        _uiState.update { it.copy(coachPersonality = personality, errorMessage = null) }
    }

    fun onExigencyLevelChange(level: Int) {
        _uiState.update { it.copy(coachExigencyLevel = level.coerceIn(1, 10), errorMessage = null) }
    }

    fun saveSettings(onSaved: () -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Sesión no válida.") }
            return
        }
        val state = _uiState.value
        if (state.environment == TrainingEnvironment.GIMNASIO &&
            (state.gymLatitudeInput.isNotBlank() || state.gymLongitudeInput.isNotBlank()) &&
            state.parsedGymCoordinates == null
        ) {
            _uiState.update { it.copy(errorMessage = "Revisa las coordenadas del gimnasio o toca \"Configurar después\".") }
            return
        }

        val coords = if (state.environment == TrainingEnvironment.GIMNASIO) state.parsedGymCoordinates else null

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            syncRepository.updateCoachAndTrainingSettings(
                uid = uid,
                environment = state.environment,
                homeEquipment = state.homeEquipment,
                gymLatitude = coords?.first,
                gymLongitude = coords?.second,
                sessionDurationMinutes = state.sessionDurationMinutes,
                weeklyTargetDays = state.weeklyTargetDays,
                coachPersonality = state.coachPersonality,
                coachExigencyLevel = state.coachExigencyLevel
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    onSaved()
                },
                onFailure = {
                    _uiState.update { it.copy(isSaving = false) }
                    // Guardado en Room; WorkManager completará la subida
                    onSaved()
                }
            )
        }
    }
}
