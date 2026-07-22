package com.example.pomodorolauncher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.pomodorolauncher.data.whitelistedApps
import android.app.Notification

class NotificationBlockerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Immediately sweep all existing non-whitelisted notifications on connect
        cancelNonWhitelistedNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return

        // Read state synchronously — no coroutine wrapper, so cancellation is instant
        val timerState = PomodoroTimerService.timerState.value
        if (timerState is TimerState.Running && timerState.mode == "FOCUS") {
            val isWhitelisted = whitelistedApps.any { it.packageName == sbn.packageName }
            val isSystemPkg = sbn.packageName == packageName
            val isCallOrAlarm = sbn.notification.category == Notification.CATEGORY_CALL
                    || sbn.notification.category == Notification.CATEGORY_ALARM
            if (!isWhitelisted && !isSystemPkg && !isCallOrAlarm) {
                cancelNotification(sbn.key)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // No-op needed, but override prevents default behaviour
    }

    private fun cancelNonWhitelistedNotifications() {
        try {
            val timerState = PomodoroTimerService.timerState.value
            if (timerState !is TimerState.Running || timerState.mode != "FOCUS") return
            val active = activeNotifications ?: return
            for (sbn in active) {
                val isWhitelisted = whitelistedApps.any { it.packageName == sbn.packageName }
                val isSystemPkg = sbn.packageName == packageName
                val isCallOrAlarm = sbn.notification.category == Notification.CATEGORY_CALL
                        || sbn.notification.category == Notification.CATEGORY_ALARM
                if (!isWhitelisted && !isSystemPkg && !isCallOrAlarm) {
                    cancelNotification(sbn.key)
                }
            }
        } catch (e: Exception) { /* Service not connected */ }
    }
}
