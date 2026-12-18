package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.navigation.EnWanApp
import com.example.ui.theme.EnWanTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var pendingWorkoutMode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWorkoutMode = extractWorkoutMode(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            EnWanTheme {
                EnWanApp(
                    pendingWorkoutMode = pendingWorkoutMode,
                    onConsumePendingWorkoutMode = { pendingWorkoutMode = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractWorkoutMode(intent)?.let { mode ->
            pendingWorkoutMode = mode
        }
    }

    private fun extractWorkoutMode(intent: Intent?): String? {
        return intent?.getStringExtra(EXTRA_START_WORKOUT_MODE)?.takeIf {
            it == MODE_NORMAL_WORKOUT || it == MODE_RESCUE_10
        }
    }

    companion object {
        const val EXTRA_START_WORKOUT_MODE = "extra_start_workout_mode"
        const val MODE_NORMAL_WORKOUT = "NORMAL"
        const val MODE_RESCUE_10 = "RESCUE_10"
    }
}
