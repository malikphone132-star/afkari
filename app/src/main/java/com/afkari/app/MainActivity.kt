package com.afkari.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.afkari.app.reminder.ReminderNotificationHelper
import com.afkari.app.ui.navigation.AfkariNavHost
import com.afkari.app.ui.theme.AfkariColors
import com.afkari.app.ui.theme.AfkariTheme

class MainActivity : ComponentActivity() {

    private var openOverdue by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // In-app reminder banner & bell badge always work even if system notifications are declined
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AfkariColors.CanvasTop.toArgb(),
                AfkariColors.CanvasTop.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                AfkariColors.CanvasBottom.toArgb(),
                AfkariColors.CanvasBottom.toArgb()
            )
        )

        openOverdue = intent?.getBooleanExtra(ReminderNotificationHelper.EXTRA_OPEN_OVERDUE, false) == true

        // Ask politely for notification permission on Android 13+ on first launch
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val app = application as AfkariApplication
            if (app.preferences.notificationsEnabled &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as AfkariApplication
        setContent {
            AfkariTheme {
                AfkariNavHost(
                    app = app,
                    openOverdueInitially = openOverdue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(ReminderNotificationHelper.EXTRA_OPEN_OVERDUE, false)) {
            openOverdue = true
        }
    }
}
