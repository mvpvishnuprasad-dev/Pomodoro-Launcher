package com.example.pomodorolauncher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.service.PomodoroTimerService
import com.example.pomodorolauncher.service.TimerState
import com.example.pomodorolauncher.ui.break_screen.BreakScreen
import com.example.pomodorolauncher.ui.focus.FocusScreen
import com.example.pomodorolauncher.ui.onboarding.OnboardingScreen
import com.example.pomodorolauncher.ui.settings.SettingsScreen
import com.example.pomodorolauncher.ui.setup.BatteryOptimizationScreen
import com.example.pomodorolauncher.ui.setup.NotificationSettingsScreen
import com.example.pomodorolauncher.ui.setup.TimeSettingsScreen
import com.example.pomodorolauncher.ui.theme.PomodoroLauncherTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PomodoroLauncherTheme {
                val context = LocalContext.current
                val preferences = AppPreferences(context)

                val startDestination by produceState<String?>(initialValue = null) {
                    val isOnboardingComplete = preferences.isOnboardingComplete.first()
                    val isSetupDone = preferences.isSetupDone.first()
                    value = when {
                        !isOnboardingComplete -> "onboarding"
                        !isSetupDone -> "timeSettings"
                        else -> "focus"
                    }
                }

                if (startDestination != null) {
                    AppNavigation(startDestination = startDestination!!, preferences = preferences)
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun AppNavigation(startDestination: String, preferences: AppPreferences) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Always start the service when the app is running.
    LaunchedEffect(Unit) {
        val intent = Intent(context, PomodoroTimerService::class.java).apply {
            action = PomodoroTimerService.ACTION_START_FOREGROUND
        }
        context.startForegroundService(intent)
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("onboarding") {
            OnboardingScreen(
                onOnboardingComplete = {
                    scope.launch { preferences.setOnboardingComplete(true) }
                    navController.navigate("timeSettings") { popUpTo("onboarding") { inclusive = true } }
                }
            )
        }
        composable("timeSettings") {
            TimeSettingsScreen(
                onTimeSettingsComplete = {
                    navController.navigate("batteryOptimization")
                }
            )
        }
        composable("batteryOptimization") {
            BatteryOptimizationScreen(
                onComplete = {
                    navController.navigate("notificationSettings")
                }
            )
        }
        composable("notificationSettings") {
            NotificationSettingsScreen(
                onNotificationSettingsComplete = {
                    scope.launch { 
                        preferences.setSetupDone(true) 
                        val serviceIntent = Intent(context, PomodoroTimerService::class.java).apply {
                            action = PomodoroTimerService.ACTION_START
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    }
                    navController.navigate("focus") { popUpTo(navController.graph.startDestinationId) { inclusive = true } }
                }
            )
        }
        composable("onboardingReview") {
            OnboardingScreen(
                onOnboardingComplete = {},
                isReview = true,
                onExitReview = { navController.popBackStack() }
            )
        }
        composable("focus") {
            FocusScreen(navController)
        }
        composable("break") {
            BreakScreen()
        }
        composable("settings") {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
    TimerStateObserver(navController = navController)
}

@Composable
private fun TimerStateObserver(navController: NavHostController) {
    val timerState by PomodoroTimerService.timerState.collectAsStateWithLifecycle()

    LaunchedEffect(timerState) {
        val currentState = timerState
        if (currentState is TimerState.Running) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentState.mode == "BREAK" && currentRoute != "break") {
                navController.navigate("break") { popUpTo(navController.graph.startDestinationId) { inclusive = true } }
            } else if (currentState.mode == "FOCUS" && currentRoute == "break") {
                navController.navigate("focus") { popUpTo("break") { inclusive = true } }
            }
        }
    }
}
