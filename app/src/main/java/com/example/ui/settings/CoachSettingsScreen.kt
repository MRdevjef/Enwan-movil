package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CoachPersonalityAndExigencySection
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.components.EnvironmentSelectorSection
import com.example.ui.components.SessionScheduleSelectorCard
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltElectricRedTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltYellow

@Composable
fun CoachSettingsScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    isEmbeddedTab: Boolean = false,
    onOpenAlarmConfig: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    viewModel: CoachSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (!isEmbeddedTab) {
        BackHandler(enabled = !state.isSaving) {
            onBack()
        }
    }

    val isSarge = state.coachPersonality.isSargeMode

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(VoltCarbonBlack)
            .statusBarsPadding()
            .let { if (isEmbeddedTab) it else it.navigationBarsPadding() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            // Header con botón regresar >= 48.dp cuando es pantalla secundaria
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isEmbeddedTab) 20.dp else 12.dp, vertical = 10.dp)
            ) {
                if (!isEmbeddedTab) {
                    IconButton(
                        onClick = onBack,
                        enabled = !state.isSaving,
                        modifier = Modifier.testTag("coach_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Regresar al Home",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PERFIL DE ENTRENAMIENTO",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSarge) VoltElectricRed else VoltYellow
                    )
                    Text(
                        text = "Entrenador, Equipo y Tiempo",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (!state.isLoaded) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    CircularProgressIndicator(color = VoltYellow)
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    CoachPersonalityAndExigencySection(
                        selectedPersonality = state.coachPersonality,
                        exigencyLevel = state.coachExigencyLevel,
                        onPersonalitySelect = viewModel::onCoachPersonalitySelect,
                        onExigencyLevelChange = viewModel::onExigencyLevelChange
                    )

                    EnvironmentSelectorSection(
                        environment = state.environment,
                        homeEquipment = state.homeEquipment,
                        gymLatitudeInput = state.gymLatitudeInput,
                        gymLongitudeInput = state.gymLongitudeInput,
                        isFetchingLocation = state.isFetchingLocation,
                        locationStatusMessage = state.locationStatusMessage,
                        onEnvironmentSelect = viewModel::onEnvironmentSelect,
                        onEquipmentToggle = viewModel::onEquipmentToggle,
                        onGymLatitudeChange = viewModel::onGymLatitudeChange,
                        onGymLongitudeChange = viewModel::onGymLongitudeChange,
                        onRequestCaptureGps = viewModel::captureCurrentGymLocation,
                        onPermissionDenied = viewModel::onLocationPermissionDenied,
                        onSkipGymLocation = viewModel::skipGymLocationForLater
                    )

                    SessionScheduleSelectorCard(
                        sessionDurationMinutes = state.sessionDurationMinutes,
                        weeklyTargetDays = state.weeklyTargetDays,
                        onDurationSelect = viewModel::onDurationSelect,
                        onWeeklyDaysSelect = viewModel::onWeeklyDaysSelect
                    )

                    state.errorMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VoltElectricRedTint,
                            border = BorderStroke(1.dp, VoltElectricRed.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    onOpenAlarmConfig?.let { openAlarms ->
                        EnWanSecondaryButton(
                            text = "Configurar Alarma Motivacional",
                            leadingIcon = Icons.Rounded.Alarm,
                            onClick = openAlarms,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_open_alarm_button")
                        )
                    }

                    onSignOut?.let { signOutAction ->
                        EnWanSecondaryButton(
                            text = "Cerrar Sesión",
                            leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                            onClick = signOutAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_sign_out_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Surface(
                color = VoltCarbonBlack,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    if (isSarge) {
                        Button(
                            onClick = { viewModel.saveSettings(onSaved) },
                            enabled = !state.isSaving && state.isLoaded,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltElectricRed,
                                contentColor = VoltPureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_coach_settings_button")
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    color = VoltPureWhite,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text(
                                    text = "Guardar Modo Sargento",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else {
                        EnWanPrimaryButton(
                            text = "Guardar Cambios",
                            isLoading = state.isSaving,
                            enabled = state.isLoaded,
                            leadingIcon = Icons.Rounded.Save,
                            onClick = { viewModel.saveSettings(onSaved) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_coach_settings_button")
                        )
                    }
                }
            }
        }
    }
}
