package com.example.ui.workout

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExercisePhase
import com.example.domain.model.TrackingType
import com.example.ui.animation.ExerciseKeyframesRegistry
import com.example.ui.animation.ExerciseVectorRig
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltGraphiteElevated
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import kotlinx.coroutines.delay
import java.util.Locale

private val IntroDurationOptions = listOf(5, 8, 10)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseIntroOverlay(
    exercise: ExerciseModel,
    sets: Int,
    repsOrSeconds: Int,
    suggestedWeightKg: Double? = null,
    initialIntroDurationSec: Int = 8,
    onIntroDurationChanged: ((Int) -> Unit)? = null,
    onStartExercise: () -> Unit,
    onSwapExercise: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val normalizedInitial = if (initialIntroDurationSec in IntroDurationOptions) {
        initialIntroDurationSec
    } else {
        8
    }

    var selectedPresetSec by remember(exercise.id) { mutableIntStateOf(normalizedInitial) }
    var totalTargetSec by remember(exercise.id) { mutableIntStateOf(normalizedInitial) }
    var remainingSec by remember(exercise.id) { mutableIntStateOf(normalizedInitial) }
    var isAudioMuted by remember { mutableStateOf(false) }
    var didTriggerStart by remember(exercise.id) { mutableStateOf(false) }

    val cueEngine = remember(context) { PreExerciseCountdownCueEngine(context) }
    DisposableEffect(cueEngine) {
        onDispose { cueEngine.release() }
    }

    if (onDismiss != null) {
        BackHandler(onBack = onDismiss)
    }

    LaunchedEffect(exercise.id, totalTargetSec, isAudioMuted) {
        while (remainingSec > 0 && !didTriggerStart) {
            if (remainingSec in 1..3 && !isAudioMuted) {
                cueEngine.playCountdownTick(remainingSec)
            }
            delay(1_000L)
            remainingSec = (remainingSec - 1).coerceAtLeast(0)
        }
        if (remainingSec == 0 && !didTriggerStart) {
            didTriggerStart = true
            if (!isAudioMuted) {
                cueEngine.playGoCue()
            }
            delay(280L)
            onStartExercise()
        }
    }

    val animationSpec = remember(exercise.animationTemplateId) {
        ExerciseKeyframesRegistry.resolve(exercise.animationTemplateId)
    }

    val progressTarget = if (totalTargetSec > 0) {
        remainingSec.toFloat() / totalTargetSec.toFloat()
    } else {
        0f
    }
    val animatedRingProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "intro_countdown_ring"
    )

    Surface(
        color = VoltCarbonBlack,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Phase badge, duration presets, mute toggle & circular countdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PhaseBadge(phase = exercise.phase)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IntroDurationOptions.forEach { optionSec ->
                                val isSelected = selectedPresetSec == optionSec
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) VoltYellowTint else VoltGraphite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) VoltYellow else VoltBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            selectedPresetSec = optionSec
                                            totalTargetSec = optionSec
                                            remainingSec = optionSec
                                            onIntroDurationChanged?.invoke(optionSec)
                                        }
                                        .testTag("intro_preset_${optionSec}s")
                                ) {
                                    Text(
                                        text = "${optionSec}s",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) VoltYellow else VoltSecondaryText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { isAudioMuted = !isAudioMuted },
                            modifier = Modifier.testTag("intro_audio_toggle")
                        ) {
                            Icon(
                                imageVector = if (isAudioMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isAudioMuted) {
                                    "Activar voz de cuenta regresiva"
                                } else {
                                    "Silenciar cuenta regresiva"
                                },
                                tint = if (isAudioMuted) VoltSecondaryText else VoltYellow
                            )
                        }

                        CountdownRingBadge(
                            remainingSec = remainingSec,
                            progress = animatedRingProgress
                        )
                    }
                }

                // Parametric Articulated Vector Animation Stage
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = VoltGraphite,
                    border = BorderStroke(1.dp, VoltBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 300.dp)
                ) {
                    ExerciseVectorRig(
                        spec = animationSpec,
                        muscleGroup = exercise.muscleGroup,
                        showPhaseBadge = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Title & Prescription Chips
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = VoltPureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val prescriptionLabel = when (exercise.trackingType) {
                            TrackingType.REPS -> "$sets series × $repsOrSeconds reps"
                            TrackingType.DURATION_SEC -> "$sets series × ${repsOrSeconds}s"
                        }
                        PrescriptionChip(
                            icon = if (exercise.trackingType == TrackingType.REPS) {
                                Icons.Rounded.Repeat
                            } else {
                                Icons.Rounded.Timer
                            },
                            label = prescriptionLabel,
                            highlighted = true
                        )

                        if (suggestedWeightKg != null && suggestedWeightKg > 0.0) {
                            val weightText = if (suggestedWeightKg % 1.0 == 0.0) {
                                "${suggestedWeightKg.toInt()} kg sugeridos"
                            } else {
                                String.format(Locale.US, "%.1f kg sugeridos", suggestedWeightKg)
                            }
                            PrescriptionChip(
                                icon = Icons.Rounded.FitnessCenter,
                                label = weightText,
                                highlighted = true
                            )
                        }

                        if (exercise.isUnilateral) {
                            PrescriptionChip(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Por lado",
                                highlighted = false
                            )
                        }
                    }
                }

                // Large, distance-readable instruction card
                EnWanCard(
                    borderColor = VoltYellow.copy(alpha = 0.35f),
                    containerColor = VoltGraphiteElevated,
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "CLAVE TÉCNICA",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = exercise.shortInstruction,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = VoltPureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Action Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EnWanPrimaryButton(
                    text = if (remainingSec <= 1) "¡Arrancando!" else "Saltar / Ya me lo sé",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    onClick = {
                        if (!didTriggerStart) {
                            didTriggerStart = true
                            onStartExercise()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intro_skip_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EnWanSecondaryButton(
                        text = "+5s más tiempo",
                        leadingIcon = Icons.Rounded.Add,
                        onClick = {
                            val updatedTotal = (totalTargetSec + 5).coerceAtMost(20)
                            totalTargetSec = updatedTotal
                            remainingSec = (remainingSec + 5).coerceAtMost(20)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("intro_extend_time_button")
                    )

                    TextButton(
                        onClick = onSwapExercise,
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("intro_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = VoltSecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Cambiar ejercicio",
                            style = MaterialTheme.typography.labelLarge,
                            color = VoltSecondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseBadge(phase: ExercisePhase) {
    val (label, accent, bg) = when (phase) {
        ExercisePhase.WARMUP -> Triple("CALENTAMIENTO", VoltNeonGreen, VoltNeonGreenTint)
        ExercisePhase.MAIN -> Triple("BLOQUE PRINCIPAL", VoltYellow, VoltYellowTint)
        ExercisePhase.METABOLIC -> Triple("FINAL METABÓLICO", VoltYellow, VoltYellowTint)
        ExercisePhase.COOLDOWN -> Triple("ENFRIAMIENTO", VoltNeonGreen, VoltNeonGreenTint)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PrescriptionChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) VoltYellowTint else VoltGraphite,
        border = BorderStroke(1.dp, if (highlighted) VoltYellow.copy(alpha = 0.4f) else VoltBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) VoltYellow else VoltSecondaryText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) VoltPureWhite else VoltSecondaryText
            )
        }
    }
}

@Composable
private fun CountdownRingBadge(
    remainingSec: Int,
    progress: Float
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Comenzando en $remainingSec segundos"
            }
            .testTag("intro_countdown_ring")
    ) {
        CircularProgressIndicator(
            progress = { 1f },
            color = VoltBorder,
            strokeWidth = 4.dp,
            modifier = Modifier.fillMaxSize()
        )
        CircularProgressIndicator(
            progress = { progress },
            color = VoltYellow,
            strokeWidth = 4.dp,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .background(VoltGraphite, CircleShape)
        ) {
            Text(
                text = if (remainingSec > 0) "$remainingSec" else "YA",
                style = EnWanMetricTextStyle.copy(fontSize = 18.sp),
                color = VoltYellow
            )
        }
    }
}
