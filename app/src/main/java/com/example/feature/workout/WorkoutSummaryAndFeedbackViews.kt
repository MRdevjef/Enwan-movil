package com.example.feature.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ExerciseModel
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import java.util.Locale

@Composable
fun RestCountdownView(
    state: WorkoutSessionUiState,
    onAdd15Sec: () -> Unit,
    onSkipRest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val step = state.currentStep
    val isActiveRest = step?.planned?.activeRest == true
    val progress = if (state.restTotalSeconds > 0) {
        (state.restRemainingSeconds.toFloat() / state.restTotalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        EnWanCard(
            borderColor = if (isActiveRest) VoltNeonGreen else VoltYellow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isActiveRest) "DESCANSO ACTIVO" else "DESCANSO ENTRE SERIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActiveRest) VoltNeonGreen else VoltYellow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.restRemainingSeconds}s",
                    style = EnWanMetricTextStyle.copy(fontSize = 54.sp, lineHeight = 58.sp),
                    color = VoltPureWhite
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (isActiveRest) VoltNeonGreen else VoltYellow,
                    trackColor = VoltGraphite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                if (isActiveRest) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = VoltNeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Marcha suave en tu lugar para mantener el gasto calórico",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltNeonGreen
                        )
                    }
                } else {
                    Text(
                        text = "Siguiente: Serie ${state.currentSetNumber + 1} de ${step?.planned?.sets ?: 3}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VoltSecondaryText
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnWanSecondaryButton(
                text = "+15s",
                onClick = onAdd15Sec,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rest_add_15s_button")
            )
            EnWanPrimaryButton(
                text = "Saltar descanso",
                leadingIcon = Icons.Rounded.SkipNext,
                onClick = onSkipRest,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("rest_skip_button")
            )
        }
    }
}

@Composable
fun FatigueFeedbackView(
    selectedRating: Int,
    isSaving: Boolean,
    onSelectRating: (Int) -> Unit,
    onConfirmSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        1 to "1 · Muy fácil (sobra energía)",
        2 to "2 · Controlado (puedo subir)",
        3 to "3 · Retador y limpio (punto ideal)",
        4 to "4 · Muy intenso (cerca del límite)",
        5 to "5 · Al fallo total / agotado"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "¿Cómo sentiste la sesión?",
            style = MaterialTheme.typography.headlineMedium,
            color = VoltPureWhite
        )
        Text(
            text = "Usamos tu esfuerzo percibido (RPE 1–5) para calcular exactamente si subes carga o descansas la próxima semana.",
            style = MaterialTheme.typography.bodyMedium,
            color = VoltSecondaryText
        )

        options.forEach { (rating, label) ->
            val selected = selectedRating == rating
            val accent = if (rating == 5) VoltElectricRed else VoltYellow
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) accent.copy(alpha = 0.18f) else VoltGraphite,
                border = BorderStroke(1.5.dp, if (selected) accent else VoltBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectRating(rating) }
                    .testTag("fatigue_option_$rating")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) accent else VoltPureWhite,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        EnWanPrimaryButton(
            text = "Calcular Progresión y Guardar",
            leadingIcon = Icons.Rounded.CheckCircle,
            isLoading = isSaving,
            onClick = onConfirmSave,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fatigue_save_button")
        )
    }
}

@Composable
fun WorkoutSummaryView(
    state: WorkoutSessionUiState,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gamified = state.gamifiedBreakdown
    val totalVolt = gamified?.totalPoints ?: state.pointsBreakdown?.finalPoints ?: 0L
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        EnWanCard(
            borderColor = VoltYellow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = VoltYellow,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (state.isRescueMode) "¡RESCATE 10M COMPLETADO!" else "¡SESIÓN COMPLETADA!",
                    style = MaterialTheme.typography.labelLarge,
                    color = VoltYellow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+$totalVolt ⚡",
                    style = EnWanMetricTextStyle.copy(fontSize = 44.sp),
                    color = VoltYellow
                )
                Text(
                    text = state.dayPlan?.dayTitle ?: "Entrenamiento EnWan",
                    style = MaterialTheme.typography.titleMedium,
                    color = VoltPureWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Métricas físicas + Kcal MET
        EnWanCard(
            borderColor = VoltBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                SummaryStat("DURACIÓN", "${state.totalDurationMinutes} min")
                SummaryStat("KCAL (MET)", "${state.caloriesBurnedKcal.toInt()} kcal")
                SummaryStat("SERIES", "${state.completedSetsTotal}")
                SummaryStat("VOLUMEN", "${state.totalVolumeKg.toInt()} kg")
            }

            if (gamified != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VoltNeonGreenTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = gamified.verificationTier.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = VoltNeonGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Calent. +${gamified.warmupPoints} · Fuerza +${gamified.mainPoints} · Enfriam. +${gamified.cooldownPoints} · Bono sesión +${gamified.completionBonusPoints}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltPureWhite
                        )
                        if (gamified.streakBonusPoints > 0L) {
                            Text(
                                text = "Bono de racha activa: +${gamified.streakBonusPoints} ⚡",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltYellow
                            )
                        }
                    }
                }
            }
        }

        if (state.overloadDecisions.isNotEmpty()) {
            EnWanCard(
                borderColor = VoltYellow.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = VoltYellow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Próxima Sobrecarga Progresiva",
                        style = MaterialTheme.typography.titleMedium,
                        color = VoltPureWhite
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                state.overloadDecisions.take(4).forEach { decision ->
                    Text(
                        text = "• ${decision.messageEs}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }

        EnWanPrimaryButton(
            text = "Volver al Inicio",
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workout_summary_done_button")
        )
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VoltSecondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = VoltPureWhite,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SwapExerciseDialog(
    alternatives: List<ExerciseModel>,
    onSelect: (ExerciseModel) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoltGraphite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = VoltYellow)
                Text("Cambiar ejercicio", color = VoltPureWhite)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (alternatives.isEmpty()) {
                    Text(
                        text = "No hay otra variante compatible en este grupo muscular con tu equipo actual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText
                    )
                } else {
                    Text(
                        text = "Mantenemos el mismo patrón biomecánico y duración total de tu rutina:",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText
                    )
                    alternatives.forEach { alt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VoltCarbonBlack,
                            border = BorderStroke(1.dp, VoltYellow.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(alt) }
                                .testTag("swap_option_${alt.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = alt.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${alt.muscleGroup.displayNameEs} · Nivel ${alt.difficulty}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VoltYellow
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = VoltYellow)
            }
        }
    )
}

@Composable
fun DiscomfortPauseDialog(
    onSwapSafe: () -> Unit,
    onSkipExercise: () -> Unit,
    onResume: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onResume,
        containerColor = VoltGraphite,
        title = { Text("Pausa / Molestia física", color = VoltPureWhite) },
        text = {
            Text(
                text = "Si sientes dolor agudo o molestia articular, detente de inmediato. Puedes cambiar por un ejercicio seguro o saltar este bloque.",
                style = MaterialTheme.typography.bodyMedium,
                color = VoltSecondaryText
            )
        },
        confirmButton = {
            TextButton(onClick = onSwapSafe) {
                Text("Cambiar ejercicio", color = VoltYellow, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSkipExercise) {
                    Text("Saltar", color = VoltElectricRed)
                }
                TextButton(onClick = onResume) {
                    Text("Reanudar", color = VoltNeonGreen)
                }
            }
        }
    )
}
