package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.currentStep > 0 && !state.isSaving) {
        viewModel.goToPreviousStep()
    }

    val targetProgress = (state.currentStep + 1).toFloat() / state.totalSteps.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320),
        label = "onboardingProgress"
    )

    val (stepTag, stepTitle, stepSubtitle) = when (state.currentStep) {
        0 -> Triple(
            "DESCARGO DE RESPONSABILIDAD",
            "Antes de encender motores",
            "Lee y confirma este aviso obligatorio para entrenar con seguridad."
        )
        1 -> Triple(
            "PASO 1 DE 5 · BIOMETRÍA",
            "Tu punto de partida",
            "Calculamos tu IMC al instante y calibramos cargas iniciales exactas."
        )
        2 -> Triple(
            "PASO 2 DE 5 · OBJETIVO",
            "¿Qué meta atacamos?",
            "Tu objetivo define volumen, rangos de repeticiones y descansos."
        )
        3 -> Triple(
            "PASO 3 DE 5 · EXPERIENCIA",
            "¿Cuánto tiempo llevas entrenando?",
            "Adaptamos la progresión matemática a tu nivel real."
        )
        4 -> Triple(
            "PASO 4 DE 5 · ENTORNO Y TIEMPO",
            "Tu terreno y agenda",
            "Configura casa o gimnasio y el tiempo real que tienes por sesión."
        )
        else -> Triple(
            "PASO 5 DE 5 · ENTRENADOR Y ALARMA",
            "Elige a tu Coach EnWan",
            "Personaliza su carácter y el nivel de exigencia de tus avisos."
        )
    }

    val isSargeAccentActive = state.currentStep == 5 && state.coachPersonality.isSargeMode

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
                .widthIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.currentStep > 0) {
                        IconButton(
                            onClick = viewModel::goToPreviousStep,
                            enabled = !state.isSaving,
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Paso anterior",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        OnboardingHeaderRewardPill()
                    }
                    Text(
                        text = "${state.currentStep + 1} / ${state.totalSteps}",
                        style = MaterialTheme.typography.labelLarge,
                        color = VoltYellow
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = VoltYellow,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("onboarding_progress_bar")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stepTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSargeAccentActive) VoltElectricRed else VoltYellow
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stepTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stepSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(
                    targetState = state.currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(260)) { fullWidth ->
                            if (forward) fullWidth / 4 else -fullWidth / 4
                        } + fadeIn(tween(220))).togetherWith(
                            slideOutHorizontally(tween(220)) { fullWidth ->
                                if (forward) -fullWidth / 4 else fullWidth / 4
                            } + fadeOut(tween(180))
                        )
                    },
                    label = "onboardingStepTransition"
                ) { step ->
                    when (step) {
                        0 -> DisclaimerStepContent(
                            accepted = state.healthDisclaimerAccepted,
                            onToggleAccepted = viewModel::toggleDisclaimerAccepted
                        )
                        1 -> BiometricsStepContent(
                            state = state,
                            onNameChange = viewModel::onDisplayNameChange,
                            onSexSelect = viewModel::onBiologicalSexSelect,
                            onAgeChange = viewModel::onAgeChange,
                            onHeightChange = viewModel::onHeightChange,
                            onWeightChange = viewModel::onWeightChange
                        )
                        2 -> GoalStepContent(
                            selectedGoal = state.selectedGoal,
                            onGoalSelect = viewModel::onGoalSelect
                        )
                        3 -> ExperienceStepContent(
                            selectedExperience = state.selectedExperience,
                            onExperienceSelect = viewModel::onExperienceSelect
                        )
                        4 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        }
                        else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CoachPersonalityAndExigencySection(
                                selectedPersonality = state.coachPersonality,
                                exigencyLevel = state.coachExigencyLevel,
                                onPersonalitySelect = viewModel::onCoachPersonalitySelect,
                                onExigencyLevelChange = viewModel::onExigencyLevelChange
                            )
                            NutritionOptInMiniCard(
                                checked = state.nutritionInterestOptIn,
                                onCheckedChange = viewModel::onNutritionToggle
                            )
                        }
                    }
                }

                state.errorMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(14.dp))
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

                Spacer(modifier = Modifier.height(20.dp))
            }

            Surface(
                color = VoltCarbonBlack,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    if (state.currentStep > 0) {
                        EnWanSecondaryButton(
                            text = "Atrás",
                            enabled = !state.isSaving,
                            onClick = viewModel::goToPreviousStep,
                            modifier = Modifier
                                .weight(0.4f)
                                .testTag("onboarding_prev_cta")
                        )
                    }

                    if (state.currentStep < state.totalSteps - 1) {
                        val canContinue = state.currentStep != 0 || state.healthDisclaimerAccepted
                        EnWanPrimaryButton(
                            text = if (state.currentStep == 0) "Acepto y continúo" else "Continuar",
                            enabled = canContinue,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            onClick = viewModel::goToNextStep,
                            modifier = Modifier
                                .weight(if (state.currentStep > 0) 0.6f else 1f)
                                .testTag("onboarding_next_button")
                        )
                    } else if (isSargeAccentActive) {
                        Button(
                            onClick = { viewModel.submitOnboarding(onOnboardingComplete) },
                            enabled = !state.isSaving,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltElectricRed,
                                contentColor = VoltPureWhite
                            ),
                            modifier = Modifier
                                .weight(0.6f)
                                .height(54.dp)
                                .testTag("complete_onboarding_button")
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    color = VoltPureWhite,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.padding(4.dp)
                                )
                            } else {
                                Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text(
                                    text = "¡Iniciar Modo Sargento!",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else {
                        EnWanPrimaryButton(
                            text = "Activar Alto Voltaje",
                            isLoading = state.isSaving,
                            leadingIcon = Icons.Rounded.Bolt,
                            onClick = { viewModel.submitOnboarding(onOnboardingComplete) },
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("complete_onboarding_button")
                        )
                    }
                }
            }
        }
    }
}
