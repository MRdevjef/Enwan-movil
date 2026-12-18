package com.example.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BiologicalSex
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.TrainingGoal
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanTextField
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint

@Composable
internal fun DisclaimerStepContent(
    accepted: Boolean,
    onToggleAccepted: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EnWanCard(
            borderColor = VoltYellow.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = VoltYellow,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Tu seguridad va primero",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "EnWan diseña planes educativos basados en ciencia del entrenamiento y progresión matemática de cargas. No sustituye valoración, diagnóstico ni seguimiento médico.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "• Si presentas mareos, dolor agudo o lesiones previas, consulta a un profesional de la salud antes de entrenar.\n• Todos tus cálculos de peso y progresión corren 100% en tu dispositivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (accepted) VoltNeonGreenTint else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (accepted) 1.5.dp else 1.dp,
                color = if (accepted) VoltNeonGreen else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable { onToggleAccepted(!accepted) }
                .testTag("health_disclaimer_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = onToggleAccepted,
                    colors = CheckboxDefaults.colors(
                        checkedColor = VoltNeonGreen,
                        checkmarkColor = VoltCarbonBlack,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("health_disclaimer_checkbox")
                )
                Text(
                    text = "Confirmo que me encuentro en condiciones aptas para realizar actividad física y acepto este aviso.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun BiometricsStepContent(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onSexSelect: (BiologicalSex) -> Unit,
    onAgeChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onWeightChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EnWanCard(modifier = Modifier.fillMaxWidth()) {
            EnWanTextField(
                value = state.displayName,
                onValueChange = onNameChange,
                label = "Tu nombre o apodo deportivo",
                placeholder = "Ej. Alex Volt",
                modifier = Modifier.testTag("onboarding_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Sexo biológico",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Solo para calibrar fórmulas iniciales de cargas sugeridas y gasto calórico.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BiologicalSex.entries.forEach { sex ->
                    val selected = sex == state.biologicalSex
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) VoltYellowTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSexSelect(sex) }
                            .testTag("sex_option_${sex.key.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (sex == BiologicalSex.MASCULINO) Icons.Rounded.Male else Icons.Rounded.Female,
                                contentDescription = null,
                                tint = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = sex.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EnWanTextField(
                    value = state.ageInput,
                    onValueChange = onAgeChange,
                    label = "Edad",
                    placeholder = "26",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_age_input")
                )
                EnWanTextField(
                    value = state.heightInput,
                    onValueChange = onHeightChange,
                    label = "Talla (cm)",
                    placeholder = "175",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_height_input")
                )
                EnWanTextField(
                    value = state.weightInput,
                    onValueChange = onWeightChange,
                    label = "Peso (kg)",
                    placeholder = "72.0",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_weight_input")
                )
            }
        }

        val bmi = state.liveBmi
        EnWanCard(
            borderColor = if (bmi != null) VoltNeonGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorWeight,
                        contentDescription = null,
                        tint = VoltYellow,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "IMC EN TIEMPO REAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = bmi?.label ?: "Ingresa talla y peso",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (bmi != null) VoltNeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = bmi?.formattedBmi ?: "--.-",
                    style = EnWanMetricTextStyle,
                    color = VoltYellow,
                    modifier = Modifier.testTag("live_bmi_value")
                )
            }
            if (bmi != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bmi.friendlyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun GoalStepContent(
    selectedGoal: TrainingGoal,
    onGoalSelect: (TrainingGoal) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TrainingGoal.entries.forEach { goal ->
            val selected = goal == selectedGoal
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (selected) VoltYellowTint else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onGoalSelect(goal) }
                    .testTag("goal_option_${goal.key.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = goal.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = goal.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = goal.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExperienceStepContent(
    selectedExperience: ExperienceLevel,
    onExperienceSelect: (ExperienceLevel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExperienceLevel.entries.forEach { level ->
            val selected = level == selectedExperience
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (selected) VoltYellowTint else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 84.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onExperienceSelect(level) }
                    .testTag("exp_option_${level.key.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = level.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = level.timeRange,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = level.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun NutritionOptInMiniCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    EnWanCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Restaurant,
                contentDescription = null,
                tint = VoltNeonGreen,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Módulo de Nutrición (próximamente)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Avísame cuando el cálculo de macros esté activo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = VoltCarbonBlack,
                    checkedTrackColor = VoltNeonGreen
                ),
                modifier = Modifier.testTag("onboarding_nutrition_switch")
            )
        }
    }
}

@Composable
internal fun OnboardingHeaderRewardPill() {
    Surface(
        shape = RoundedCornerShape(50),
        color = VoltYellowTint,
        border = BorderStroke(1.dp, VoltYellow.copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = VoltYellow,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "+100 RAYO + 1 ESCUDO AL TERMINAR",
                style = MaterialTheme.typography.labelSmall,
                color = VoltYellow
            )
        }
    }
}
