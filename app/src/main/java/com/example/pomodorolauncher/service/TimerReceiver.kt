package com.example.pomodorolauncher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.example.pomodorolauncher.START_TIMER") {
            val serviceIntent = Intent(context, PomodoroTimerService::class.java)
            serviceIntent.action = PomodoroTimerService.ACTION_START
            context.startForegroundService(serviceIntent)
        }
    }
}
