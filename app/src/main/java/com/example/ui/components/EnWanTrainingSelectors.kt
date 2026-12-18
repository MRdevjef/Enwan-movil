package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.math.SportsScienceCalculator
import com.example.domain.model.CoachPersonality
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrainingEnvironment
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltAmber
import com.example.ui.theme.VoltAmberTint
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltElectricRedTint
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltNeonGreenTint
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import kotlin.math.roundToInt

@Composable
fun EnvironmentSelectorSection(
    environment: TrainingEnvironment,
    homeEquipment: Set<HomeEquipmentItem>,
    gymLatitudeInput: String,
    gymLongitudeInput: String,
    isFetchingLocation: Boolean,
    locationStatusMessage: String?,
    onEnvironmentSelect: (TrainingEnvironment) -> Unit,
    onEquipmentToggle: (HomeEquipmentItem) -> Unit,
    onGymLatitudeChange: (String) -> Unit,
    onGymLongitudeChange: (String) -> Unit,
    onRequestCaptureGps: () -> Unit,
    onPermissionDenied: () -> Unit,
    onSkipGymLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            onRequestCaptureGps()
        } else {
            onPermissionDenied()
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        EnWanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "¿Dónde entrenas principalmente?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Podrás cambiar entre Casa y Gimnasio cuando quieras directo desde el Home.",
                style = MaterialTheme.typography.bodySmall,
                color = VoltYellow
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TrainingEnvironment.entries.forEach { env ->
                    val selected = env == environment
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) VoltYellowTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onEnvironmentSelect(env) }
                            .testTag("env_option_${env.key.lowercase()}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = if (env == TrainingEnvironment.CASA) Icons.Rounded.Home else Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = env.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) VoltYellow else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = env.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (environment == TrainingEnvironment.CASA) {
            EnWanCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Equipo disponible en casa",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Selecciona todo lo que tengas a la mano para adaptar pesos y variantes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeEquipmentItem.entries.forEach { item ->
                        val checked = item.isAlwaysActive || homeEquipment.contains(item)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) VoltYellowTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (checked) VoltYellow.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !item.isAlwaysActive) { onEquipmentToggle(item) }
                                .testTag("equipment_item_${item.key.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        item.isAlwaysActive -> Icons.Rounded.Lock
                                        checked -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (checked) VoltYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.isAlwaysActive) {
                                    Text(
                                        text = "BASE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoltYellow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val hasCoords = gymLatitudeInput.isNotBlank() && gymLongitudeInput.isNotBlank()
            EnWanCard(
                borderColor = if (hasCoords) VoltNeonGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = if (hasCoords) VoltNeonGreen else VoltYellow,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ubicación de tu gimnasio (Geocerca 80 m)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Guarda las coordenadas GPS para activar recordatorios inteligentes al llegar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GymGeofenceRadarBanner(
                    hasCoordinates = hasCoords,
                    latText = gymLatitudeInput,
                    lngText = gymLongitudeInput
                )

                Spacer(modifier = Modifier.height(12.dp))

                EnWanSecondaryButton(
                    text = if (isFetchingLocation) "Ubicando GPS..." else "Usar mi ubicación GPS actual",
                    leadingIcon = Icons.Rounded.MyLocation,
                    enabled = !isFetchingLocation,
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            onRequestCaptureGps()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("capture_gym_gps_button")
                )

                if (isFetchingLocation) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = VoltYellow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Buscando señal satelital...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EnWanTextField(
                        value = gymLatitudeInput,
                        onValueChange = onGymLatitudeChange,
                        label = "Latitud",
                        placeholder = "19.43260",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gym_lat_input")
                    )
                    EnWanTextField(
                        value = gymLongitudeInput,
                        onValueChange = onGymLongitudeChange,
                        label = "Longitud",
                        placeholder = "-99.13320",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gym_lng_input")
                    )
                }

                locationStatusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasCoords) VoltNeonGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onSkipGymLocation,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                        .testTag("skip_gym_gps_button")
                ) {
                    Text(
                        text = "Configurar después",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GymGeofenceRadarBanner(
    hasCoordinates: Boolean,
    latText: String,
    lngText: String
) {
    val ringColor = if (hasCoordinates) VoltNeonGreen else VoltYellow
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VoltCarbonBlack,
        border = BorderStroke(1.dp, ringColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Canvas(modifier = Modifier.size(60.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension * 0.45f
                val innerRadius = size.minDimension * 0.25f

                drawCircle(
                    color = ringColor.copy(alpha = 0.14f),
                    radius = outerRadius,
                    center = center
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.65f),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(
                        width = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.35f),
                    radius = innerRadius,
                    center = center,
                    style = Stroke(width = 2f)
                )
                drawCircle(
                    color = ringColor,
                    radius = 7f,
                    center = center
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasCoordinates) "Geocerca lista · Radio 80 m" else "Radio de detección: 80 m",
                    style = MaterialTheme.typography.labelLarge,
                    color = ringColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (hasCoordinates) {
                        "Lat $latText · Lng $lngText"
                    } else {
                        "Captura tu ubicación cuando estés en tu gimnasio o ingrésala abajo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SessionScheduleSelectorCard(
    sessionDurationMinutes: Int,
    weeklyTargetDays: Int,
    onDurationSelect: (Int) -> Unit,
    onWeeklyDaysSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val durations = listOf(20, 30, 45, 60)
    val daysOptions = listOf(3, 4, 5, 6)

    EnWanCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = VoltYellow,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Tiempo y frecuencia semanal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Minutos disponibles por entrenamiento",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            durations.forEach { mins ->
                val selected = mins == sessionDurationMinutes
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) VoltYellow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onDurationSelect(mins) }
                        .testTag("duration_option_${mins}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) VoltCarbonBlack else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Días de entrenamiento por semana",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            daysOptions.forEach { days ->
                val selected = days == weeklyTargetDays
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) VoltYellow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) VoltYellow else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onWeeklyDaysSelect(days) }
                        .testTag("days_option_${days}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$days días",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) VoltCarbonBlack else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoachPersonalityAndExigencySection(
    selectedPersonality: CoachPersonality,
    exigencyLevel: Int,
    onPersonalitySelect: (CoachPersonality) -> Unit,
    onExigencyLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tierInfo = SportsScienceCalculator.describeExigency(exigencyLevel)
    val isSarge = selectedPersonality.isSargeMode
    val activeAccent by animateColorAsState(
        targetValue = if (isSarge) VoltElectricRed else VoltYellow,
        animationSpec = tween(260),
        label = "coachAccent"
    )
    val sliderAccent = when {
        isSarge || exigencyLevel >= 8 -> VoltElectricRed
        exigencyLevel <= 3 -> VoltNeonGreen
        else -> VoltYellow
    }
    val sliderTint = when {
        isSarge || exigencyLevel >= 8 -> VoltElectricRedTint
        exigencyLevel <= 3 -> VoltNeonGreenTint
        else -> VoltAmberTint
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        EnWanCard(
            borderColor = activeAccent.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Personalidad de tu entrenador",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Define el tono de tus mensajes, descansos y alarmas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CoachPersonality.entries.forEach { personality ->
                    val selected = personality == selectedPersonality
                    val cardAccent = if (personality.isSargeMode) VoltElectricRed else VoltYellow
                    val cardBg = when {
                        selected && personality.isSargeMode -> VoltElectricRedTint
                        selected -> VoltYellowTint
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) cardAccent else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPersonalitySelect(personality) }
                            .testTag("coach_personality_${personality.key.lowercase()}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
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
                                    Text(
                                        text = personality.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) cardAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (personality.isSargeMode) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = VoltElectricRedTint,
                                            border = BorderStroke(1.dp, VoltElectricRed.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "SIN EXCUSAS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VoltElectricRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = personality.shortTone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = personality.sampleQuote,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        EnWanCard(
            borderColor = sliderAccent.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nivel de exigencia y alarma",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Del 1 (suave) al 10 (implacable)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = sliderTint,
                    border = BorderStroke(1.dp, sliderAccent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "$exigencyLevel / 10",
                        style = EnWanMetricTextStyle,
                        color = sliderAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = exigencyLevel.toFloat(),
                onValueChange = { onExigencyLevelChange(it.roundToInt()) },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = sliderAccent,
                    activeTrackColor = sliderAccent,
                    activeTickColor = VoltCarbonBlack,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveTickColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coach_exigency_slider")
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("1–3 Suave", style = MaterialTheme.typography.labelSmall, color = VoltNeonGreen)
                Text("4–7 Media", style = MaterialTheme.typography.labelSmall, color = VoltAmber)
                Text("8–10 Máxima", style = MaterialTheme.typography.labelSmall, color = VoltElectricRed)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sliderTint,
                border = BorderStroke(1.dp, sliderAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = tierInfo.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = sliderAccent
                    )
                    Text(
                        text = tierInfo.behaviorSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Puedes cambiar tu entrenador y exigencia cualquier día desde tu perfil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
