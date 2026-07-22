package com.example.pomodorolauncher.ui.onboarding

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.launch

data class OnboardingSlide(val title: String, val description: String)

val onboardingSlides = listOf(
    OnboardingSlide(
        title = "Welcome to Pomodoro Launcher",
        description = "A launcher designed to help you focus and be more productive."
    ),
    OnboardingSlide(
        title = "The Pomodoro Technique",
        description = "The Pomodoro Technique is a time management method that consists of working for a 25-minute period and then taking a 5-minute break"
    ),
    OnboardingSlide(
        title = "The Launcher",
        description = "The launcher helps you stay focused by switching between a 25-minute focus mode, where only essential apps are available, and a 5-minute break mode, where you can relax and use your phone freely.\n If you want, that is..."
    ),
    OnboardingSlide(
        title = "Case = Your purse",
        description = "Reward yourself for your discipline. \n Any unused break time is saved in your Case. Allowing you to take longer breaks the next time. \n Save small & Spend later"
    ),
    OnboardingSlide(
        title = "Vault = Your Bank",
        description = "The Case can only hold a maximum of 20 minutes. \n Still don't wish to use it? Good for you! \n We will transfer that chunk of time to your Vault. \n For later use"
    ),
    OnboardingSlide(
        title = "No Overspending!",
        description = "You can only withdraw your time in rations, \n and only during the Break mode. \n Find more as you go!"
    ),
    OnboardingSlide(
        title = "Remember!",
        description = "Discipline is not easy. \n Commit to it, Stand by it"
    ),
    OnboardingSlide(
        title = "Permissions Required",
        description = "We need a few permissions to help you focus:\n\n• Default Home App: To act as your launcher.\n• Notification Access: To clear distracting notifications during work.\n\nNote: We do not require the 'Draw over other apps' permission since we are your home screen!"
    )
)

@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun OnboardingScreen(onOnboardingComplete: () -> Unit, isReview: Boolean = false, onExitReview: () -> Unit = {}) {
    BackHandler { /* Prevent backing out of onboarding */ }
    val pagerState = rememberPagerState(pageCount = { if (isReview) onboardingSlides.size else onboardingSlides.size + 1 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // This block is called when returning from the settings activity.
        // The onOnboardingComplete callback will navigate to the next screen if the app is the default launcher.
    }

    // Per-slide background gradient pairs
    val slideGradients = listOf(
        listOf(Color(0xFF1A237E), Color(0xFF000051)), // Deep blue
        listOf(Color(0xFF4A148C), Color(0xFF12005E)), // Deep purple
        listOf(Color(0xFF1B5E20), Color(0xFF003300)), // Deep green
        listOf(Color(0xFF880E4F), Color(0xFF49001A)), // Burgundy
        listOf(Color(0xFF004D40), Color(0xFF001A16)), // Deep teal
        listOf(Color(0xFF3E2723), Color(0xFF1B0000)), // Dark brown
        listOf(Color(0xFF263238), Color(0xFF000A12)), // Blue-grey
        listOf(Color(0xFF1C1C1E), Color(0xFF000000)), // Near-black (permissions)
        listOf(Color(0xFF1C1C1E), Color(0xFF000000))  // Near-black (last)
    )
    val currentGradient = slideGradients.getOrElse(pagerState.currentPage) { slideGradients.last() }

    Scaffold(containerColor = Color.Black) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(currentGradient))
                .padding(it),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                if (page < onboardingSlides.size) {
                    OnboardingSlideContent(slide = onboardingSlides[page])
                } else {
                    PermissionsSlide(
                        onSetDefaultLauncher = {
                            onOnboardingComplete()
                            val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                            launcher.launch(intent)
                        },
                        onExitApp = { (context as? Activity)?.finish() }
                    )
                }
            }

            Row(
                Modifier
                    .height(50.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pagerState.pageCount) { iteration ->
                    val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .height(10.dp)
                            .fillMaxWidth(0.1f)
                            .background(color)
                    )
                }
            }

            AnimatedVisibility(visible = pagerState.currentPage < onboardingSlides.size) {
                if (isReview && pagerState.currentPage == onboardingSlides.size - 1) {
                    Button(
                        onClick = onExitReview,
                        modifier = Modifier.padding(bottom = 32.dp)
                    ) {
                        Text("Done")
                    }
                } else {
                    Button(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        modifier = Modifier.padding(bottom = 32.dp)
                    ) {
                        Text("Next")
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingSlideContent(slide: OnboardingSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = slide.description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color.White
        )
    }
}

@Composable
fun PermissionsSlide(onSetDefaultLauncher: () -> Unit, onExitApp: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Set as Default Launcher",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "To get the full Pomodoro Launcher experience, please set it as your default launcher.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(32.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = onSetDefaultLauncher) {
                Text("Set as Default")
            }
            Button(onClick = onExitApp) {
                Text("Exit")
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun isDefaultLauncher(context: Context): Boolean {
    val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
    return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
}
