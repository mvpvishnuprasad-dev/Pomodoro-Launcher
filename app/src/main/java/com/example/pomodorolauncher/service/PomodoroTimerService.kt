package com.example.pomodorolauncher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.pomodorolauncher.MainActivity
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.data.VaultChunk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class PomodoroTimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var preferences: AppPreferences
    private lateinit var notificationManager: NotificationManager
    private var timer: CountDownTimer? = null
    private var nextAction: String? = null
    private var toneGenerator: ToneGenerator? = null

    private val FOCUS_DURATION = 25 * MINUTE_MS
    private val DEFAULT_BREAK_DURATION = 5 * MINUTE_MS
    private val CASE_MAX_MINUTES = 25
    private var nextActionExtraMinutes: Int = 0

    companion object {
        const val CHANNEL_ID = "PomodoroTimerChannel"
        const val NOTIFICATION_ID = 1

        const val ACTION_START_FOREGROUND = "ACTION_START_FOREGROUND"
        const val ACTION_START = "ACTION_START"
        const val ACTION_SKIP_BREAK = "ACTION_SKIP_BREAK"
        const val ACTION_TAKE_BREAK = "ACTION_TAKE_BREAK"
        const val ACTION_EXTEND_BREAK = "ACTION_EXTEND_BREAK"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_BREAK_MINUTES = "EXTRA_BREAK_MINUTES"

        const val IS_TESTING_MODE = false // Set to false for 1-minute real-world units (60,000 ms)
        val MINUTE_MS: Long = if (IS_TESTING_MODE) 1000L else 60 * 1000L

        private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
        val timerState = _timerState.asStateFlow()

        private val _timerEvents = MutableSharedFlow<TimerEvent>(replay = 0, extraBufferCapacity = 2)
        val timerEvents = _timerEvents.asSharedFlow()
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(applicationContext)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, 60)
        } catch (_: Exception) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_FOREGROUND, ACTION_START -> {
                startForeground(NOTIFICATION_ID, buildNotification("Initializing Pomodoro..."))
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
                serviceScope.launch { preferences.resetConsecutiveFocus() }
            }
            ACTION_SKIP_BREAK -> {
                nextAction = ACTION_SKIP_BREAK
            }
            ACTION_EXTEND_BREAK -> {
                val extraMins = intent.getIntExtra(EXTRA_BREAK_MINUTES, 0)
                if (extraMins > 0) extendBreak(extraMins)
            }
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun startFocus() {
        if (timer != null && _timerState.value is TimerState.Running && (_timerState.value as TimerState.Running).mode == "FOCUS") return
        startTimer(FOCUS_DURATION, "FOCUS")
        serviceScope.launch { preferences.updateState("FOCUS", System.currentTimeMillis() + FOCUS_DURATION) }
    }

    private fun startBreak(extraMinutes: Int = 0) {
        val totalBreakDurationMs = DEFAULT_BREAK_DURATION + (extraMinutes * MINUTE_MS)
        
        timer?.cancel()
        
        timer = object : CountDownTimer(totalBreakDurationMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _timerState.value = TimerState.Running("BREAK", millisUntilFinished, totalBreakDurationMs)
                updateNotification(millisUntilFinished, "BREAK")
                
                // Audio heartbeat tick for last 10 seconds of break
                if (millisUntilFinished <= 10000) {
                    try {
                        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
                    } catch (_: Exception) {}
                }
            }

            override fun onFinish() {
                handleTimerFinished("BREAK")
            }
        }.start()
        
        serviceScope.launch { preferences.updateState("BREAK", System.currentTimeMillis() + totalBreakDurationMs) }
    }

    private fun extendBreak(extraMinutes: Int) {
        if (_timerState.value is TimerState.Running && (_timerState.value as TimerState.Running).mode == "BREAK") {
            val currentState = _timerState.value as TimerState.Running
            val additionalMs = extraMinutes * MINUTE_MS
            val newTotalMs = currentState.totalTimeMs + additionalMs
            val newTimeLeftMs = currentState.timeLeftMs + additionalMs

            timer?.cancel()
            timer = object : CountDownTimer(newTimeLeftMs, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    _timerState.value = TimerState.Running("BREAK", millisUntilFinished, newTotalMs)
                    updateNotification(millisUntilFinished, "BREAK")
                    
                    if (millisUntilFinished <= 10000) {
                        try {
                            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
                        } catch (_: Exception) {}
                    }
                }
                override fun onFinish() {
                    handleTimerFinished("BREAK")
                }
            }.start()
            
            serviceScope.launch { preferences.updateState("BREAK", System.currentTimeMillis() + newTimeLeftMs) }
        }
    }

    private fun skipBreakAndBank() {
        serviceScope.launch {
            preferences.incrementConsecutiveFocus()
            val currentCaseMinutes = preferences.bankedTimeCase.first()
            val newCaseMinutes = currentCaseMinutes + 5

            if (newCaseMinutes >= CASE_MAX_MINUTES) {
                val overflow = newCaseMinutes - CASE_MAX_MINUTES
                val currentVaultChunks = preferences.vaultChunks.first().toMutableList()
                currentVaultChunks.add(VaultChunk())
                preferences.updateBankedTime(overflow, currentVaultChunks)
                preferences.addResilienceReward()
                _timerEvents.tryEmit(TimerEvent.VaultDepositEarned)
            } else {
                preferences.updateBankedTime(newCaseMinutes, preferences.vaultChunks.first())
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
                            val consecutiveCount = preferences.consecutiveFocusCount.first() + 1
                            if (consecutiveCount >= 4) {
                                _timerEvents.tryEmit(TimerEvent.Show100MinCyclePrompt)
                            } else {
                                _timerEvents.tryEmit(TimerEvent.ShowBreakPrompt)
                            }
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

    suspend fun isSleepTimeEnforced(): Boolean {
        val sleepHour = preferences.sleepHour.first()
        val sleepMinute = preferences.sleepMinute.first()
        val wakeHour = preferences.wakeHour.first()
        val wakeMinute = preferences.wakeMinute.first()
        
        val now = Calendar.getInstance()
        val currentHour = now.get(Calendar.HOUR_OF_DAY)
        val currentMinute = now.get(Calendar.MINUTE)
        val currentTimeInMinutes = currentHour * 60 + currentMinute
        
        val sleepTimeInMinutes = sleepHour * 60 + sleepMinute
        val wakeTimeInMinutes = wakeHour * 60 + wakeMinute
        
        return if (sleepTimeInMinutes > wakeTimeInMinutes) {
            currentTimeInMinutes >= sleepTimeInMinutes || currentTimeInMinutes < wakeTimeInMinutes
        } else {
            currentTimeInMinutes in sleepTimeInMinutes until wakeTimeInMinutes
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
        try {
            toneGenerator?.release()
        } catch (_: Exception) {}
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
    object Show100MinCyclePrompt : TimerEvent()
    object VaultDepositEarned : TimerEvent()
}
