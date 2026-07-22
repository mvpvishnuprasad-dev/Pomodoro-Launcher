package com.example.pomodorolauncher.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pomodorolauncher.data.AppPreferences
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = AppPreferences(context)
    val scope = rememberCoroutineScope()

    val initialWakeHour by preferences.wakeHour.collectAsState(initial = 6)
    val initialWakeMinute by preferences.wakeMinute.collectAsState(initial = 0)
    val initialSleepHour by preferences.sleepHour.collectAsState(initial = 22)
    val initialSleepMinute by preferences.sleepMinute.collectAsState(initial = 0)
    val initialAlarmEnabled by preferences.wakeAlarmEnabled.collectAsState(initial = false)
    val initialClockType by preferences.clockType.collectAsState(initial = "DIGITAL")
    val initialBgColor by preferences.backgroundColor.collectAsState(initial = 0xFF000000L)

    var wakeHourText by remember(initialWakeHour) { mutableStateOf(initialWakeHour.toString()) }
    var wakeMinuteText by remember(initialWakeMinute) { mutableStateOf(String.format(Locale.getDefault(), "%02d", initialWakeMinute)) }
    var sleepHourText by remember(initialSleepHour) { mutableStateOf(initialSleepHour.toString()) }
    var sleepMinuteText by remember(initialSleepMinute) { mutableStateOf(String.format(Locale.getDefault(), "%02d", initialSleepMinute)) }
    var alarmEnabled by remember(initialAlarmEnabled) { mutableStateOf(initialAlarmEnabled) }
    var selectedClockType by remember(initialClockType) { mutableStateOf(initialClockType) }
    var selectedBgColor by remember(initialBgColor) { mutableStateOf(initialBgColor) }

    val bgOptions = listOf(
        0xFF000000L to "Matte Black",
        0xFF0D1B2AL to "Deep Navy",
        0xFF121212L to "Dark Slate",
        0xFF1A1A1AL to "Charcoal"
    )

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Launcher Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Wake Time
            Text("Wake Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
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

            // Alarm Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wake Time Alarm", fontSize = 15.sp)
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = { alarmEnabled = it }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sleep Time
            Text("Sleep Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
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

            Spacer(modifier = Modifier.height(24.dp))

            // Clock Type Selection
            Text("Clock Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedClockType == "DIGITAL",
                        onClick = { selectedClockType = "DIGITAL" }
                    )
                    Text("Digital Clock", modifier = Modifier.clickable { selectedClockType = "DIGITAL" })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedClockType == "ANALOG",
                        onClick = { selectedClockType = "ANALOG" }
                    )
                    Text("Analog Clock", modifier = Modifier.clickable { selectedClockType = "ANALOG" })
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Background Color Selection
            Text("Focus Background Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                bgOptions.forEach { (colorVal, name) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(colorVal))
                                .border(
                                    width = if (selectedBgColor == colorVal) 3.dp else 1.dp,
                                    color = if (selectedBgColor == colorVal) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { selectedBgColor = colorVal }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(name, fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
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
                        preferences.saveClockType(selectedClockType)
                        preferences.saveBackgroundColor(selectedBgColor)

                        Toast.makeText(context, "Settings Saved Successfully!", Toast.LENGTH_SHORT).show()
                        onNavigateBack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Settings")
            }
        }
    }
}