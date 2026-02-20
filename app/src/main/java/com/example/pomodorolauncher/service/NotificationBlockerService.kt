package com.example.pomodorolauncher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.pomodorolauncher.data.AppPreferences
import com.example.pomodorolauncher.data.whitelistedApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import android.app.Notification

class NotificationBlockerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var preferences: AppPreferences

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(applicationContext)

        serviceScope.launch {
            PomodoroTimerService.timerState.collectLatest { timerState ->
                if (timerState is TimerState.Running && timerState.mode == "FOCUS") {
                    cancelNonWhitelistedNotifications()
                }
            }
        }
    }

    private fun cancelNonWhitelistedNotifications() {
        try {
            val activeNotifications = activeNotifications ?: return
            for (sbn in activeNotifications) {
                val isWhitelisted = whitelistedApps.any { it.packageName == sbn.packageName }
                if (!isWhitelisted && sbn.notification.category != Notification.CATEGORY_CALL && sbn.notification.category != Notification.CATEGORY_ALARM) {
                    cancelNotification(sbn.key)
                }
            }
        } catch (e: Exception) {
            // Service not connected or other error
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return

        serviceScope.launch {
            PomodoroTimerService.timerState.collectLatest { timerState ->
                if (timerState is TimerState.Running && timerState.mode == "FOCUS") {
                    val isWhitelisted = whitelistedApps.any { it.packageName == sbn.packageName }
                    if (!isWhitelisted && sbn.notification.category != Notification.CATEGORY_CALL && sbn.notification.category != Notification.CATEGORY_ALARM) {
                        cancelNotification(sbn.key)
                    }
                }
            }
        }
    }
}
