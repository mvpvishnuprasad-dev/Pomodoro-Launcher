package com.example.pomodorolauncher.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pomodorolauncher.data.AppPreferences
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun TimeSettingsScreen(onTimeSettingsComplete: () -> Unit) {
    val context = LocalContext.current
    val preferences = AppPreferences(context)
    val scope = rememberCoroutineScope()

    val initialWakeHour by preferences.wakeHour.collectAsState(initial = 6)
    val initialWakeMinute by preferences.wakeMinute.collectAsState(initial = 0)
    val initialSleepHour by preferences.sleepHour.collectAsState(initial = 22)
    val initialSleepMinute by preferences.sleepMinute.collectAsState(initial = 0)
    val initialAlarmEnabled by preferences.wakeAlarmEnabled.collectAsState(initial = false)

    var wakeHourText by remember(initialWakeHour) { mutableStateOf(initialWakeHour.toString()) }
    var wakeMinuteText by remember(initialWakeMinute) { mutableStateOf(String.format(Locale.getDefault(), "%02d", initialWakeMinute)) }
    var sleepHourText by remember(initialSleepHour) { mutableStateOf(initialSleepHour.toString()) }
    var sleepMinuteText by remember(initialSleepMinute) { mutableStateOf(String.format(Locale.getDefault(), "%02d", initialSleepMinute)) }
    var alarmEnabled by remember(initialAlarmEnabled) { mutableStateOf(initialAlarmEnabled) }

    BackHandler { /* Prevent back navigation during setup */ }

    Scaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Set Your Wake & Sleep Times",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            Text("Wake Time (Default 6 AM)", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = wakeHourText,
                    onValueChange = { wakeHourText = it },
                    label = { Text("HH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(80.dp)
                )
                Text(":", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 8.dp))
                OutlinedTextField(
                    value = wakeMinuteText,
                    onValueChange = { wakeMinuteText = it },
                    label = { Text("MM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(80.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(0.8f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Set Alarm for Wake Time")
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = { alarmEnabled = it }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Sleep Time (Default 10 PM)", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = sleepHourText,
                    onValueChange = { sleepHourText = it },
                    label = { Text("HH") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(80.dp)
                )
                Text(":", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 8.dp))
                OutlinedTextField(
                    value = sleepMinuteText,
                    onValueChange = { sleepMinuteText = it },
                    label = { Text("MM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(80.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = {
                    scope.launch {
                        val wakeH = wakeHourText.toIntOrNull() ?: initialWakeHour
                        val wakeM = wakeMinuteText.toIntOrNull() ?: initialWakeMinute
                        val sleepH = sleepHourText.toIntOrNull() ?: initialSleepHour
                        val sleepM = sleepMinuteText.toIntOrNull() ?: initialSleepMinute

                        preferences.saveWakeTime(wakeH, wakeM)
                        preferences.saveSleepTime(sleepH, sleepM)
                        preferences.setWakeAlarmEnabled(alarmEnabled)
                    }
                    onTimeSettingsComplete()
                }
            ) {
                Text("Continue")
            }
        }
    }
}
