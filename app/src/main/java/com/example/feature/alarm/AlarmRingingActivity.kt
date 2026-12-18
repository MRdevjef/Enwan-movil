package com.example.feature.alarm

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.data.local.entity.CustomAlarmEntity
import com.example.data.repository.SyncRepository
import com.example.domain.model.CoachPersonality
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.EnWanTheme
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltElectricRedTint
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class AlarmRingingActivity : ComponentActivity() {

    @Inject
    lateinit var syncRepository: SyncRepository

    @Inject
    lateinit var alarmAudioManager: AlarmAudioManager

    @Inject
    lateinit var alarmScheduler: ExactAlarmScheduler

    @Inject
    lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenPresentation()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val alarmId = intent.getStringExtra(ExactAlarmScheduler.EXTRA_ALARM_ID) ?: "preview"
        val snoozeCount = intent.getIntExtra(ExactAlarmScheduler.EXTRA_SNOOZE_COUNT, 0)

        setContent {
            EnWanTheme {
                AlarmRingingRoute(
                    alarmId = alarmId,
                    snoozeCount = snoozeCount,
                    syncRepository = syncRepository,
                    alarmAudioManager = alarmAudioManager,
                    firebaseAuth = firebaseAuth,
                    onStartWorkout = { mode ->
                        dismissAlarmNotification(alarmId)
                        alarmAudioManager.stopAlarmLoop()
                        startMainWorkout(mode)
                    },
                    onSnooze = { minutes ->
                        dismissAlarmNotification(alarmId)
                        alarmAudioManager.stopAlarmLoop()
                        alarmScheduler.scheduleSnooze(alarmId, minutes, snoozeCount + 1)
                        finish()
                    },
                    onShieldActivated = {
                        dismissAlarmNotification(alarmId)
                        alarmAudioManager.stopAlarmLoop()
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        alarmAudioManager.stopAlarmLoop()
        super.onDestroy()
    }

    private fun enableLockScreenPresentation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            runCatching { keyguard?.requestDismissKeyguard(this, null) }
        }
    }

    private fun dismissAlarmNotification(alarmId: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(alarmId.hashCode())
    }

    private fun startMainWorkout(mode: String) {
        val launch = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_START_WORKOUT_MODE, mode)
        }
        startActivity(launch)
        finish()
    }
}

@Composable
private fun AlarmRingingRoute(
    alarmId: String,
    snoozeCount: Int,
    syncRepository: SyncRepository,
    alarmAudioManager: AlarmAudioManager,
    firebaseAuth: FirebaseAuth,
    onStartWorkout: (String) -> Unit,
    onSnooze: (Int) -> Unit,
    onShieldActivated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val uid = firebaseAuth.currentUser?.uid.orEmpty()
    var alarm by remember { mutableStateOf<CustomAlarmEntity?>(null) }
    var personality by remember { mutableStateOf(CoachPersonality.EQUILIBRADO) }
    var exigency by remember { mutableIntStateOf(6) }
    var shieldsAvailable by remember { mutableIntStateOf(0) }
    var shieldFeedback by remember { mutableStateOf<String?>(null) }
    var audioStarted by remember { mutableStateOf(false) }

    LaunchedEffect(alarmId, uid) {
        val loadedAlarm = syncRepository.getAlarmOnce(alarmId)
        alarm = loadedAlarm
        if (uid.isNotBlank()) {
            val profile = syncRepository.observeProfile(uid).firstOrNull()
            if (profile != null) {
                personality = CoachPersonality.fromKey(profile.coachPersonality)
                exigency = profile.coachExigencyLevel.coerceIn(1, 10)
            }
            val streak = syncRepository.observeStreak(uid).firstOrNull()
            shieldsAvailable = streak?.shieldsAvailable ?: 0
        }
        if (loadedAlarm?.sergeantModeEnabled == true) {
            personality = CoachPersonality.MODO_SARGENTO
            exigency = maxOf(exigency, 8)
        }
        if (!audioStarted) {
            audioStarted = true
            alarmAudioManager.playAlarmLoop(
                audioSourceType = loadedAlarm?.audioSourceType ?: "SYSTEM",
                audioUriOrPath = loadedAlarm?.audioUriOrPath,
                intenseVibration = personality.isSargeMode || exigency >= 7
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { alarmAudioManager.stopAlarmLoop() }
    }

    val isSarge = personality.isSargeMode
    val accent = if (isSarge) VoltElectricRed else VoltYellow
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSarge) 620 else 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val headline = when (personality) {
        CoachPersonality.MODO_SARGENTO -> "¡ARRIBA! Dijiste que hoy no fallabas"
        CoachPersonality.RETADOR -> "Tu récord de hoy no se va a romper solo"
        CoachPersonality.EQUILIBRADO -> "Es tu momento. Arranca con buena técnica"
        CoachPersonality.AMIGABLE -> "¡Buenos días! Un paso hoy vale oro para tu cuerpo"
    }

    val timeLabel = alarm?.let {
        String.format(Locale.US, "%02d:%02d", it.hour, it.minute)
    } ?: "HORA"

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        VoltCarbonBlack,
                        if (isSarge) VoltElectricRed.copy(alpha = 0.20f) else VoltYellow.copy(alpha = 0.14f),
                        VoltCarbonBlack
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
        ) {
            // Top badge
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSarge) VoltElectricRedTint else VoltYellowTint,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${personality.label.uppercase()} · EXIGENCIA $exigency/10",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Pulsing Core
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(156.dp)
                        .scale(pulseScale)
                        .background(accent.copy(alpha = 0.14f), CircleShape)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(116.dp)
                            .background(VoltGraphite, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Alarma activa",
                            tint = accent,
                            modifier = Modifier.size(62.dp)
                        )
                    }
                }

                Text(
                    text = timeLabel,
                    style = EnWanMetricTextStyle.copy(fontSize = 48.sp, lineHeight = 52.sp),
                    color = VoltPureWhite
                )

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = alarm?.label ?: "Entrenamiento EnWan",
                    style = MaterialTheme.typography.bodyLarge,
                    color = VoltSecondaryText,
                    textAlign = TextAlign.Center
                )

                shieldFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltNeonGreen,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Controls driven by exigency level 1..10
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when {
                    exigency <= 3 -> {
                        EnWanPrimaryButton(
                            text = "Empezar entrenamiento",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            onClick = { onStartWorkout(MainActivity.MODE_NORMAL_WORKOUT) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_start_button")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            EnWanSecondaryButton(
                                text = "Posponer 10 min",
                                leadingIcon = Icons.Rounded.Snooze,
                                onClick = { onSnooze(10) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alarm_snooze_10_button")
                            )
                            EnWanSecondaryButton(
                                text = "Solo tengo 10 min",
                                leadingIcon = Icons.Rounded.Timer,
                                onClick = { onStartWorkout(MainActivity.MODE_RESCUE_10) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alarm_rescue_10_button")
                            )
                        }
                    }

                    exigency <= 7 -> {
                        EnWanPrimaryButton(
                            text = "Empezar entrenamiento",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            onClick = { onStartWorkout(MainActivity.MODE_NORMAL_WORKOUT) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_start_button")
                        )
                        val remainingSnoozes = (2 - snoozeCount).coerceAtLeast(0)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (remainingSnoozes > 0) {
                                EnWanSecondaryButton(
                                    text = "Posponer 5m ($remainingSnoozes)",
                                    leadingIcon = Icons.Rounded.Snooze,
                                    onClick = { onSnooze(5) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("alarm_snooze_5_button")
                                )
                            }
                            EnWanSecondaryButton(
                                text = "Solo tengo 10 min",
                                leadingIcon = Icons.Rounded.Timer,
                                onClick = { onStartWorkout(MainActivity.MODE_RESCUE_10) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("alarm_rescue_10_button")
                            )
                        }
                    }

                    else -> {
                        // Exigency 8..10: Long press required, no easy dismiss
                        LongPressHoldToStartButton(
                            isSarge = isSarge,
                            onCompleted = { onStartWorkout(MainActivity.MODE_NORMAL_WORKOUT) }
                        )

                        EnWanSecondaryButton(
                            text = "Solo tengo 10 min (Rescate)",
                            leadingIcon = Icons.Rounded.Timer,
                            onClick = { onStartWorkout(MainActivity.MODE_RESCUE_10) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_rescue_10_button")
                        )

                        EnWanSecondaryButton(
                            text = if (shieldsAvailable > 0) {
                                "Activar Escudo de Percance ($shieldsAvailable disp.)"
                            } else {
                                "Sin Escudos de Percance hoy"
                            },
                            enabled = shieldsAvailable > 0 && uid.isNotBlank(),
                            leadingIcon = Icons.Rounded.Shield,
                            onClick = {
                                scope.launch {
                                    syncRepository.activatePercanceShield(uid).fold(
                                        onSuccess = {
                                            shieldFeedback = "Escudo activado. Tu racha está protegida hoy."
                                            delay(700L)
                                            onShieldActivated()
                                        },
                                        onFailure = { err ->
                                            shieldFeedback = err.message
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_shield_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LongPressHoldToStartButton(
    isSarge: Boolean,
    onCompleted: () -> Unit
) {
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val steps = 44
            for (i in 1..steps) {
                if (!isHolding) break
                progress = i / steps.toFloat()
                delay(50L) // ~2.2 seconds hold
            }
            if (isHolding && progress >= 0.99f) {
                onCompleted()
            }
        } else {
            progress = 0f
        }
    }

    val barColor = if (isSarge) VoltElectricRed else VoltYellow
    val textColor = if (isSarge) VoltPureWhite else VoltCarbonBlack

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = barColor,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    waitForUpOrCancellation()
                    isHolding = false
                }
            }
            .testTag("alarm_long_press_start_button")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isHolding) "Sostén firme... ${(progress * 100).toInt()}%" else "Mantén presionado para empezar",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (isHolding) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = textColor,
                    trackColor = textColor.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
