package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.domain.gamification.PercanceReason
import com.example.domain.model.CoachPersonality
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.components.SyncStatusChip
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltCyan
import com.example.ui.theme.VoltCyanTint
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uid: String,
    onOpenCoachSettings: () -> Unit,
    onOpenAlarmConfig: () -> Unit,
    onStartWorkout: (rescueMode: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showShieldDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        viewModel.bindUser(uid)
    }

    val activeEnv = TrainingEnvironment.fromKey(state.profile?.environment)
    val activeCoach = CoachPersonality.fromKey(state.profile?.coachPersonality)
    val exigency = state.profile?.coachExigencyLevel ?: 5
    val shieldsCount = state.streak?.shieldsAvailable ?: 0
    val streakDays = state.streak?.currentStreakDays ?: 0
    val voltPoints = state.profile?.voltPoints ?: 0L

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(VoltCarbonBlack)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
        ) {
            // 1. Encabezado energético + Billetera Puntos Rayo + Racha + Escudos
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ENWAN · ALTO VOLTAJE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VoltYellow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "¡A darle, ${state.profile?.displayName ?: "Atleta"}!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VoltPureWhite
                        )
                    }
                    SyncStatusChip(
                        pendingCount = state.pendingSyncCount,
                        isOnline = state.isOnline
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Billetera Puntos Rayo
                    HeaderMetricPill(
                        icon = Icons.Rounded.Bolt,
                        value = "$voltPoints ⚡",
                        label = "Puntos Rayo",
                        tint = VoltYellow,
                        bg = VoltYellowTint,
                        onClick = {},
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("home_volt_wallet_pill")
                    )
                    // Racha actual
                    HeaderMetricPill(
                        icon = Icons.Rounded.LocalFireDepartment,
                        value = "$streakDays d",
                        label = "Racha 🔥",
                        tint = if (streakDays > 0) VoltNeonGreen else VoltSecondaryText,
                        bg = if (streakDays > 0) VoltNeonGreenTint else VoltGraphite,
                        onClick = {},
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("home_streak_pill")
                    )
                    // Escudos disponibles (tocar abre diálogo de Escudo de Percance)
                    HeaderMetricPill(
                        icon = Icons.Rounded.Shield,
                        value = "$shieldsCount 🛡️",
                        label = "Escudos",
                        tint = VoltCyan,
                        bg = VoltCyanTint,
                        onClick = { showShieldDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_shields_pill")
                    )
                }
            }

            // 2. Switch rápido Casa / Gimnasio arriba
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TrainingEnvironment.entries.forEach { env ->
                        val selected = env == activeEnv
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) VoltYellow else VoltGraphite,
                            border = BorderStroke(1.5.dp, if (selected) VoltYellow else VoltBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.quickSwitchEnvironment(env) }
                                .testTag("home_quick_env_${env.key.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (env == TrainingEnvironment.CASA) Icons.Rounded.Home else Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = if (selected) VoltCarbonBlack else VoltPureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = env.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VoltCarbonBlack else VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Banner de estado temporal
            item {
                AnimatedVisibility(visible = state.statusBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VoltNeonGreenTint,
                        border = BorderStroke(1.dp, VoltNeonGreen.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        ) {
                            Text(
                                text = state.statusBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = VoltPureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::dismissBanner) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar aviso",
                                    tint = VoltSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Tarjeta protagonista: "Entrenamiento de hoy"
            item {
                val plan = state.todayPlan
                val durationMin = plan?.totalMinutes ?: state.profile?.sessionDurationMinutes ?: 45
                val splitTitle = plan?.dayTitle ?: "Entrenamiento Alto Voltaje"
                val muscles = plan?.targetMuscles.orEmpty()

                EnWanCard(
                    borderColor = VoltYellow.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ENTRENAMIENTO DE HOY",
                            style = MaterialTheme.typography.labelMedium,
                            color = VoltYellow,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VoltYellowTint
                        ) {
                            Text(
                                text = "$durationMin min · ~${state.todayEstimatedKcal} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltYellow,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = splitTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VoltPureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )

                    if (muscles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            muscles.forEach { muscle ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VoltCarbonBlack,
                                    border = BorderStroke(1.dp, VoltBorder)
                                ) {
                                    Text(
                                        text = muscle.displayNameEs,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoltSecondaryText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    EnWanPrimaryButton(
                        text = "EMPEZAR AHORA",
                        leadingIcon = Icons.Rounded.PlayArrow,
                        onClick = { onStartWorkout(false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_workout_button")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    EnWanSecondaryButton(
                        text = "Hoy solo tengo 10 min",
                        leadingIcon = Icons.Rounded.Timer,
                        onClick = { onStartWorkout(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_rescue_10_button")
                    )
                }
            }

            // 4. Acceso rápido a Alarma motivacional y Entrenador
            item {
                val activeAlarmsCount = state.alarms.count { it.enabled }
                val nextAlarm = state.alarms.firstOrNull { it.enabled }
                val coachAccent = if (activeCoach.isSargeMode) VoltElectricRed else VoltYellow
                val coachBg = if (activeCoach.isSargeMode) VoltElectricRedTint else VoltYellowTint

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EnWanCard(
                        contentPadding = 14.dp,
                        borderColor = VoltBorder,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenAlarmConfig)
                            .testTag("home_quick_alarm_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(VoltYellowTint, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = "Alarma motivacional",
                                    tint = VoltYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Alarma",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (nextAlarm != null) {
                                        String.format(Locale.US, "%02d:%02d (%d act.)", nextAlarm.hour, nextAlarm.minute, activeAlarmsCount)
                                    } else {
                                        "Sin configurar"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VoltSecondaryText
                                )
                            }
                        }
                    }

                    EnWanCard(
                        contentPadding = 14.dp,
                        borderColor = coachAccent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenCoachSettings)
                            .testTag("home_quick_coach_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(coachBg, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = "Modo de entrenador",
                                    tint = coachAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = activeCoach.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Exigencia $exigency/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = coachAccent
                                )
                            }
                        }
                    }
                }
            }

            // 5. Tarjeta destacada: "Nutrición EnWan — Próximamente" (100% fija, sin IA)
            item {
                val goal = TrainingGoal.fromKey(state.profile?.goal)
                val onWaitlist = state.profile?.nutritionWaitlist == true

                EnWanCard(
                    borderColor = VoltNeonGreen.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = VoltNeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Nutrición EnWan — Próximamente",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Guía práctica para ${goal.label.lowercase()}:",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltNeonGreen
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    state.nutritionTips.forEach { tip ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoltCarbonBlack,
                            border = BorderStroke(1.dp, VoltBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Text(
                                    text = "• ${tip.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tip.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoltSecondaryText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoltYellowTint,
                        border = BorderStroke(1.dp, VoltYellow.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "Planes nutricionales personalizados — Próximamente en EnWan",
                                style = MaterialTheme.typography.titleSmall,
                                color = VoltYellow,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (onWaitlist) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = VoltNeonGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "¡Ya tienes acceso anticipado reservado!",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VoltNeonGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                EnWanPrimaryButton(
                                    text = "Quiero acceso anticipado",
                                    isLoading = state.isJoiningWaitlist,
                                    onClick = viewModel::joinNutritionWaitlist,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_nutrition_waitlist_button")
                                )
                            }
                        }
                    }
                }
            }

            // 6. Últimas sesiones recientes
            if (state.recentWorkouts.isNotEmpty()) {
                item {
                    Text(
                        text = "Últimas sesiones",
                        style = MaterialTheme.typography.titleMedium,
                        color = VoltPureWhite
                    )
                }
                items(state.recentWorkouts, key = { it.sessionId }) { workout ->
                    CompactWorkoutRow(workout = workout)
                }
            }
        }
    }

    if (showShieldDialog) {
        PercanceShieldDialog(
            shieldsAvailable = shieldsCount,
            onDismiss = { showShieldDialog = false },
            onConfirmReason = { reason ->
                showShieldDialog = false
                viewModel.activatePercanceShield(reason)
            }
        )
    }
}

@Composable
private fun HeaderMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    style = EnWanMetricTextStyle.copy(fontSize = 15.sp, lineHeight = 18.sp),
                    color = tint,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VoltSecondaryText
            )
        }
    }
}

@Composable
private fun CompactWorkoutRow(workout: WorkoutSessionEntity) {
    EnWanCard(
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workout.routineTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = VoltPureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${workout.durationMinutes} min · ${workout.caloriesBurnedKcal.toInt()} kcal · ${workout.completedSets} series",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText
                )
            }
            Text(
                text = "+${workout.voltPointsEarned} ⚡",
                style = MaterialTheme.typography.labelLarge,
                color = VoltYellow,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PercanceShieldDialog(
    shieldsAvailable: Int,
    onDismiss: () -> Unit,
    onConfirmReason: (PercanceReason) -> Unit
) {
    var selectedReason by remember { mutableStateOf(PercanceReason.IMPREVISTO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoltGraphite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = VoltCyan)
                Text("Escudo de Percance ($shieldsAvailable)", color = VoltPureWhite)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Recibes 2 escudos gratis el día 1 de cada mes. Congela tu racha 24h sin volver a 0 y marca el día en azul en tu calendario.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText
                )
                if (shieldsAvailable <= 0) {
                    Text(
                        text = "No tienes escudos disponibles este mes. ¡Completa 7 días seguidos o espera al día 1!",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltElectricRed
                    )
                } else {
                    PercanceReason.entries.forEach { reason ->
                        val selected = selectedReason == reason
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VoltCyanTint else VoltCarbonBlack,
                            border = BorderStroke(1.dp, if (selected) VoltCyan else VoltBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedReason = reason }
                                .testTag("shield_reason_${reason.key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = reason.labelEs,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) VoltCyan else VoltPureWhite
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (shieldsAvailable > 0) {
                TextButton(
                    onClick = { onConfirmReason(selectedReason) },
                    modifier = Modifier.testTag("confirm_activate_shield_button")
                ) {
                    Text("Activar Escudo", color = VoltCyan, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = VoltSecondaryText)
            }
        }
    )
}
