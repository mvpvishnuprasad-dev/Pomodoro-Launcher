package com.example.pomodorolauncher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.pomodorolauncher.MainActivity
import com.example.pomodorolauncher.data.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class PomodoroTimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var preferences: AppPreferences
    private lateinit var notificationManager: NotificationManager
    private var timer: CountDownTimer? = null
    private var nextAction: String? = null

    private val FOCUS_DURATION = 25 * 60 * 1000L
    private val DEFAULT_BREAK_DURATION = 5 * 60 * 1000L
    private val CASE_MAX_MINUTES = 20
    private var nextActionExtraMinutes: Int = 0

    companion object {
        const val CHANNEL_ID = "PomodoroTimerChannel"
        const val NOTIFICATION_ID = 1

        const val ACTION_START_FOREGROUND = "ACTION_START_FOREGROUND"
        const val ACTION_START = "ACTION_START"
        const val ACTION_SKIP_BREAK = "ACTION_SKIP_BREAK"
        const val ACTION_TAKE_BREAK = "ACTION_TAKE_BREAK"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_BREAK_MINUTES = "EXTRA_BREAK_MINUTES"

        private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
        val timerState = _timerState.asStateFlow()

        private val _timerEvents = MutableSharedFlow<TimerEvent>(replay = 1)
        val timerEvents = _timerEvents.asSharedFlow()
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(applicationContext)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
        calculateDailyInterest()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_FOREGROUND, ACTION_START -> {
                startForeground(NOTIFICATION_ID, buildNotification("Initializing..."))
                serviceScope.launch { 
                    if (preferences.isSetupDone.first()) {
                        val endTime = preferences.timerEndTime.first()
                        val now = System.currentTimeMillis()
                        if (endTime > now && timer == null) {
                            val remainingTime = endTime - now
                            val mode = preferences.currentMode.first()
                            startTimer(remainingTime, mode)
                        } else if (timer == null) {
                            startFocus()
                        }
                    }
                }
            }
            ACTION_TAKE_BREAK -> {
                nextAction = ACTION_TAKE_BREAK
                nextActionExtraMinutes = intent.getIntExtra(EXTRA_BREAK_MINUTES, 0)
            }
            ACTION_SKIP_BREAK -> nextAction = ACTION_SKIP_BREAK
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun startFocus() {
        if (timer != null && _timerState.value is TimerState.Running && (_timerState.value as TimerState.Running).mode == "FOCUS") return
        setDnd(true)
        startTimer(FOCUS_DURATION, "FOCUS")
        serviceScope.launch { preferences.updateState("FOCUS", System.currentTimeMillis() + FOCUS_DURATION) }
    }

    private fun startBreak(extraMinutes: Int = 0) {
        setDnd(false)
        val breakDurationMs = DEFAULT_BREAK_DURATION + (extraMinutes * 60 * 1000L)
        
        // Setup extended break tracking
        val isExtended = extraMinutes > 10
        
        timer?.cancel()
        var isPromptEmitted = false
        var isWalkNotified = false
        var isAdEmitted = false
        
        timer = object : CountDownTimer(breakDurationMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _timerState.value = TimerState.Running("BREAK", millisUntilFinished, breakDurationMs)
                updateNotification(millisUntilFinished, "BREAK")
                
                if (isExtended) {
                    if (!isWalkNotified && millisUntilFinished <= 5 * 60 * 1000L) {
                        android.widget.Toast.makeText(applicationContext, "Screen-free time! Go take a walk!", android.widget.Toast.LENGTH_LONG).show()
                        isWalkNotified = true
                    }
                    if (!isAdEmitted && millisUntilFinished <= 60000L) {
                        serviceScope.launch { _timerEvents.tryEmit(TimerEvent.ShowInterestAd) }
                        isAdEmitted = true
                    }
                }
            }

            override fun onFinish() {
                handleTimerFinished("BREAK")
            }
        }.start()
        
        serviceScope.launch { preferences.updateState("BREAK", System.currentTimeMillis() + breakDurationMs) }
    }

    private fun skipBreakAndBank() {
        serviceScope.launch {
            val currentCase = preferences.bankedTimeCase.first()
            val newCase = currentCase + (DEFAULT_BREAK_DURATION / 60000).toInt()

            if (newCase > CASE_MAX_MINUTES) {
                val overflow = newCase - CASE_MAX_MINUTES
                val currentVaultChunks = preferences.vaultChunks.first().toMutableList()
                currentVaultChunks.add(com.example.pomodorolauncher.data.VaultChunk())
                preferences.updateBankedTime(overflow, currentVaultChunks)
                android.widget.Toast.makeText(applicationContext, "20 minutes moved to Vault! You will earn 2 minutes of interest per day on this.", android.widget.Toast.LENGTH_LONG).show()
            } else {
                preferences.updateBankedTime(newCase, preferences.vaultChunks.first())
            }
            startFocus()
        }
    }

    private fun startTimer(durationMs: Long, mode: String) {
        timer?.cancel()
        var isPromptEmitted = false
        timer = object : CountDownTimer(durationMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _timerState.value = TimerState.Running(mode, millisUntilFinished, durationMs)
                updateNotification(millisUntilFinished, mode)

                if (!isPromptEmitted && mode == "FOCUS" && millisUntilFinished <= 30000) {
                    serviceScope.launch {
                        if (!isSleepTimeEnforced()) {
                            _timerEvents.tryEmit(TimerEvent.ShowBreakPrompt)
                        }
                    }
                    isPromptEmitted = true
                }
            }

            override fun onFinish() {
                handleTimerFinished(mode)
            }
        }.start()
    }

    private fun handleTimerFinished(mode: String) {
        timer = null
        serviceScope.launch {
            if (isSleepTimeEnforced()) {
                startFocus()
                return@launch
            }
            if (mode == "FOCUS") {
                when (nextAction) {
                    ACTION_TAKE_BREAK -> startBreak(nextActionExtraMinutes)
                    ACTION_SKIP_BREAK -> skipBreakAndBank()
                    else -> skipBreakAndBank()
                }
                nextAction = null
            } else { // BREAK
                startFocus()
            }
        }
    }

    private suspend fun isSleepTimeEnforced(): Boolean {
        val sleepHour = preferences.sleepHour.first()
        val sleepMinute = preferences.sleepMinute.first()
        val wakeHour = preferences.wakeHour.first()
        val wakeMinute = preferences.wakeMinute.first()
        
        val now = java.util.Calendar.getInstance()
        val currentHour = now.get(java.util.Calendar.HOUR_OF_DAY)
        val currentMinute = now.get(java.util.Calendar.MINUTE)
        val currentTimeInMinutes = currentHour * 60 + currentMinute
        
        val sleepTimeInMinutes = sleepHour * 60 + sleepMinute
        val wakeTimeEnforcedEndInMinutes = wakeHour * 60 + wakeMinute + 25
        
        return if (sleepTimeInMinutes > wakeTimeEnforcedEndInMinutes) {
            currentTimeInMinutes >= sleepTimeInMinutes || currentTimeInMinutes < wakeTimeEnforcedEndInMinutes
        } else {
            currentTimeInMinutes in sleepTimeInMinutes until wakeTimeEnforcedEndInMinutes
        }
    }

    private fun calculateDailyInterest() {
        serviceScope.launch {
            val chunks = preferences.vaultChunks.first().toMutableList()
            var totalInterestGained = 0
            var chunksUpdated = false
            
            val now = System.currentTimeMillis()
            val MS_IN_24H = 24 * 60 * 60 * 1000L
            
            for (i in chunks.indices) {
                val chunk = chunks[i]
                val timeAlive = now - chunk.addedAt
                
                val totalDaysAlive = timeAlive / MS_IN_24H
                val daysAlreadyCalculated = (chunk.lastInterestCalculatedAt - chunk.addedAt) / MS_IN_24H
                
                val newDaysToAward = totalDaysAlive - daysAlreadyCalculated
                if (newDaysToAward > 0) {
                    totalInterestGained += (newDaysToAward * 2).toInt()
                    chunks[i] = chunk.copy(lastInterestCalculatedAt = chunk.addedAt + (totalDaysAlive * MS_IN_24H))
                    chunksUpdated = true
                }
            }
            
            if (chunksUpdated) {
                val currentCase = preferences.bankedTimeCase.first()
                preferences.updateBankedTime(currentCase, chunks)
            }
            
            if (totalInterestGained > 0) {
                val currentInterest = preferences.interestMinutes.first()
                preferences.updateInterest(currentInterest + totalInterestGained)
                android.widget.Toast.makeText(applicationContext, "Vault Interest: Earned $totalInterestGained mins!", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setDnd(enabled: Boolean) {
        if (notificationManager.isNotificationPolicyAccessGranted) {
            if (enabled) {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            } else {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }
        }
    }

    private fun updateNotification(timeLeftMs: Long, mode: String) {
        val content = "$mode: ${TimeUnit.MILLISECONDS.toMinutes(timeLeftMs)}m ${TimeUnit.MILLISECONDS.toSeconds(timeLeftMs) % 60}s"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notificationManager.notify(NOTIFICATION_ID, buildNotification(content))
            }
        } else {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(content))
        }
    }

    private fun buildNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Pomodoro Launcher")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Pomodoro Timer", NotificationManager.IMPORTANCE_DEFAULT)
        notificationManager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        timer?.cancel()
        setDnd(false)
        _timerState.value = TimerState.Idle
        super.onDestroy()
    }
}

sealed class TimerState {
    object Idle : TimerState()
    data class Running(val mode: String, val timeLeftMs: Long, val totalTimeMs: Long) : TimerState()
}

sealed class TimerEvent {
    object ShowBreakPrompt : TimerEvent()
    object ShowInterestAd : TimerEvent()
}
