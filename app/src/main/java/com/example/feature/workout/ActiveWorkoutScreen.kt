package com.example.feature.workout

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.TrackingType
import com.example.domain.model.TrainingEnvironment
import com.example.feature.workout.gym.GymWorkoutPanel
import com.example.feature.workout.gym.HealthConnectHeartRateReader
import com.example.feature.workout.home.HomePoseCameraView
import com.example.ui.animation.ExerciseKeyframesRegistry
import com.example.ui.animation.ExerciseVectorRig
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import com.example.ui.workout.ExerciseIntroOverlay

@Composable
fun ActiveWorkoutScreen(
    rescueMode: Boolean,
    onExitSession: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutSessionViewModel = hiltViewModel(),
    heartRateReader: HealthConnectHeartRateReader? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(rescueMode) {
        viewModel.startSession(rescueMode)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.refreshGymLocation()
    }

    val healthConnectContract = remember {
        PermissionController.createRequestPermissionResultContract()
    }
    val healthConnectLauncher = rememberLauncherForActivityResult(
        contract = healthConnectContract
    ) { _ ->
        viewModel.refreshHeartRate()
    }

    BackHandler(enabled = state.stage != WorkoutStage.SESSION_SUMMARY) {
        showExitConfirmDialog = true
    }

    // Pantalla de Intro 5-10s (Fase 4)
    if (state.stage == WorkoutStage.PRE_EXERCISE_INTRO) {
        val currentStep = state.currentStep
        if (currentStep != null) {
            ExerciseIntroOverlay(
                exercise = currentStep.planned.exercise,
                sets = currentStep.planned.sets,
                repsOrSeconds = if (currentStep.planned.exercise.trackingType == TrackingType.REPS) {
                    currentStep.planned.targetReps
                } else {
                    currentStep.planned.targetDurationSec
                },
                suggestedWeightKg = state.currentWeightKg,
                initialIntroDurationSec = state.introDurationSec,
                onIntroDurationChanged = viewModel::onIntroDurationChanged,
                onStartExercise = viewModel::onIntroCompleted,
                onSwapExercise = viewModel::openSwapModal,
                onDismiss = { showExitConfirmDialog = true }
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = modifier
                .fillMaxSize()
                .background(VoltCarbonBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header con progreso global, voz y cierre
                if (state.stage != WorkoutStage.SESSION_SUMMARY) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.dayPlan?.dayTitle ?: "Sesión EnWan",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite
                            )
                            Text(
                                text = state.currentStep?.kind?.labelEs ?: "Preparando",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltYellow
                            )
                        }
                        IconButton(
                            onClick = viewModel::toggleVoiceMuted,
                            modifier = Modifier.testTag("workout_voice_mute_button")
                        ) {
                            Icon(
                                imageVector = if (state.isVoiceMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (state.isVoiceMuted) "Activar voz coach" else "Silenciar voz coach",
                                tint = if (state.isVoiceMuted) VoltSecondaryText else VoltYellow
                            )
                        }
                        IconButton(
                            onClick = { showExitConfirmDialog = true },
                            modifier = Modifier.testTag("workout_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Salir de la sesión",
                                tint = VoltPureWhite
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { state.overallProgress },
                        color = VoltYellow,
                        trackColor = VoltGraphite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Banner del Coach
                state.coachBannerText?.takeIf { state.stage == WorkoutStage.ACTIVE_EXERCISE || state.stage == WorkoutStage.REST_COUNTDOWN }?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VoltYellowTint,
                        border = BorderStroke(1.dp, VoltYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltPureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                when (state.stage) {
                    WorkoutStage.LOADING -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            CircularProgressIndicator(color = VoltYellow)
                        }
                    }

                    WorkoutStage.ERROR -> {
                        EnWanCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = state.errorMessage ?: "Ocurrió un error al cargar tu rutina.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VoltPureWhite
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            EnWanPrimaryButton(
                                text = "Volver",
                                onClick = onExitSession,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    WorkoutStage.ACTIVE_EXERCISE -> {
                        val step = state.currentStep
                        if (step != null) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = step.planned.exercise.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = VoltPureWhite
                                )

                                when {
                                    step.kind == SessionStepKind.WARMUP || step.kind == SessionStepKind.COOLDOWN -> {
                                        MobilityOrStretchActiveCard(
                                            step = step,
                                            elapsedSeconds = state.activeElapsedSeconds,
                                            onComplete = { viewModel.completeActiveSet(step.planned.targetDurationSec) },
                                            onSwap = viewModel::openSwapModal
                                        )
                                    }

                                    state.environment == TrainingEnvironment.CASA && !state.useManualHomeFallback -> {
                                        val targetCount = if (step.planned.exercise.trackingType == TrackingType.REPS) {
                                            step.planned.targetReps
                                        } else {
                                            step.planned.targetDurationSec
                                        }
                                        HomePoseCameraView(
                                            exercise = step.planned.exercise,
                                            setNumber = state.currentSetNumber,
                                            totalSets = step.planned.sets,
                                            targetCount = targetCount,
                                            onRepBeep = viewModel::onRepBeep,
                                            onLongPauseDetected = viewModel::onLongPauseDetected,
                                            onSetCompleted = { count, verifiedByCam ->
                                                viewModel.completeActiveSet(count, verifiedByCam)
                                            },
                                            onPauseOrDiscomfort = viewModel::openDiscomfortPauseModal,
                                            onSwitchToManualFallback = viewModel::toggleManualHomeFallback
                                        )
                                    }

                                    state.environment == TrainingEnvironment.CASA && state.useManualHomeFallback -> {
                                        ManualHomeFallbackCard(
                                            step = step,
                                            setNumber = state.currentSetNumber,
                                            elapsedSeconds = state.activeElapsedSeconds,
                                            onCompleteSet = { viewModel.completeActiveSet() },
                                            onRetryCamera = viewModel::toggleManualHomeFallback,
                                            onSwap = viewModel::openSwapModal,
                                            onPauseOrDiscomfort = viewModel::openDiscomfortPauseModal
                                        )
                                    }

                                    else -> {
                                        // MODO GIMNASIO: Privacidad total (cero cámara)
                                        val targetCount = if (step.planned.exercise.trackingType == TrackingType.REPS) {
                                            step.planned.targetReps
                                        } else {
                                            step.planned.targetDurationSec
                                        }
                                        GymWorkoutPanel(
                                            exercise = step.planned.exercise,
                                            setNumber = state.currentSetNumber,
                                            totalSets = step.planned.sets,
                                            targetRepsOrSec = targetCount,
                                            currentWeightKg = state.currentWeightKg,
                                            antiCheatStatus = state.antiCheatStatus,
                                            gpsStatus = state.gpsStatus,
                                            heartRateStatus = state.heartRateStatus,
                                            onAdjustWeight = viewModel::adjustGymWeight,
                                            onCompleteSet = { viewModel.completeActiveSet(targetCount) },
                                            onSwapExercise = viewModel::openSwapModal,
                                            onPauseOrDiscomfort = viewModel::openDiscomfortPauseModal,
                                            onRequestLocationVerification = {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    )
                                                )
                                            },
                                            onRequestHealthConnect = {
                                                if (state.heartRateStatus.hasPermission) {
                                                    viewModel.refreshHeartRate()
                                                } else if (heartRateReader != null) {
                                                    val perms = heartRateReader.getRequiredPermissions()
                                                    if (perms.isNotEmpty()) {
                                                        healthConnectLauncher.launch(perms)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    WorkoutStage.REST_COUNTDOWN -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            RestCountdownView(
                                state = state,
                                onAdd15Sec = { viewModel.addRestSeconds(15) },
                                onSkipRest = viewModel::skipRestAndStartNextSet
                            )
                        }
                    }

                    WorkoutStage.FATIGUE_FEEDBACK -> {
                        Box(modifier = Modifier.weight(1f)) {
                            FatigueFeedbackView(
                                selectedRating = state.selectedFatigueRating,
                                isSaving = state.isSavingSummary,
                                onSelectRating = viewModel::selectFatigueRating,
                                onConfirmSave = viewModel::finalizeSessionAndSave
                            )
                        }
                    }

                    WorkoutStage.SESSION_SUMMARY -> {
                        Box(modifier = Modifier.weight(1f)) {
                            WorkoutSummaryView(
                                state = state,
                                onFinish = onExitSession
                            )
                        }
                    }

                    WorkoutStage.PRE_EXERCISE_INTRO -> Unit
                }
            }
        }
    }

    if (state.showSwapDialog) {
        SwapExerciseDialog(
            alternatives = state.swapAlternatives,
            onSelect = viewModel::applyExerciseSwap,
            onDismiss = viewModel::closeSwapModal
        )
    }

    if (state.showDiscomfortModal) {
        DiscomfortPauseDialog(
            onSwapSafe = viewModel::openSwapModal,
            onSkipExercise = viewModel::skipCurrentExerciseForDiscomfort,
            onResume = viewModel::resumeFromPause
        )
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            containerColor = VoltGraphite,
            title = { Text("¿Salir de la sesión?", color = VoltPureWhite) },
            text = {
                Text(
                    text = "Si sales ahora no se guardarán los Puntos Rayo ni la progresión de esta sesión.",
                    color = VoltSecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirmDialog = false
                    viewModel.abortSession()
                    onExitSession()
                }) {
                    Text("Salir", color = VoltElectricRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("Seguir entrenando", color = VoltYellow)
                }
            }
        )
    }
}

@Composable
private fun MobilityOrStretchActiveCard(
    step: SessionStepItem,
    elapsedSeconds: Int,
    onComplete: () -> Unit,
    onSwap: () -> Unit
) {
    val target = step.planned.targetDurationSec.coerceAtLeast(20)
    val spec = remember(step.planned.exercise.animationTemplateId) {
        ExerciseKeyframesRegistry.resolve(step.planned.exercise.animationTemplateId)
    }

    EnWanCard(
        borderColor = VoltNeonGreen.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            ExerciseVectorRig(
                spec = spec,
                muscleGroup = step.planned.exercise.muscleGroup,
                showPhaseBadge = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Tiempo activo: ${elapsedSeconds}s / ${target}s",
                style = MaterialTheme.typography.titleMedium,
                color = VoltNeonGreen
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = step.planned.exercise.shortInstruction,
            style = MaterialTheme.typography.bodySmall,
            color = VoltSecondaryText
        )
        Spacer(modifier = Modifier.height(14.dp))
        EnWanPrimaryButton(
            text = "Completar bloque",
            leadingIcon = Icons.Rounded.CheckCircle,
            onClick = onComplete,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mobility_complete_button")
        )
        Spacer(modifier = Modifier.height(8.dp))
        EnWanSecondaryButton(
            text = "Cambiar ejercicio",
            leadingIcon = Icons.Rounded.SwapHoriz,
            onClick = onSwap,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ManualHomeFallbackCard(
    step: SessionStepItem,
    setNumber: Int,
    elapsedSeconds: Int,
    onCompleteSet: () -> Unit,
    onRetryCamera: () -> Unit,
    onSwap: () -> Unit,
    onPauseOrDiscomfort: () -> Unit
) {
    val spec = remember(step.planned.exercise.animationTemplateId) {
        ExerciseKeyframesRegistry.resolve(step.planned.exercise.animationTemplateId)
    }

    EnWanCard(
        borderColor = VoltYellow.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "CONTEO MANUAL · SERIE $setNumber/${step.planned.sets}",
            style = MaterialTheme.typography.labelMedium,
            color = VoltYellow,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            ExerciseVectorRig(
                spec = spec,
                muscleGroup = step.planned.exercise.muscleGroup,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (step.planned.exercise.trackingType == TrackingType.REPS) {
                "Meta: ${step.planned.targetReps} repeticiones · ${elapsedSeconds}s"
            } else {
                "Meta: ${step.planned.targetDurationSec}s · ${elapsedSeconds}s"
            },
            style = EnWanMetricTextStyle.copy(fontSize = 22.sp),
            color = VoltPureWhite
        )
        Spacer(modifier = Modifier.height(14.dp))
        EnWanPrimaryButton(
            text = "Serie Completada ✓",
            leadingIcon = Icons.Rounded.CheckCircle,
            onClick = onCompleteSet,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_manual_complete_set_button")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnWanSecondaryButton(
                text = "Usar Cámara",
                leadingIcon = Icons.Rounded.Cameraswitch,
                onClick = onRetryCamera,
                modifier = Modifier.weight(1f)
            )
            EnWanSecondaryButton(
                text = "Cambiar",
                leadingIcon = Icons.Rounded.SwapHoriz,
                onClick = onSwap,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        EnWanSecondaryButton(
            text = "Pausa / Molestia",
            leadingIcon = Icons.Rounded.Pause,
            onClick = onPauseOrDiscomfort,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
