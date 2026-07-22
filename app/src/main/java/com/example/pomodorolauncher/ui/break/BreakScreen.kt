package com.example.pomodorolauncher.ui.break_screen

import android.content.Intent
import android.content.pm.ResolveInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.service.PomodoroTimerService
import com.example.pomodorolauncher.service.TimerState
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun BreakScreen() {
    BackHandler { /* Prevent backing out of Break Mode */ }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = AppPreferences(context)

    val packageManager = context.packageManager
    val allApps = remember {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(mainIntent, 0).sortedBy {
            it.loadLabel(packageManager).toString().lowercase()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter {
            it.loadLabel(packageManager).toString().contains(searchQuery, ignoreCase = true)
        }
    }

    val vaultChunks by preferences.vaultChunks.collectAsState(initial = emptyList())
    val vaultTimeMinutes = vaultChunks.size * 25

    val timerState by PomodoroTimerService.timerState.collectAsState()
    val currentLeftMs = (timerState as? TimerState.Running)?.timeLeftMs ?: 0L
    val currentLeftMins = TimeUnit.MILLISECONDS.toMinutes(currentLeftMs).toInt()

    val timeString = remember(currentLeftMs) {
        val mins = TimeUnit.MILLISECONDS.toMinutes(currentLeftMs)
        val secs = TimeUnit.MILLISECONDS.toSeconds(currentLeftMs) % 60
        "%02d:%02d".format(mins, secs)
    }

    var showVaultPrompt by remember { mutableStateOf(false) }
    var isWatchingAd by remember { mutableStateOf(false) }
    var withdrawSuccessPrompt by remember { mutableStateOf(false) }

    // Edge Glow Transition Logic (30s Yellow, 20s-10s Orange, 10s-0s Red + Pulse)
    val glowColor = remember(currentLeftMs) {
        when {
            currentLeftMs in 20001..30000 -> Color(0xFFFFD700) // Yellow
            currentLeftMs in 10001..20000 -> Color(0xFFFF8C00) // Orange
            currentLeftMs in 1..10000 -> Color(0xFFFF0000)     // Red
            else -> Color.Transparent
        }
    }

    val infiniteTransition = rememberInfiniteTransition()
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121214))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BREAK MODE",
                        color = Color(0xFF4CAF50),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = timeString,
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Vault Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF222226))
                        .clickable {
                            if (vaultChunks.isNotEmpty()) {
                                if (currentLeftMins >= 20) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "You are already at maximum consecutive screen time limit (20 mins)!",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    showVaultPrompt = true
                                }
                            } else {
                                android.widget.Toast.makeText(context, "Vault is empty!", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = "Vault", tint = Color(0xFFFFD700))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Vault: ${vaultTimeMinutes}m",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Search Bar for App Drawer
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search apps...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // App Drawer Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 88.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                items(filteredApps) { app ->
                    AppIcon(app = app)
                }
            }
        }

        // Edge Glow Border Overlay when time is running out (<= 30s)
        if (glowColor != Color.Transparent) {
            val strokeWidth = if (currentLeftMs <= 10000) 12.dp else 8.dp
            val effectiveAlpha = if (currentLeftMs <= 10000) pulseAlpha else 0.8f

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = glowColor.copy(alpha = effectiveAlpha),
                    style = Stroke(width = strokeWidth.toPx())
                )
            }
        }

        // Vault Withdrawal Prompt
        if (showVaultPrompt) {
            AlertDialog(
                onDismissRequest = { showVaultPrompt = false },
                title = { Text("Vault Retrieval (25 Min Chunk)") },
                text = {
                    Text("Watch an ad to retrieve a 25-minute chunk from your Vault?\n\nNote: Maximum consecutive screen time limit is 20 minutes.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showVaultPrompt = false
                            isWatchingAd = true
                        }
                    ) {
                        Text("Watch Ad")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showVaultPrompt = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Simulated Ad Overlay
        if (isWatchingAd) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Simulating Ad...") },
                text = { Text("Please wait 3 seconds to redeem your Vault time...") },
                confirmButton = { }
            )
            LaunchedEffect(Unit) {
                delay(3000)
                val remainingVaultChunks = vaultChunks.drop(1)
                // Add extended break time up to 20-min max screen time cap
                val minutesToAdd = minOf(20, 20 - currentLeftMins)
                val caseMins = preferences.bankedTimeCase.first()
                preferences.updateBankedTime(caseMins, remainingVaultChunks)

                if (minutesToAdd > 0) {
                    context.startService(Intent(context, PomodoroTimerService::class.java).apply {
                        action = PomodoroTimerService.ACTION_EXTEND_BREAK
                        putExtra(PomodoroTimerService.EXTRA_BREAK_MINUTES, minutesToAdd)
                    })
                }
                withdrawSuccessPrompt = true
                isWatchingAd = false
            }
        }

        // Success Confirmation
        if (withdrawSuccessPrompt) {
            AlertDialog(
                onDismissRequest = { withdrawSuccessPrompt = false },
                title = { Text("Vault Time Claimed!") },
                text = { Text("25-minute Vault chunk redeemed!\nBreak screen time extended up to the 20-minute limit.") },
                confirmButton = {
                    Button(onClick = { withdrawSuccessPrompt = false }) {
                        Text("Continue Break")
                    }
                }
            )
        }
    }
}

@Composable
private fun AppIcon(app: ResolveInfo) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val appName = app.loadLabel(packageManager).toString()
    val appIcon = app.loadIcon(packageManager)
    val launchIntent = packageManager.getLaunchIntentForPackage(app.activityInfo.packageName)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1E22))
            .clickable {
                if (launchIntent != null) {
                    try {
                        context.startActivity(launchIntent)
                    } catch (_: Exception) {}
                }
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = rememberDrawablePainter(drawable = appIcon),
            contentDescription = appName,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = appName,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
