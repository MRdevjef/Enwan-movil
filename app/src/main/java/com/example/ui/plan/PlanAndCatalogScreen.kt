package com.example.ui.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.PlannedExerciseSet
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.MuscleGroup
import com.example.domain.model.TrackingType
import com.example.ui.animation.ExerciseKeyframesRegistry
import com.example.ui.animation.ExerciseVectorRig
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanTextField
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import java.util.Locale

@Composable
fun PlanAndCatalogScreen(
    uid: String,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlanCatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeSegment by remember { mutableIntStateOf(0) } // 0 = Plan Semanal, 1 = Catálogo (120)
    var previewExercise by remember { mutableStateOf<ExerciseModel?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
        ) {
            item {
                Column {
                    Text(
                        text = "PLANIFICACIÓN Y BIBLIOTECA",
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tu Plan & Catálogo (${state.fullCatalog.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VoltPureWhite
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Selector Plan Semanal / Catálogo
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("Plan Semanal", "Catálogo (${state.fullCatalog.size})").forEachIndexed { idx, label ->
                        val selected = activeSegment == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) VoltYellow else VoltGraphite,
                            border = BorderStroke(1.dp, if (selected) VoltYellow else VoltBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeSegment = idx }
                                .testTag("plan_tab_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VoltCarbonBlack else VoltPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (activeSegment == 0) {
                val plan = state.weeklyPlan
                if (plan != null) {
                    item {
                        EnWanCard(
                            borderColor = VoltYellow.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Split Científico: ${plan.splitType.displayNameEs}",
                                style = MaterialTheme.typography.titleMedium,
                                color = VoltYellow,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plan.rationaleEs,
                                style = MaterialTheme.typography.bodySmall,
                                color = VoltSecondaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            EnWanPrimaryButton(
                                text = "Entrenar hoy",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                onClick = onStartWorkout,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("plan_start_workout_button")
                            )
                        }
                    }

                    // Selector de días
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            plan.trainingDays.forEachIndexed { idx, day ->
                                val selected = idx == state.selectedDayIndex
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) VoltYellowTint else VoltGraphite,
                                    border = BorderStroke(1.dp, if (selected) VoltYellow else VoltBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectPlanDay(idx) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "Día ${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) VoltYellow else VoltPureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val selectedDay = plan.trainingDays.getOrNull(state.selectedDayIndex)
                    if (selectedDay != null) {
                        item {
                            Text(
                                text = "${selectedDay.dayTitle} · ${selectedDay.totalMinutes} min",
                                style = MaterialTheme.typography.titleLarge,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (selectedDay.warmup.isNotEmpty()) {
                            item { PhaseSectionHeader("Calentamiento (${selectedDay.warmupMinutes} min)") }
                            items(selectedDay.warmup, key = { "w_${it.exercise.id}" }) { set ->
                                PlannedExerciseRow(set = set, onClick = { previewExercise = set.exercise })
                            }
                        }

                        item { PhaseSectionHeader("Bloque Principal (${selectedDay.mainMinutes} min)") }
                        items(selectedDay.mainBlock, key = { "m_${it.exercise.id}" }) { set ->
                            PlannedExerciseRow(set = set, onClick = { previewExercise = set.exercise })
                        }

                        if (selectedDay.metabolicBlock.isNotEmpty()) {
                            item { PhaseSectionHeader("Final Metabólico (${selectedDay.metabolicMinutes} min)") }
                            items(selectedDay.metabolicBlock, key = { "met_${it.exercise.id}" }) { set ->
                                PlannedExerciseRow(set = set, onClick = { previewExercise = set.exercise })
                            }
                        }

                        if (selectedDay.cooldown.isNotEmpty()) {
                            item { PhaseSectionHeader("Enfriamiento (${selectedDay.cooldownMinutes} min)") }
                            items(selectedDay.cooldown, key = { "c_${it.exercise.id}" }) { set ->
                                PlannedExerciseRow(set = set, onClick = { previewExercise = set.exercise })
                            }
                        }
                    }
                }
            } else {
                // Catálogo completo (120 ejercicios)
                item {
                    EnWanTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        label = "Buscar ejercicio o músculo",
                        placeholder = "Ej. Press, Sentadilla, Pecho...",
                        leadingIcon = Icons.Rounded.Search,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Filtro Entorno
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val envs = listOf(null to "Todos", ExerciseEnvironment.HOME to "Casa (60)", ExerciseEnvironment.GYM to "Gimnasio (60)")
                        envs.forEach { (env, label) ->
                            val selected = state.environmentFilter == env
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) VoltYellowTint else VoltGraphite,
                                border = BorderStroke(1.dp, if (selected) VoltYellow else VoltBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectEnvironmentFilter(env) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) VoltYellow else VoltSecondaryText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Filtro Músculo horizontal
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChipPill(
                            label = "Todos",
                            selected = state.muscleFilter == null,
                            onClick = { viewModel.selectMuscleFilter(null) }
                        )
                        MuscleGroup.entries.forEach { muscle ->
                            FilterChipPill(
                                label = muscle.displayNameEs,
                                selected = state.muscleFilter == muscle,
                                onClick = {
                                    viewModel.selectMuscleFilter(
                                        if (state.muscleFilter == muscle) null else muscle
                                    )
                                }
                            )
                        }
                    }
                }

                items(state.filteredCatalog, key = { it.id }) { exercise ->
                    CatalogExerciseRow(
                        exercise = exercise,
                        onClick = { previewExercise = exercise }
                    )
                }
            }
        }
    }

    previewExercise?.let { exercise ->
        ExerciseVectorPreviewDialog(
            exercise = exercise,
            onDismiss = { previewExercise = null }
        )
    }
}

@Composable
private fun PhaseSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = VoltYellow,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun PlannedExerciseRow(
    set: PlannedExerciseSet,
    onClick: () -> Unit
) {
    val targetLabel = if (set.exercise.trackingType == TrackingType.REPS) {
        "${set.sets} x ${set.targetReps} reps"
    } else {
        "${set.sets} x ${set.targetDurationSec}s"
    }
    val weightLabel = set.suggestedWeightKg?.let {
        String.format(Locale.US, " · %.1f kg", it)
    }.orEmpty()

    EnWanCard(
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = set.exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = VoltPureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${set.exercise.muscleGroup.displayNameEs} · $targetLabel$weightLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = VoltYellowTint
            ) {
                Text(
                    text = "Ver técnica",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltYellow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogExerciseRow(
    exercise: ExerciseModel,
    onClick: () -> Unit
) {
    val envLabel = if (exercise.environment == ExerciseEnvironment.HOME) "Casa" else "Gimnasio"
    val envColor = if (exercise.environment == ExerciseEnvironment.HOME) VoltNeonGreen else VoltYellow
    val envTint = if (exercise.environment == ExerciseEnvironment.HOME) VoltNeonGreenTint else VoltYellowTint

    EnWanCard(
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = envColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = VoltPureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${exercise.muscleGroup.displayNameEs} · MET ${exercise.metValue} · Nivel ${exercise.difficulty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltSecondaryText
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = envTint
            ) {
                Text(
                    text = envLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = envColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) VoltYellow else VoltGraphite,
        border = BorderStroke(1.dp, if (selected) VoltYellow else VoltBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) VoltCarbonBlack else VoltPureWhite,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ExerciseVectorPreviewDialog(
    exercise: ExerciseModel,
    onDismiss: () -> Unit
) {
    val spec = remember(exercise.animationTemplateId) {
        ExerciseKeyframesRegistry.resolve(exercise.animationTemplateId)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoltGraphite,
        title = {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.titleMedium,
                color = VoltPureWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(VoltCarbonBlack)
                ) {
                    ExerciseVectorRig(
                        spec = spec,
                        muscleGroup = exercise.muscleGroup,
                        showPhaseBadge = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "${exercise.muscleGroup.displayNameEs} · ${exercise.movementPattern.displayNameEs} · MET ${exercise.metValue}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VoltYellow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = exercise.shortInstruction,
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = VoltYellow, fontWeight = FontWeight.Bold)
            }
        }
    )
}
