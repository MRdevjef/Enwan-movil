package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.AuthScreen
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.RequireInternetGate
import com.example.ui.session.AppRootViewModel
import com.example.ui.session.OnboardingCheckState
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltYellow

@Composable
fun EnWanApp(
    pendingWorkoutMode: String? = null,
    onConsumePendingWorkoutMode: () -> Unit = {},
    rootViewModel: AppRootViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val currentUser by rootViewModel.currentUser.collectAsStateWithLifecycle()
    val isConnected by rootViewModel.isConnected.collectAsStateWithLifecycle()
    val midSetProtectionActive by rootViewModel.midSetProtectionActive.collectAsStateWithLifecycle()
    val pendingSyncCount by rootViewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val onboardingState by rootViewModel.onboardingState.collectAsStateWithLifecycle()

    RequireInternetGate(
        isConnected = isConnected,
        isMidSetProtectionActive = midSetProtectionActive,
        pendingSyncCount = pendingSyncCount,
        onRetryCheck = rootViewModel::refreshConnectivity,
        onReconnect = rootViewModel::onNetworkReconnected
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen()
        } else {
            key(user.uid) {
                LaunchedEffect(user.uid) {
                    rootViewModel.checkOnboardingForUser(user.uid)
                }

                when (val check = onboardingState) {
                    is OnboardingCheckState.Checking -> {
                        SyncLoadingScreen()
                    }

                    is OnboardingCheckState.Error -> {
                        OnboardingCheckErrorScreen(
                            message = check.message,
                            onRetry = { rootViewModel.checkOnboardingForUser(user.uid) }
                        )
                    }

                    is OnboardingCheckState.NeedsOnboarding,
                    is OnboardingCheckState.Completed -> {
                        EnWanNavGraph(
                            uid = user.uid,
                            onboardingCompleted = check is OnboardingCheckState.Completed,
                            pendingWorkoutMode = pendingWorkoutMode,
                            onConsumePendingWorkoutMode = onConsumePendingWorkoutMode,
                            onMarkOnboardingCompleted = rootViewModel::markOnboardingCompletedLocally,
                            onSignOut = { rootViewModel.signOut(context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncLoadingScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(VoltCarbonBlack)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = VoltYellow,
                modifier = Modifier.size(44.dp)
            )
            CircularProgressIndicator(color = VoltYellow, strokeWidth = 3.dp)
            Text(
                text = "Verificando tu perfil en la nube...",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun OnboardingCheckErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(VoltCarbonBlack)
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "No pudimos leer tu perfil",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            EnWanPrimaryButton(
                text = "Reintentar",
                onClick = onRetry
            )
        }
    }
}
