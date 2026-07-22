package com.example.pomodorolauncher.ui.focus

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.data.whitelistedApps
import com.example.pomodorolauncher.service.PomodoroTimerService
import com.example.pomodorolauncher.service.TimerEvent
import com.example.pomodorolauncher.service.TimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FocusScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val timerState by PomodoroTimerService.timerState.collectAsState()
    val preferences = AppPreferences(context)

    val caseMinutes by preferences.bankedTimeCase.collectAsState(initial = 0)
    val vaultChunks by preferences.vaultChunks.collectAsState(initial = emptyList())
    val resilienceStars by preferences.resilienceStars.collectAsState(initial = 0)
    val userXp by preferences.userXp.collectAsState(initial = 0)
    val consecutiveFocusCount by preferences.consecutiveFocusCount.collectAsState(initial = 0)
    val installTimestamp by preferences.installationTime.collectAsState(initial = 0L)
    val clockType by preferences.clockType.collectAsState(initial = "DIGITAL")
    val bgColorValue by preferences.backgroundColor.collectAsState(initial = 0xFF000000L)

    val vaultTimeMinutes = vaultChunks.size * 25

    // Settings visibility rule: only after 24 hours of installation
    val currentTime = System.currentTimeMillis()
    val is24HoursPassed = (installTimestamp > 0L) && (currentTime - installTimestamp >= 24 * 60 * 60 * 1000L)

    var showBreakPrompt by remember { mutableStateOf(false) }
    var showCaseChunkPrompt by remember { mutableStateOf(false) }
    var show100MinPrompt by remember { mutableStateOf(false) }
    var showVaultDepositNotification by remember { mutableStateOf(false) }

    var selectedCaseChunks by remember { mutableIntStateOf(0) } // 0 to 5 chunks of 5 min
    var promptCountdown by remember { mutableIntStateOf(20) }

    BackHandler { /* Default launcher root: suppress back button during focus */ }

    LaunchedEffect(Unit) {
        PomodoroTimerService.timerEvents.collectLatest { event ->
            when (event) {
                is TimerEvent.ShowBreakPrompt -> {
                    showBreakPrompt = true
                }
                is TimerEvent.Show100MinCyclePrompt -> {
                    show100MinPrompt = true
                }
                is TimerEvent.VaultDepositEarned -> {
                    showVaultDepositNotification = true
                }
            }
        }
    }

    // Auto-dismiss & bank break after 20 seconds if prompt is ignored
    if (showBreakPrompt || showCaseChunkPrompt || show100MinPrompt) {
        LaunchedEffect(showBreakPrompt, showCaseChunkPrompt, show100MinPrompt) {
            promptCountdown = 20
            while (promptCountdown > 0) {
                delay(1000)
                promptCountdown--
            }
            // Auto bank break and start next focus
            showBreakPrompt = false
            showCaseChunkPrompt = false
            show100MinPrompt = false
            context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                action = PomodoroTimerService.ACTION_SKIP_BREAK
            })
        }
    }

    // 1. Initial 30s Focus-to-Break Prompt
    if (showBreakPrompt) {
        AlertDialog(
            onDismissRequest = {
                showBreakPrompt = false
                context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                    action = PomodoroTimerService.ACTION_SKIP_BREAK
                })
            },
            title = { Text("Focus Session Completed! ($promptCountdown s)") },
            text = {
                Text("Great work! Would you like to use your phone for a break or bank your break time for later?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBreakPrompt = false
                        if (caseMinutes > 0) {
                            showCaseChunkPrompt = true
                        } else {
                            context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                                action = PomodoroTimerService.ACTION_TAKE_BREAK
                            })
                        }
                    }
                ) {
                    Text("Use Phone (Break)")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBreakPrompt = false
                        context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                            action = PomodoroTimerService.ACTION_SKIP_BREAK
                        })
                    }
                ) {
                    Text("Bank Break (Offline)")
                }
            }
        )
    }

    // 2. Case Chunk Selection Prompt (when user decides to use break mode)
    if (showCaseChunkPrompt) {
        val availableChunks = minOf(caseMinutes / 5, 5) // max 5 chunks (25 mins)
        val baseBreakMins = 5
        val extraMinsFromCase = selectedCaseChunks * 5
        val totalBreakMins = baseBreakMins + extraMinsFromCase
        val activeScreenMins = minOf(totalBreakMins, 20) // max 20 mins consecutive screen time
        val offlineMins = maxOf(totalBreakMins - 20, 0)

        AlertDialog(
            onDismissRequest = {
                showCaseChunkPrompt = false
                context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                    action = PomodoroTimerService.ACTION_SKIP_BREAK
                })
            },
            title = { Text("Extend Break from Case? ($promptCountdown s)") },
            text = {
                Column {
                    Text("Base break time: 5 mins")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Case Balance: $caseMinutes mins ($availableChunks chunks of 5m)")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select Case Chunks to use (0 to $availableChunks):")
                    Slider(
                        value = selectedCaseChunks.toFloat(),
                        onValueChange = { selectedCaseChunks = it.toInt() },
                        valueRange = 0f..availableChunks.toFloat(),
                        steps = if (availableChunks > 1) availableChunks - 1 else 0
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Total Break: $totalBreakMins mins\n• Allowed Screen Time: $activeScreenMins mins" +
                                if (offlineMins > 0) "\n• Reserved Offline Walk: $offlineMins mins" else "",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCaseChunkPrompt = false
                        val chunksToDeduct = selectedCaseChunks
                        val extraMins = chunksToDeduct * 5
                        scope.launch {
                            if (chunksToDeduct > 0) {
                                val newCase = caseMinutes - (chunksToDeduct * 5)
                                preferences.updateBankedTime(newCase, vaultChunks)
                            }
                            context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                                action = PomodoroTimerService.ACTION_TAKE_BREAK
                                putExtra(PomodoroTimerService.EXTRA_BREAK_MINUTES, extraMins)
                            })
                        }
                    }
                ) {
                    Text("Start Break")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCaseChunkPrompt = false
                        context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                            action = PomodoroTimerService.ACTION_SKIP_BREAK
                        })
                    }
                ) {
                    Text("Skip & Bank All")
                }
            }
        )
    }

    // 3. 100-Minute Cycle Check Prompt
    if (show100MinPrompt) {
        AlertDialog(
            onDismissRequest = {
                show100MinPrompt = false
                context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                    action = PomodoroTimerService.ACTION_SKIP_BREAK
                })
            },
            title = { Text("🏆 100 Minutes Focus Milestone!") },
            text = {
                Text(
                    "You have completed 4 consecutive Focus sessions (100 mins total) without using your phone!\n\n" +
                            "We strongly encourage taking an offline physical walk (or using up to 20m screen time + 5m walk from Case)."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        show100MinPrompt = false
                        if (caseMinutes > 0) {
                            showCaseChunkPrompt = true
                        } else {
                            context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                                action = PomodoroTimerService.ACTION_TAKE_BREAK
                            })
                        }
                    }
                ) {
                    Text("Take Milestone Break")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        show100MinPrompt = false
                        context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                            action = PomodoroTimerService.ACTION_SKIP_BREAK
                        })
                    }
                ) {
                    Text("Take Walk & Keep Focus")
                }
            }
        )
    }

    // 4. Vault Deposit Earned Notification
    if (showVaultDepositNotification) {
        AlertDialog(
            onDismissRequest = { showVaultDepositNotification = false },
            title = { Text("⭐ Vault Deposit & Resilience Reward!") },
            text = {
                Text("Case was full! 25 minutes have been safely deposited into your Vault.\n\nYou earned 1 Resilience Star and +100 XP!")
            },
            confirmButton = {
                Button(onClick = { showVaultDepositNotification = false }) {
                    Text("Awesome!")
                }
            }
        )
    }

    val (timeString, _, _) = when (val state = timerState) {
        is TimerState.Running -> {
            val minutes = TimeUnit.MILLISECONDS.toMinutes(state.timeLeftMs)
            val seconds = TimeUnit.MILLISECONDS.toSeconds(state.timeLeftMs) % 60
            Triple("%02d:%02d".format(minutes, seconds), state.mode, state.timeLeftMs)
        }
        else -> Triple("25:00", "FOCUS", 25 * 60 * 1000L)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(bgColorValue))
    ) {
        // TOP LEFT: Pomodoro Counter & Resilience Stats Badge
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 16.dp, start = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E1E24))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val cyclePosition = (consecutiveFocusCount % 4) + 1
                    Text(
                        text = "🍅 $cyclePosition/4",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Stars",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$resilienceStars",
                        color = Color(0xFFFFD700),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Savings, contentDescription = "Case", tint = Color.Gray, modifier = Modifier.size(14.dp))
                Text(text = " Case: ${caseMinutes}m", color = Color.Gray, fontSize = 11.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.Default.Lock, contentDescription = "Vault", tint = Color.Gray, modifier = Modifier.size(14.dp))
                Text(text = " Vault: ${vaultTimeMinutes}m", color = Color.Gray, fontSize = 11.sp)
            }
        }

        // TOP RIGHT: Settings Button (Only visible after 24 hours of installation)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
        ) {
            Row {
                if (is24HoursPassed) {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }
                }
                IconButton(onClick = { navController.navigate("onboardingReview") }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = Color.Gray
                    )
                }
            }
        }

        // CENTER: Clock Display (Digital or Analog)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (clockType == "ANALOG") {
                AnalogClock()
            } else {
                DigitalClock()
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Timer: $timeString",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // BOTTOM PANEL: Essential Apps (Phone, Messaging, Browser, UPI)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            whitelistedApps.forEach { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        launchEssentialApp(context, app.packageName, app.categoryIntent)
                    }
                ) {
                    IconButton(
                        onClick = {
                            launchEssentialApp(context, app.packageName, app.categoryIntent)
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFF222226), shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = app.icon,
                            contentDescription = app.name,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = app.name,
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

private fun launchEssentialApp(context: android.content.Context, packageName: String, categoryIntent: String) {
    try {
        val intent = when (packageName) {
            "action:dial" -> Intent(Intent.ACTION_DIAL)
            "action:sms" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) }
            "action:browser" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            "action:upi" -> {
                val upiIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
                val pm = context.packageManager
                val matches = pm.queryIntentActivities(upiIntent, 0)
                if (matches.isNotEmpty()) {
                    upiIntent
                } else {
                    // Fallback to searching Google Pay or PhonePe installed packages
                    val gpay = pm.getLaunchIntentForPackage("com.google.android.apps.nbu.paisa.user")
                    val phonepe = pm.getLaunchIntentForPackage("com.phonepe.app")
                    val paytm = pm.getLaunchIntentForPackage("net.one97.paytm")
                    gpay ?: phonepe ?: paytm ?: Intent(Intent.ACTION_DIAL)
                }
            }
            else -> context.packageManager.getLaunchIntentForPackage(packageName)
        }
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    } catch (e: Exception) {
        android.widget.Toast.makeText(context, "App not available on this device", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun DigitalClock() {
    var time by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = time,
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "FOCUS MODE",
            color = Color.Gray,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 8.sp
        )
    }
}

@Composable
fun AnalogClock() {
    var calendar by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            calendar = Calendar.getInstance()
            delay(1000)
        }
    }

    val hours = calendar.get(Calendar.HOUR)
    val minutes = calendar.get(Calendar.MINUTE)
    val seconds = calendar.get(Calendar.SECOND)

    val hourAngle = (hours + minutes / 60f) * 30f
    val minuteAngle = (minutes + seconds / 60f) * 6f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(220.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2 - 8

            // Outer dial
            drawCircle(
                color = Color.White.copy(alpha = 0.15f),
                radius = radius,
                style = Stroke(width = 4.dp.toPx())
            )

            // Tick marks
            for (i in 0 until 12) {
                val angle = i * 30 * (Math.PI / 180)
                val startX = center.x + (radius - 12.dp.toPx()) * sin(angle).toFloat()
                val startY = center.y - (radius - 12.dp.toPx()) * cos(angle).toFloat()
                val endX = center.x + radius * sin(angle).toFloat()
                val endY = center.y - radius * cos(angle).toFloat()

                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Hour hand
            val hourRad = Math.toRadians(hourAngle.toDouble())
            val hourHandLength = radius * 0.5f
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(
                    (center.x + hourHandLength * sin(hourRad)).toFloat(),
                    (center.y - hourHandLength * cos(hourRad)).toFloat()
                ),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Minute hand
            val minRad = Math.toRadians(minuteAngle.toDouble())
            val minHandLength = radius * 0.75f
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(
                    (center.x + minHandLength * sin(minRad)).toFloat(),
                    (center.y - minHandLength * cos(minRad)).toFloat()
                ),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Center pivot
            drawCircle(color = Color.White, radius = 6.dp.toPx())
        }
    }
}
