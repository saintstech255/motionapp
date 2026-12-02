package com.pulse.tracker

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.tracker.ui.AppViewModel
import com.pulse.tracker.ui.navigation.MotionNavGraph
import com.pulse.tracker.ui.splash.MotionSplashScreen
import com.pulse.tracker.ui.theme.MotionTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // Decided once at launch; finishing onboarding navigates away explicitly.
        val startOnboarding = !appViewModel.profile.value.onboardingDone

        setContent {
            val profile by appViewModel.profile.collectAsStateWithLifecycle()
            var showSplash by remember { mutableStateOf(true) }

            MotionTheme(style = profile.style) {
                if (showSplash) {
                    MotionSplashScreen(onFinished = { showSplash = false })
                } else {
                    MotionNavGraph(startOnboarding = startOnboarding)
                }
            }
        }
    }
}
