package com.example.pomodorolauncher.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pomodorolauncher.data.AppPreferences
import kotlinx.coroutines.launch

@Composable
fun SetupScreen(preferences: AppPreferences, onSetupComplete: () -> Unit) {
    val scope = rememberCoroutineScope()
    Scaffold {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Set Your Wake and Sleep Times",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            // TODO: Add time pickers for wake and sleep times
            Button(
                onClick = { 
                    scope.launch {
                        // TODO: Save the selected times
                        preferences.setSetupDone(true)
                        onSetupComplete()
                    }
                }
            ) {
                Text("Done")
            }
        }
    }
}
