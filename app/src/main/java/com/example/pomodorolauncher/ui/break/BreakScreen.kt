package com.example.pomodorolauncher.ui.break_screen

import android.content.Intent
import android.content.pm.ResolveInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.accompanist.drawablepainter.rememberDrawablePainter

import androidx.activity.compose.BackHandler

@Composable
fun BreakScreen() {
    BackHandler { /* Prevent backing out of Break Mode */ }
    val context = LocalContext.current
    val packageManager = context.packageManager
    val apps = remember {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(mainIntent, 0)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 96.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(apps) { app ->
            AppIcon(app = app)
        }
    }
}

@Composable
private fun AppIcon(app: ResolveInfo) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val appName = app.loadLabel(packageManager).toString()
    val appIcon = app.loadIcon(packageManager)
    val launchIntent = packageManager.getLaunchIntentForPackage(app.activityInfo.packageName)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable {
                if (launchIntent != null) {
                    context.startActivity(launchIntent)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = rememberDrawablePainter(drawable = appIcon),
            contentDescription = appName,
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .aspectRatio(1f)
        )
        Text(
            text = appName,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
