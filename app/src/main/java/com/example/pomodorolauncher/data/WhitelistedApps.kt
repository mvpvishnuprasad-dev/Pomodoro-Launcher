package com.example.pomodorolauncher.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Map
import androidx.compose.ui.graphics.vector.ImageVector

data class WhitelistedApp(val name: String, val packageName: String, val icon: ImageVector)

val whitelistedApps = listOf(
    WhitelistedApp("WhatsApp", "com.whatsapp", Icons.AutoMirrored.Filled.Message),
    WhitelistedApp("Maps", "com.google.android.apps.maps", Icons.Default.Map),
    WhitelistedApp("Dialer", "com.google.android.dialer", Icons.Default.Call)
)
