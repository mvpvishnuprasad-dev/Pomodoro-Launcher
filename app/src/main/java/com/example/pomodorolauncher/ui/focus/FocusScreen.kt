package com.example.pomodorolauncher.ui.focus

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.service.PomodoroTimerService
import com.example.pomodorolauncher.service.TimerEvent
import com.example.pomodorolauncher.service.TimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

import com.example.pomodorolauncher.data.WhitelistedApp
import com.example.pomodorolauncher.data.whitelistedApps

@Composable
fun FocusScreen(navController: NavController) {
    val context = LocalContext.current
    val timerState by PomodoroTimerService.timerState.collectAsState()
    val preferences = AppPreferences(context)
    val caseTime by preferences.bankedTimeCase.collectAsState(initial = 0)
    val vaultChunks by preferences.vaultChunks.collectAsState(initial = emptyList())
    val vaultTime = vaultChunks.size * 20
    var showBreakPrompt by remember { mutableStateOf(false) }
    var showCaseWithdrawalPrompt by remember { mutableStateOf(false) }
    var withdrawalAmount by remember { mutableStateOf(0f) }
    
    var showVaultPrompt by remember { mutableStateOf(false) }
    var isWatchingAd by remember { mutableStateOf(false) }
    var withdrawSuccessPrompt by remember { mutableStateOf(false) }
    var showInterestAdPrompt by remember { mutableStateOf(false) }
    
    val interestMinutes by preferences.interestMinutes.collectAsState(initial = 0)
    val scope = rememberCoroutineScope()

    BackHandler { /* Prevent back navigation during focus mode */ }

    LaunchedEffect(Unit) {
        PomodoroTimerService.timerEvents.collectLatest { event ->
            if (event is TimerEvent.ShowBreakPrompt) {
                showBreakPrompt = true
            } else if (event is TimerEvent.ShowInterestAd) {
                showInterestAdPrompt = true
            }
        }
    }

    if (showBreakPrompt) {
        LaunchedEffect(showBreakPrompt) {
            delay(30000)
            showBreakPrompt = false
        }
        AlertDialog(
            onDismissRequest = { showBreakPrompt = false },
            title = { Text("Break Time!") },
            text = { Text("Your focus session is over. Would you like to take a break?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBreakPrompt = false
                        if (caseTime > 0) {
                            showCaseWithdrawalPrompt = true
                        } else {
                            context.startService(Intent(context, PomodoroTimerService::class.java).apply { action = PomodoroTimerService.ACTION_TAKE_BREAK })
                        }
                    }
                ) {
                    Text("Take Break")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBreakPrompt = false
                        context.startService(Intent(context, PomodoroTimerService::class.java).apply { action = PomodoroTimerService.ACTION_SKIP_BREAK })
                    }
                ) {
                    Text("Skip Break")
                }
            }
        )
    }

    if (showCaseWithdrawalPrompt) {
        val maxExtraMins = minOf(caseTime + interestMinutes, 25).toFloat() // Cap total break at 30 mins
        AlertDialog(
            onDismissRequest = { showCaseWithdrawalPrompt = false },
            title = { Text("Extend Break?") },
            text = {
                Column {
                    Text("Case: $caseTime min | Interest: $interestMinutes min")
                    if (maxExtraMins > 0) {
                        androidx.compose.material3.Slider(
                            value = withdrawalAmount,
                            onValueChange = { withdrawalAmount = it },
                            valueRange = 0f..maxExtraMins,
                            steps = if (maxExtraMins > 1) maxExtraMins.toInt() - 1 else 0
                        )
                        Text("Add: ${withdrawalAmount.toInt()} mins (Total break: ${5 + withdrawalAmount.toInt()} mins)")
                    } else {
                        Text("You cannot extend time right now.")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCaseWithdrawalPrompt = false
                        val extraMins = withdrawalAmount.toInt()
                        scope.launch {
                            if (extraMins > 0) {
                                var remainingToDeduct = extraMins
                                val deductFromCase = minOf(remainingToDeduct, caseTime)
                                remainingToDeduct -= deductFromCase
                                
                                val deductFromInterest = minOf(remainingToDeduct, interestMinutes)
                                
                                if (deductFromCase > 0) preferences.updateBankedTime(caseTime - deductFromCase, vaultChunks)
                                if (deductFromInterest > 0) preferences.updateInterest(interestMinutes - deductFromInterest)
                            }
                            context.startService(Intent(context, PomodoroTimerService::class.java).apply { 
                                action = PomodoroTimerService.ACTION_TAKE_BREAK 
                                putExtra(PomodoroTimerService.EXTRA_BREAK_MINUTES, extraMins)
                            })
                        }
                    }
                ) { Text("Confirm Break") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCaseWithdrawalPrompt = false
                        context.startService(Intent(context, PomodoroTimerService::class.java).apply { action = PomodoroTimerService.ACTION_TAKE_BREAK })
                    }
                ) { Text("Just 5 mins") }
            }
        )
    }

    if (showVaultPrompt) {
        AlertDialog(
            onDismissRequest = { showVaultPrompt = false },
            title = { Text("Vault Withdrawal") },
            text = { Text("Watch a short ad to withdraw 20 minutes from the Vault?") },
            confirmButton = {
                TextButton(onClick = { 
                    showVaultPrompt = false
                    isWatchingAd = true 
                }) { Text("Watch Ad") }
            },
            dismissButton = {
                TextButton(onClick = { showVaultPrompt = false }) { Text("Cancel") }
            }
        )
    }

    if (isWatchingAd) {
        LaunchedEffect(Unit) {
            delay(3000) // Simulate ad
            isWatchingAd = false
            
            // Deduct oldest chunk
            val updatedChunks = vaultChunks.sortedBy { it.addedAt }.drop(1)
            preferences.updateBankedTime(caseTime, updatedChunks)
            
            withdrawSuccessPrompt = true
        }
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Simulating Ad...") },
            text = { Text("Please wait 3 seconds to claim your time.") },
            confirmButton = { }
        )
    }

    if (withdrawSuccessPrompt) {
        AlertDialog(
            onDismissRequest = { withdrawSuccessPrompt = false },
            title = { Text("Withdrawal Successful") },
            text = { Text("20 minutes withdrawn!\nYou have 15 minutes of uninterrupted screen time. The remaining 5 minutes are reserved for a screen-free walking break.") },
            confirmButton = {
                TextButton(onClick = { 
                    withdrawSuccessPrompt = false
                    context.startService(Intent(context, PomodoroTimerService::class.java).apply { 
                        action = PomodoroTimerService.ACTION_TAKE_BREAK
                        putExtra(PomodoroTimerService.EXTRA_BREAK_MINUTES, 15) // Give 20 mins total
                    })
                }) { Text("Start Break") }
            }
        )
    }

    if (showInterestAdPrompt) {
        var canDismissAd by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(5000)
            canDismissAd = true
        }
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Forced Ad Break") },
            text = { Text(if (canDismissAd) "You may now close this ad." else "Please wait 5 seconds...") },
            confirmButton = {
                if (canDismissAd) {
                    TextButton(onClick = { showInterestAdPrompt = false }) { Text("Close Ad") }
                }
            }
        )
    }

    val (timeString, timerMode, timeLeftMs) = when (val state = timerState) {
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
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1C1C1E), Color(0xFF000000))
                )
            )
    ) {
        Row(modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp)) {
            Icon(imageVector = Icons.Default.Savings, contentDescription = "Case", tint = Color.White)
            Text(text = "$caseTime min", color = Color.White)
            Spacer(modifier = Modifier.padding(horizontal = 16.dp))
            Icon(
                imageVector = Icons.Default.Lock, 
                contentDescription = "Vault", 
                tint = Color.White,
                modifier = Modifier.clickable { 
                    if (vaultChunks.isNotEmpty()) {
                        showVaultPrompt = true
                    } else {
                        android.widget.Toast.makeText(context, "Vault is empty!", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            )
            Text(text = "$vaultTime min", color = Color.White)
        }

        Box(modifier = Modifier.align(Alignment.TopStart)) {
            PomodoroCountdown(timeString)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            Column(horizontalAlignment = Alignment.End) {
                val isFocusPast30Min = timerMode == "FOCUS" && timeLeftMs <= (25 * 60 * 1000L) - (30 * 60 * 1000L)
                IconButton(onClick = { navController.navigate("settings") }, enabled = isFocusPast30Min) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = if (isFocusPast30Min) Color.White else Color.Gray
                    )
                }
                IconButton(onClick = { navController.navigate("onboardingReview") }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Help",
                        tint = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DigitalClock()
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            whitelistedApps.forEach { app ->
                IconButton(
                    onClick = { 
                        val i = when (app.packageName) {
                            "action:dial" -> Intent(Intent.ACTION_DIAL)
                            else -> context.packageManager.getLaunchIntentForPackage(app.packageName)
                        }
                        if (i != null) {
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try {
                                context.startActivity(i)
                            } catch (e: Exception) {
                                // App not found, handle appropriately
                            }
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .size(72.dp)
                        .background(Color.White, shape = CircleShape)
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = app.name,
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PomodoroCountdown(time: String) {
    Box(
        modifier = Modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = time,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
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
            color = Color.White,
            fontSize = 120.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.displayLarge
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "FOCUS",
            color = Color.LightGray,
            fontSize = 24.sp,
            letterSpacing = 8.sp,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
