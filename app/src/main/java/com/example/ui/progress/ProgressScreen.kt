package com.example.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.WeightLogEntity
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanTextField
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltCyan
import com.example.ui.theme.VoltCyanTint
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import java.util.Locale

@Composable
fun ProgressScreen(
    uid: String,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showWeightDialog by remember { mutableStateOf(false) }
    var selectedHeatmapCell by remember(state.heatmapCells) {
        mutableStateOf(state.heatmapCells.lastOrNull())
    }

    LaunchedEffect(uid) {
        viewModel.bindUser(uid)
    }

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
            item {
                Column {
                    Text(
                        text = "PROGRESO Y CIENCIA",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Evolución Física",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VoltPureWhite
                    )
                }
            }

            state.statusMessage?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoltNeonGreenTint,
                        border = BorderStroke(1.dp, VoltNeonGreen.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.dismissMessage() }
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

            // 1. Check-in de peso configurable (7 o 14 días) + Gráfica lineal
            item {
                EnWanCard(
                    borderColor = if (state.isWeightCheckInDue) VoltYellow else VoltBorder,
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
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = VoltYellow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Control de Peso",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1f kg", state.profile?.currentWeightKg ?: 0.0),
                            style = EnWanMetricTextStyle.copy(fontSize = 20.sp),
                            color = VoltYellow
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.isWeightCheckInDue) {
                            "Recordatorio activo: toca registrarte hoy (último hace ${state.daysSinceLastWeight} días)."
                        } else {
                            "Próximo pesaje sugerido en ${(state.checkInIntervalDays - state.daysSinceLastWeight).coerceAtLeast(1)} días."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isWeightCheckInDue) VoltYellow else VoltSecondaryText
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selector de recordatorio cada 7 o 14 días
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(7, 14).forEach { interval ->
                            val selected = state.checkInIntervalDays == interval
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) VoltYellowTint else VoltCarbonBlack,
                                border = BorderStroke(1.dp, if (selected) VoltYellow else VoltBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setWeightReminderInterval(interval) }
                                    .testTag("weight_interval_${interval}_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Cada $interval días",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) VoltYellow else VoltSecondaryText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    WeightEvolutionLineChart(
                        logs = state.weightLogsChronological,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    EnWanPrimaryButton(
                        text = "Registrar Pesaje",
                        leadingIcon = Icons.Rounded.MonitorWeight,
                        onClick = { showWeightDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("progress_log_weight_button")
                    )
                }
            }

            // 2. Proyección Matemática a 3 meses
            state.projection?.let { proj ->
                item {
                    EnWanCard(
                        borderColor = VoltYellow.copy(alpha = 0.45f),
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
                                text = "Proyección Matemática (3 meses)",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = proj.headlineText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VoltPureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = proj.detailText,
                            style = MaterialTheme.typography.bodySmall,
                            color = VoltSecondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VoltCarbonBlack,
                            border = BorderStroke(1.dp, VoltBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = proj.disclaimerText,
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltSecondaryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 3. Gasto Calórico MET (Semanal y por sesión)
            item {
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
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = VoltNeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Gasto Calórico MET (7 días)",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${state.weeklyKcalTotal.toInt()} kcal",
                            style = EnWanMetricTextStyle.copy(fontSize = 22.sp),
                            color = VoltNeonGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${state.weeklySessionsCount} sesión(es) recientes · Fórmula MET × peso (kg) × tiempo (h).",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText
                    )

                    if (state.recentSessions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        state.recentSessions.take(4).forEach { ws ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = ws.routineTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoltPureWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${ws.caloriesBurnedKcal.toInt()} kcal · ${ws.durationMinutes}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VoltNeonGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Calendario Heatmap tipo GitHub (84 días / 12 semanas)
            item {
                EnWanCard(
                    borderColor = VoltBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = VoltYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Mapa de Constancia (12 semanas)",
                            style = MaterialTheme.typography.titleMedium,
                            color = VoltPureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Grid: 12 columnas (semanas) x 7 filas (días)
                    val weeks = state.heatmapCells.chunked(7)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        weeks.forEach { weekCells ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                weekCells.forEach { cell ->
                                    val isSelected = selectedHeatmapCell?.epochDay == cell.epochDay
                                    val bgColor = when (cell.status) {
                                        HeatmapDayStatus.REST -> VoltCarbonBlack
                                        HeatmapDayStatus.SHIELD -> VoltCyan
                                        HeatmapDayStatus.RESCUE_10M -> VoltYellow.copy(alpha = 0.42f)
                                        HeatmapDayStatus.FULL_WORKOUT -> VoltYellow
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(bgColor)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 0.7.dp,
                                                color = if (isSelected) VoltPureWhite else VoltBorder,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .clickable { selectedHeatmapCell = cell }
                                    ) {
                                        if (cell.status == HeatmapDayStatus.SHIELD) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = "Escudo de Percance",
                                                tint = VoltCarbonBlack,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Leyenda
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HeatmapLegendItem(color = VoltCarbonBlack, label = "Descanso")
                        HeatmapLegendItem(color = VoltCyan, label = "Escudo 🛡️")
                        HeatmapLegendItem(color = VoltYellow.copy(alpha = 0.42f), label = "10m")
                        HeatmapLegendItem(color = VoltYellow, label = "Completa")
                    }

                    selectedHeatmapCell?.let { cell ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (cell.status == HeatmapDayStatus.SHIELD) VoltCyanTint else VoltCarbonBlack,
                            border = BorderStroke(1.dp, VoltBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = cell.formattedDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VoltYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = cell.detailLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoltPureWhite
                                )
                            }
                        }
                    }
                }
            }

            // 5. Billetera y Ledger de Puntos Rayo (listo para futuros canjes)
            item {
                EnWanCard(
                    borderColor = VoltYellow.copy(alpha = 0.35f),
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
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = VoltYellow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Historial Puntos Rayo",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${state.profile?.voltPoints ?: 0L} ⚡",
                            style = MaterialTheme.typography.titleMedium,
                            color = VoltYellow,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tus movimientos quedan auditados para futuros beneficios y canjes EnWan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText
                    )

                    if (state.voltLedger.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        state.voltLedger.take(5).forEach { entry ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VoltPureWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = entry.verificationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoltSecondaryText
                                    )
                                }
                                Text(
                                    text = "+${entry.deltaPoints} ⚡",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VoltYellow,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeightDialog) {
        ProgressWeightDialog(
            initialWeight = state.profile?.currentWeightKg ?: 72.0,
            onDismiss = { showWeightDialog = false },
            onConfirm = { weight, note ->
                viewModel.recordWeight(weight, note)
                showWeightDialog = false
            }
        )
    }
}

@Composable
private fun WeightEvolutionLineChart(
    logs: List<WeightLogEntity>,
    modifier: Modifier = Modifier
) {
    if (logs.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(VoltCarbonBlack)
                .border(1.dp, VoltBorder, RoundedCornerShape(14.dp))
        ) {
            Text(
                text = "Registra al menos 2 pesajes para trazar tu curva.",
                style = MaterialTheme.typography.bodySmall,
                color = VoltSecondaryText
            )
        }
        return
    }

    val points = logs.takeLast(14)
    val minW = (points.minOf { it.weightKg } - 1.0).toFloat()
    val maxW = (points.maxOf { it.weightKg } + 1.0).toFloat()
    val range = (maxW - minW).coerceAtLeast(1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(VoltCarbonBlack)
            .border(1.dp, VoltBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = String.format(Locale.US, "Mín %.1f kg", points.minOf { it.weightKg }),
                style = MaterialTheme.typography.labelSmall,
                color = VoltSecondaryText
            )
            Text(
                text = String.format(Locale.US, "Máx %.1f kg", points.maxOf { it.weightKg }),
                style = MaterialTheme.typography.labelSmall,
                color = VoltSecondaryText
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val w = size.width
            val h = size.height
            val pad = 8f

            val coords = points.mapIndexed { idx, entry ->
                val x = if (points.size == 1) w * 0.5f else {
                    pad + (idx.toFloat() / (points.size - 1).toFloat()) * (w - pad * 2f)
                }
                val normY = ((entry.weightKg.toFloat() - minW) / range).coerceIn(0f, 1f)
                val y = (h - pad) - normY * (h - pad * 2f)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(VoltYellow.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = VoltYellow,
                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = VoltCarbonBlack, radius = 8f, center = pt)
                drawCircle(color = VoltYellow, radius = 5f, center = pt)
            }
        }
    }
}

@Composable
private fun HeatmapLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
                .border(0.6.dp, VoltBorder, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VoltSecondaryText
        )
    }
}

@Composable
private fun ProgressWeightDialog(
    initialWeight: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, String?) -> Unit
) {
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialWeight)) }
    var noteText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoltGraphite,
        title = { Text("Registrar peso corporal", color = VoltPureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EnWanTextField(
                    value = weightText,
                    onValueChange = { weightText = it; error = null },
                    label = "Peso (kg)",
                    isError = error != null,
                    supportingText = error
                )
                EnWanTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(160) },
                    label = "Nota opcional",
                    placeholder = "Ej. En ayunas"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = weightText.replace(",", ".").toDoubleOrNull()
                if (parsed == null || parsed < 25.0 || parsed > 350.0) {
                    error = "Ingresa un peso válido (25 a 350 kg)"
                } else {
                    onConfirm(parsed, noteText.ifBlank { null })
                }
            }) {
                Text("Guardar", color = VoltYellow, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = VoltSecondaryText)
            }
        }
    )
}
