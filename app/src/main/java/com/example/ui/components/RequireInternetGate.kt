package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VoltAmber
import com.example.ui.theme.VoltAmberTint
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltElectricRed
import com.example.ui.theme.VoltElectricRedTint
import com.example.ui.theme.VoltYellow

@Composable
fun RequireInternetGate(
    isConnected: Boolean,
    isMidSetProtectionActive: Boolean,
    pendingSyncCount: Int,
    onRetryCheck: () -> Unit,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var wasConnected by remember { mutableStateOf(isConnected) }
    var retryPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(isConnected) {
        if (!wasConnected && isConnected) {
            onReconnect()
        }
        wasConnected = isConnected
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Mantenemos el contenido vivo durante la protección de serie en curso para no perder progreso local en Room
        if (isConnected || isMidSetProtectionActive) {
            content()
        }

        // Banner no bloqueante si cae la señal a mitad de una serie activa
        AnimatedVisibility(
            visible = !isConnected && isMidSetProtectionActive,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VoltAmberTint,
                border = BorderStroke(1.dp, VoltAmber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("midset_offline_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = VoltAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.connectivity_midset_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bloqueo firme pero amigable cuando no hay conexión fuera de una serie activa
        AnimatedVisibility(
            visible = !isConnected && !isMidSetProtectionActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VoltCarbonBlack,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                VoltCarbonBlack
                            )
                        )
                    )
                    .padding(24.dp)
                    .testTag("connectivity_blocking_gate")
            ) {
                EnWanCard(
                    borderColor = VoltElectricRed.copy(alpha = 0.55f),
                    contentPadding = 28.dp,
                    modifier = Modifier.widthIn(max = 460.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .background(VoltElectricRedTint, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = "Sin conexión a internet",
                                tint = VoltElectricRed,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = stringResource(R.string.connectivity_gate_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.connectivity_gate_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (pendingSyncCount > 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VoltAmberTint,
                                border = BorderStroke(1.dp, VoltAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = VoltYellow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Tienes $pendingSyncCount registro(s) guardados en tu dispositivo listos para sincronizar al reconectar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (retryPulse > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Seguimos sin señal detectada. Revisa tus datos o Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VoltElectricRed,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        EnWanPrimaryButton(
                            text = stringResource(R.string.connectivity_retry),
                            leadingIcon = Icons.Rounded.Refresh,
                            onClick = {
                                retryPulse++
                                onRetryCheck()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("retry_connectivity_button")
                        )
                    }
                }
            }
        }
    }
}
