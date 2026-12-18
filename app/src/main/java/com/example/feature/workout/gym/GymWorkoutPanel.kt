package com.example.feature.workout.gym

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ExerciseModel
import com.example.domain.model.TrackingType
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import java.util.Locale

@Composable
fun GymWorkoutPanel(
    exercise: ExerciseModel,
    setNumber: Int,
    totalSets: Int,
    targetRepsOrSec: Int,
    currentWeightKg: Double?,
    antiCheatStatus: AntiCheatSetStatus,
    gpsStatus: GymLocationVerificationStatus,
    heartRateStatus: HeartRateVerificationResult,
    onAdjustWeight: (deltaKg: Double) -> Unit,
    onCompleteSet: () -> Unit,
    onSwapExercise: () -> Unit,
    onPauseOrDiscomfort: () -> Unit,
    onRequestLocationVerification: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val increment = (exercise.weightIncrementKg ?: 2.5).let { if (it > 0.0) it else 2.5 }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Sello de Privacidad Total (Cero Cámara en Gimnasio)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = VoltNeonGreenTint,
            border = BorderStroke(1.dp, VoltNeonGreen.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = VoltNeonGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Privacidad Total en Gimnasio · Cámara desactivada",
                    style = MaterialTheme.typography.labelMedium,
                    color = VoltPureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Tarjeta de Serie y Ajuste Rápido de Peso
        EnWanCard(
            borderColor = VoltYellow.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "SERIE $setNumber DE $totalSets",
                    style = MaterialTheme.typography.labelMedium,
                    color = VoltYellow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (exercise.trackingType == TrackingType.REPS) {
                        "Meta: $targetRepsOrSec reps"
                    } else {
                        "Meta: ${targetRepsOrSec}s"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = VoltPureWhite
                )
            }

            if (currentWeightKg != null && currentWeightKg > 0.0) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "CARGA SUGERIDA (AJUSTABLE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltSecondaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { onAdjustWeight(-increment) },
                        modifier = Modifier.testTag("gym_weight_minus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Bajar carga $increment kg",
                            tint = VoltYellow
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "%.1f kg", currentWeightKg),
                        style = EnWanMetricTextStyle.copy(fontSize = 34.sp),
                        color = VoltYellow
                    )

                    IconButton(
                        onClick = { onAdjustWeight(increment) },
                        modifier = Modifier.testTag("gym_weight_plus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Subir carga $increment kg",
                            tint = VoltYellow
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Temporizador Anti-Trampa en tiempo real
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (antiCheatStatus.isUnlocked) {
                        "Tiempo válido cumplido (${antiCheatStatus.elapsedSeconds}s)"
                    } else {
                        "Ejecuta la serie · desbloqueo en ${antiCheatStatus.remainingSeconds}s"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (antiCheatStatus.isUnlocked) VoltNeonGreen else VoltSecondaryText
                )
                Text(
                    text = "${antiCheatStatus.elapsedSeconds}s / ${antiCheatStatus.minimumRequiredSeconds}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (antiCheatStatus.isUnlocked) VoltNeonGreen else VoltYellow
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { antiCheatStatus.progress },
                color = if (antiCheatStatus.isUnlocked) VoltNeonGreen else VoltYellow,
                trackColor = VoltGraphite,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(16.dp))

            EnWanPrimaryButton(
                text = if (antiCheatStatus.isUnlocked) {
                    "Serie Completada ✓"
                } else {
                    "Completar serie (${antiCheatStatus.remainingSeconds}s)"
                },
                leadingIcon = if (antiCheatStatus.isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                enabled = antiCheatStatus.isUnlocked,
                onClick = onCompleteSet,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gym_complete_set_button")
            )
        }

        // Capas de Verificación GPS (1.5x) & Health Connect HR (2.0x)
        EnWanCard(
            borderColor = VoltBorder,
            contentPadding = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "VERIFICACIÓN DE ESFUERZO Y MULTIPLICADORES",
                style = MaterialTheme.typography.labelSmall,
                color = VoltSecondaryText
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (gpsStatus.gpsVerified) VoltNeonGreenTint else VoltYellowTint.copy(alpha = 0.25f),
                onClick = onRequestLocationVerification,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gym_gps_verify_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Verificar GPS del gimnasio",
                        tint = if (gpsStatus.gpsVerified) VoltNeonGreen else VoltYellow,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = gpsStatus.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltPureWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (heartRateStatus.isSupportedOnDevice || heartRateStatus.averageBpm != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (heartRateStatus.heartRateVerified) VoltNeonGreenTint else VoltGraphite,
                    onClick = onRequestHealthConnect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gym_hr_verify_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Conectar Health Connect",
                            tint = if (heartRateStatus.heartRateVerified) VoltNeonGreen else VoltYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = heartRateStatus.statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltPureWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Botones Swap + Pausa por molestia
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnWanSecondaryButton(
                text = "Cambiar máquina",
                leadingIcon = Icons.Rounded.SwapHoriz,
                onClick = onSwapExercise,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gym_swap_button")
            )
            EnWanSecondaryButton(
                text = "Pausa / Molestia",
                leadingIcon = Icons.Rounded.Pause,
                onClick = onPauseOrDiscomfort,
                modifier = Modifier
                    .weight(1f)
                    .testTag("gym_pause_button")
            )
        }
    }
}
