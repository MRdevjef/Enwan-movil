package com.example.feature.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CustomAlarmEntity
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.components.EnWanTextField
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltElectricRedTint
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import java.util.Locale

private val WeekDaysList = listOf(
    (1 shl 1) to "L",
    (1 shl 2) to "M",
    (1 shl 3) to "X",
    (1 shl 4) to "J",
    (1 shl 5) to "V",
    (1 shl 6) to "S",
    (1 shl 0) to "D"
)

@Composable
fun AlarmConfigScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlarmViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val draft = state.draft

    BackHandler(onBack = onBack)

    DisposableEffect(Unit) {
        onDispose { viewModel.stopAudioPreview() }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startRecordingVoice()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.saveAndScheduleAlarm()
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioUri(uri)
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(VoltCarbonBlack)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("alarm_config_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = VoltPureWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ALARMA DE EXIGENCIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = VoltYellow
                        )
                        Text(
                            text = "Horarios y Audio Motivacional",
                            style = MaterialTheme.typography.titleLarge,
                            color = VoltPureWhite
                        )
                    }
                }
            }

            draft.statusMessage?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoltNeonGreenTint,
                        border = BorderStroke(1.dp, VoltNeonGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltPureWhite,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Editor de nueva alarma
            item {
                EnWanCard(
                    borderColor = VoltYellow.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nueva Alarma",
                        style = MaterialTheme.typography.titleMedium,
                        color = VoltPureWhite
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Selector visual de hora y minuto con steppers táctiles >= 48.dp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TimeStepperColumn(
                            label = "HORA",
                            value = String.format(Locale.US, "%02d", draft.hour),
                            onIncrement = { viewModel.updateTime((draft.hour + 1) % 24, draft.minute) },
                            onDecrement = { viewModel.updateTime((draft.hour + 23) % 24, draft.minute) },
                            tagPrefix = "alarm_hour"
                        )
                        Text(
                            text = ":",
                            style = EnWanMetricTextStyle.copy(fontSize = 40.sp),
                            color = VoltYellow,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        TimeStepperColumn(
                            label = "MIN",
                            value = String.format(Locale.US, "%02d", draft.minute),
                            onIncrement = { viewModel.updateTime(draft.hour, (draft.minute + 5) % 60) },
                            onDecrement = { viewModel.updateTime(draft.hour, (draft.minute + 55) % 60) },
                            tagPrefix = "alarm_minute"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Días de la semana",
                        style = MaterialTheme.typography.labelMedium,
                        color = VoltSecondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WeekDaysList.forEach { (bit, letter) ->
                            val selected = (draft.daysOfWeekMask and bit) != 0
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) VoltYellow else VoltGraphite)
                                    .clickable { viewModel.toggleDayBit(bit) }
                                    .testTag("alarm_day_$letter")
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VoltCarbonBlack else VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    EnWanTextField(
                        value = draft.label,
                        onValueChange = viewModel::updateLabel,
                        label = "Mensaje motivacional"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Forzar Modo Sargento",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (draft.sergeantModeEnabled) VoltElectricRed else VoltPureWhite
                            )
                            Text(
                                text = "Pantalla negra + pulsos rojos + exigencia alta",
                                style = MaterialTheme.typography.bodySmall,
                                color = VoltSecondaryText
                            )
                        }
                        Switch(
                            checked = draft.sergeantModeEnabled,
                            onCheckedChange = viewModel::toggleSergeantMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoltPureWhite,
                                checkedTrackColor = VoltElectricRed
                            ),
                            modifier = Modifier.testTag("alarm_sergeant_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Selector de sonido (Grabar / Importar / Sistema)
                    Text(
                        text = "Sonido de la alarma",
                        style = MaterialTheme.typography.labelMedium,
                        color = VoltSecondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoltGraphite,
                        border = BorderStroke(1.dp, VoltBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when (draft.audioSourceType) {
                                        AlarmAudioSourceType.RECORDED -> Icons.Rounded.GraphicEq
                                        AlarmAudioSourceType.IMPORTED -> Icons.Rounded.MusicNote
                                        AlarmAudioSourceType.SYSTEM -> Icons.Rounded.NotificationsActive
                                    },
                                    contentDescription = null,
                                    tint = VoltYellow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = draft.audioSourceType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoltYellow
                                    )
                                    Text(
                                        text = draft.audioDisplayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VoltPureWhite
                                    )
                                }
                            }
                            IconButton(
                                onClick = viewModel::toggleAudioPreview,
                                modifier = Modifier.testTag("alarm_audio_preview_button")
                            ) {
                                Icon(
                                    imageVector = if (draft.isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (draft.isPreviewPlaying) "Detener vista previa" else "Escuchar audio",
                                    tint = VoltYellow
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EnWanSecondaryButton(
                            text = if (draft.isRecording) "Detener" else "Grabar voz",
                            leadingIcon = if (draft.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            onClick = {
                                if (draft.isRecording) {
                                    viewModel.stopRecordingVoice()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.startRecordingVoice()
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_record_voice_button")
                        )

                        EnWanSecondaryButton(
                            text = "Importar",
                            leadingIcon = Icons.Rounded.AudioFile,
                            onClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_import_audio_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    EnWanSecondaryButton(
                        text = "Usar tono predeterminado",
                        leadingIcon = Icons.Rounded.NotificationsActive,
                        onClick = viewModel::selectSystemDefaultAudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_system_audio_button")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    EnWanPrimaryButton(
                        text = "Guardar y Programar Alarma",
                        leadingIcon = Icons.Rounded.Alarm,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.saveAndScheduleAlarm()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_save_schedule_button")
                    )
                }
            }

            if (state.alarms.isNotEmpty()) {
                item {
                    Text(
                        text = "Tus alarmas programadas",
                        style = MaterialTheme.typography.titleMedium,
                        color = VoltPureWhite
                    )
                }

                items(state.alarms, key = { it.alarmId }) { alarm ->
                    ScheduledAlarmCard(
                        alarm = alarm,
                        onToggle = { enabled -> viewModel.toggleAlarmEnabled(alarm, enabled) },
                        onTestRing = {
                            context.startActivity(
                                Intent(context, AlarmRingingActivity::class.java).apply {
                                    putExtra(ExactAlarmScheduler.EXTRA_ALARM_ID, alarm.alarmId)
                                    putExtra(ExactAlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
                                }
                            )
                        },
                        onDelete = { viewModel.deleteAlarm(alarm.alarmId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    value: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    tagPrefix: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.testTag("${tagPrefix}_plus")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Subir $label",
                tint = VoltYellow
            )
        }
        Text(
            text = value,
            style = EnWanMetricTextStyle.copy(fontSize = 38.sp),
            color = VoltPureWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VoltSecondaryText
        )
        IconButton(
            onClick = onDecrement,
            modifier = Modifier.testTag("${tagPrefix}_minus")
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Bajar $label",
                tint = VoltYellow
            )
        }
    }
}

@Composable
private fun ScheduledAlarmCard(
    alarm: CustomAlarmEntity,
    onToggle: (Boolean) -> Unit,
    onTestRing: () -> Unit,
    onDelete: () -> Unit
) {
    EnWanCard(
        borderColor = if (alarm.sergeantModeEnabled) VoltElectricRed.copy(alpha = 0.5f) else VoltBorder,
        contentPadding = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                    style = EnWanMetricTextStyle.copy(fontSize = 26.sp),
                    color = if (alarm.enabled) VoltYellow else VoltSecondaryText
                )
                Text(
                    text = alarm.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = VoltPureWhite
                )
                Text(
                    text = "${ExactAlarmScheduler.formatDaysMask(alarm.daysOfWeekMask)} · ${alarm.audioDisplayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VoltCarbonBlack,
                    checkedTrackColor = VoltYellow
                )
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            EnWanSecondaryButton(
                text = "Probar alarma ahora",
                leadingIcon = Icons.Rounded.PlayArrow,
                onClick = onTestRing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("test_alarm_${alarm.alarmId}")
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_alarm_${alarm.alarmId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar alarma",
                    tint = VoltElectricRed
                )
            }
        }
    }
}
