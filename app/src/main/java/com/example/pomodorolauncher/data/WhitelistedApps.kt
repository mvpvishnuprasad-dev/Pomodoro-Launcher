package com.example.pomodorolauncher.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sms
import androidx.compose.ui.graphics.vector.ImageVector

data class WhitelistedApp(
    val name: String,
    val packageName: String,
    val categoryIntent: String,
    val icon: ImageVector
)

val whitelistedApps = listOf(
    WhitelistedApp(
        name = "Phone",
        packageName = "action:dial",
        categoryIntent = "android.intent.action.DIAL",
        icon = Icons.Default.Call
    ),
    WhitelistedApp(
        name = "Messaging",
        packageName = "action:sms",
        categoryIntent = "android.intent.category.APP_MESSAGING",
        icon = Icons.Default.Sms
    ),
    WhitelistedApp(
        name = "Browser",
        packageName = "action:browser",
        categoryIntent = "android.intent.category.APP_BROWSER",
        icon = Icons.Default.Language
    ),
    WhitelistedApp(
        name = "UPI / Pay",
        packageName = "action:upi",
        categoryIntent = "action:upi",
        icon = Icons.Default.AccountBalanceWallet
    )
)
