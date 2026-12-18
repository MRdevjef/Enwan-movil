package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.MainActivity
import com.example.feature.alarm.AlarmConfigScreen
import com.example.feature.workout.ActiveWorkoutScreen
import com.example.feature.workout.gym.HealthConnectHeartRateReader
import com.example.ui.home.HomeScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.plan.PlanAndCatalogScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.settings.CoachSettingsScreen
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import kotlinx.serialization.Serializable

@Serializable
object OnboardingRoute

@Serializable
object HomeRoute

@Serializable
object PlanCatalogRoute

@Serializable
object ProgressRoute

@Serializable
object CoachSettingsRoute

@Serializable
object AlarmConfigRoute

@Serializable
data class WorkoutSessionRoute(val rescueMode: Boolean = false)

private data class EnWanTabDestination<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun EnWanNavGraph(
    uid: String,
    onboardingCompleted: Boolean,
    pendingWorkoutMode: String?,
    onConsumePendingWorkoutMode: () -> Unit,
    onMarkOnboardingCompleted: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val heartRateReader = remember(context) {
        HealthConnectHeartRateReader(context.applicationContext)
    }

    val startDestination: Any = if (onboardingCompleted) HomeRoute else OnboardingRoute

    LaunchedEffect(pendingWorkoutMode, onboardingCompleted) {
        if (pendingWorkoutMode != null && onboardingCompleted) {
            val rescue = pendingWorkoutMode == MainActivity.MODE_RESCUE_10
            onConsumePendingWorkoutMode()
            navController.navigate(WorkoutSessionRoute(rescueMode = rescue)) {
                launchSingleTop = true
            }
        }
    }

    val tabs = remember {
        listOf(
            EnWanTabDestination(HomeRoute, "Hoy", Icons.Rounded.Bolt, "tab_home"),
            EnWanTabDestination(PlanCatalogRoute, "Plan", Icons.Rounded.FitnessCenter, "tab_plan"),
            EnWanTabDestination(ProgressRoute, "Progreso", Icons.Rounded.Insights, "tab_progress"),
            EnWanTabDestination(CoachSettingsRoute, "Perfil", Icons.Rounded.Tune, "tab_profile")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<PlanCatalogRoute>() ||
            dest.hasRoute<ProgressRoute>() ||
            dest.hasRoute<CoachSettingsRoute>()
    } ?: false

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = VoltCarbonBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = VoltGraphite,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { tab ->
                        val selected = when (tab.route) {
                            is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                            is PlanCatalogRoute -> currentDestination?.hasRoute<PlanCatalogRoute>() == true
                            is ProgressRoute -> currentDestination?.hasRoute<ProgressRoute>() == true
                            is CoachSettingsRoute -> currentDestination?.hasRoute<CoachSettingsRoute>() == true
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VoltYellow,
                                selectedTextColor = VoltYellow,
                                indicatorColor = VoltYellowTint,
                                unselectedIconColor = VoltSecondaryText,
                                unselectedTextColor = VoltSecondaryText
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable<OnboardingRoute> {
                    OnboardingScreen(
                        onOnboardingComplete = {
                            onMarkOnboardingCompleted()
                            navController.navigate(HomeRoute) {
                                popUpTo<OnboardingRoute> { inclusive = true }
                            }
                        }
                    )
                }

                composable<HomeRoute> {
                    HomeScreen(
                        uid = uid,
                        onOpenCoachSettings = { navigateToTab(CoachSettingsRoute) },
                        onOpenAlarmConfig = {
                            navController.navigate(AlarmConfigRoute) {
                                launchSingleTop = true
                            }
                        },
                        onStartWorkout = { rescueMode ->
                            navController.navigate(WorkoutSessionRoute(rescueMode = rescueMode)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable<PlanCatalogRoute> {
                    PlanAndCatalogScreen(
                        uid = uid,
                        onStartWorkout = {
                            navController.navigate(WorkoutSessionRoute(rescueMode = false)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable<ProgressRoute> {
                    ProgressScreen(uid = uid)
                }

                composable<CoachSettingsRoute> {
                    CoachSettingsScreen(
                        isEmbeddedTab = true,
                        onBack = { navigateToTab(HomeRoute) },
                        onSaved = { navigateToTab(HomeRoute) },
                        onOpenAlarmConfig = {
                            navController.navigate(AlarmConfigRoute) {
                                launchSingleTop = true
                            }
                        },
                        onSignOut = onSignOut
                    )
                }

                composable<AlarmConfigRoute> {
                    AlarmConfigScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<WorkoutSessionRoute> { backStack ->
                    val route = backStack.toRoute<WorkoutSessionRoute>()
                    ActiveWorkoutScreen(
                        rescueMode = route.rescueMode,
                        onExitSession = { navController.popBackStack() },
                        heartRateReader = heartRateReader
                    )
                }
            }
        }
    }
}
