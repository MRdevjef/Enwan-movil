package com.example.feature.alarm

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthRepository
import com.example.data.local.entity.CustomAlarmEntity
import com.example.data.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class AlarmDraftState(
    val draftId: String = UUID.randomUUID().toString(),
    val label: String = "¡Hora de entrenar!",
    val hour: Int = 7,
    val minute: Int = 0,
    val daysOfWeekMask: Int = 0b0111110, // Lun..Vie por defecto
    val sergeantModeEnabled: Boolean = false,
    val audioSourceType: AlarmAudioSourceType = AlarmAudioSourceType.SYSTEM,
    val audioUriOrPath: String? = null,
    val audioDisplayName: String = "Tono predeterminado del sistema",
    val isRecording: Boolean = false,
    val isPreviewPlaying: Boolean = false,
    val statusMessage: String? = null
)

data class AlarmConfigUiState(
    val alarms: List<CustomAlarmEntity> = emptyList(),
    val draft: AlarmDraftState = AlarmDraftState()
)

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val alarmAudioManager: AlarmAudioManager,
    private val alarmScheduler: ExactAlarmScheduler
) : ViewModel() {

    private val uid: String get() = authRepository.currentUser?.uid.orEmpty()
    private val draftState = MutableStateFlow(AlarmDraftState())

    val uiState: StateFlow<AlarmConfigUiState> = combine(
        if (uid.isNotBlank()) syncRepository.observeAlarms(uid) else kotlinx.coroutines.flow.flowOf(emptyList()),
        draftState
    ) { alarms, draft ->
        AlarmConfigUiState(alarms = alarms, draft = draft)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AlarmConfigUiState()
    )

    fun updateLabel(label: String) {
        draftState.update { it.copy(label = label.take(60)) }
    }

    fun updateTime(hour: Int, minute: Int) {
        draftState.update {
            it.copy(
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59)
            )
        }
    }

    fun toggleDayBit(dayBit: Int) {
        draftState.update {
            it.copy(daysOfWeekMask = it.daysOfWeekMask xor dayBit)
        }
    }

    fun toggleSergeantMode(enabled: Boolean) {
        draftState.update { it.copy(sergeantModeEnabled = enabled) }
    }

    fun selectSystemDefaultAudio() {
        stopAudioPreview()
        draftState.update {
            it.copy(
                audioSourceType = AlarmAudioSourceType.SYSTEM,
                audioUriOrPath = null,
                audioDisplayName = "Tono predeterminado del sistema",
                statusMessage = "Tono del sistema seleccionado."
            )
        }
    }

    fun startRecordingVoice() {
        stopAudioPreview()
        val id = draftState.value.draftId
        alarmAudioManager.startVoiceRecording(id).fold(
            onSuccess = {
                draftState.update {
                    it.copy(
                        isRecording = true,
                        statusMessage = "Grabando tu nota motivacional... habla claro."
                    )
                }
            },
            onFailure = { err ->
                draftState.update {
                    it.copy(
                        isRecording = false,
                        statusMessage = "No se pudo iniciar grabación: ${err.message}"
                    )
                }
            }
        )
    }

    fun stopRecordingVoice() {
        alarmAudioManager.stopVoiceRecording().fold(
            onSuccess = { file ->
                draftState.update {
                    it.copy(
                        isRecording = false,
                        audioSourceType = AlarmAudioSourceType.RECORDED,
                        audioUriOrPath = file.absolutePath,
                        audioDisplayName = "Mi nota de voz (.m4a)",
                        statusMessage = "Nota de voz guardada en la app."
                    )
                }
            },
            onFailure = { err ->
                draftState.update {
                    it.copy(
                        isRecording = false,
                        statusMessage = err.message ?: "Grabación cancelada."
                    )
                }
            }
        )
    }

    fun importAudioUri(uri: Uri) {
        stopAudioPreview()
        val id = draftState.value.draftId
        alarmAudioManager.importAudioFromUri(uri, id).fold(
            onSuccess = { info ->
                draftState.update {
                    it.copy(
                        audioSourceType = AlarmAudioSourceType.IMPORTED,
                        audioUriOrPath = info.internalFilePath,
                        audioDisplayName = info.displayName,
                        statusMessage = "Audio importado: ${info.displayName}"
                    )
                }
            },
            onFailure = { err ->
                draftState.update {
                    it.copy(statusMessage = "Error al importar audio: ${err.message}")
                }
            }
        )
    }

    fun toggleAudioPreview() {
        val current = draftState.value
        if (current.isPreviewPlaying) {
            stopAudioPreview()
        } else {
            alarmAudioManager.previewAudio(
                audioSourceType = current.audioSourceType.key,
                audioUriOrPath = current.audioUriOrPath
            )
            draftState.update { it.copy(isPreviewPlaying = true) }
        }
    }

    fun stopAudioPreview() {
        alarmAudioManager.stopAlarmLoop()
        draftState.update { it.copy(isPreviewPlaying = false) }
    }

    fun saveAndScheduleAlarm() {
        if (uid.isBlank()) return
        stopAudioPreview()
        val d = draftState.value
        val entity = CustomAlarmEntity(
            alarmId = d.draftId,
            userId = uid,
            label = d.label.trim().ifBlank { "Entrenamiento EnWan" },
            hour = d.hour,
            minute = d.minute,
            daysOfWeekMask = d.daysOfWeekMask,
            enabled = true,
            sergeantModeEnabled = d.sergeantModeEnabled,
            audioSourceType = d.audioSourceType.key,
            audioUriOrPath = d.audioUriOrPath,
            audioDisplayName = d.audioDisplayName
        )
        viewModelScope.launch {
            syncRepository.saveCustomAlarm(entity)
            alarmScheduler.scheduleAlarm(entity)
            draftState.value = AlarmDraftState(
                statusMessage = "Alarma programada con ${d.audioDisplayName}."
            )
        }
    }

    fun toggleAlarmEnabled(alarm: CustomAlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            syncRepository.toggleAlarm(alarm.alarmId, enabled)
            val updated = alarm.copy(enabled = enabled)
            alarmScheduler.scheduleAlarm(updated)
        }
    }

    fun deleteAlarm(alarmId: String) {
        viewModelScope.launch {
            alarmScheduler.cancelAlarm(alarmId)
            syncRepository.deleteAlarm(alarmId)
        }
    }

    fun dismissStatus() {
        draftState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        alarmAudioManager.stopAlarmLoop()
        if (draftState.value.isRecording) {
            alarmAudioManager.stopVoiceRecording()
        }
        super.onCleared()
    }
}
