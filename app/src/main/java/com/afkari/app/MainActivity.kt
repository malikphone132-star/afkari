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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.afkari.app.data.prefs.ThemeMode
import com.afkari.app.reminder.ReminderNotificationHelper
import com.afkari.app.ui.navigation.AfkariNavHost
import com.afkari.app.ui.theme.AfkariTheme
import com.afkari.app.ui.theme.DarkAfkariPalette
import com.afkari.app.ui.theme.LightAfkariPalette
import com.afkari.app.widget.AfkariWidgetProvider

class MainActivity : ComponentActivity() {

    private var openOverdue by mutableStateOf(false)
    private var widgetAction by mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // In-app reminder banner & bell badge always work even if system notifications are declined
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        consumeIntentExtras(intent)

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
            val themeMode by app.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val palette = if (useDark) DarkAfkariPalette else LightAfkariPalette

            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(palette.canvasTop.toArgb())
                    } else {
                        SystemBarStyle.light(palette.canvasTop.toArgb(), palette.canvasTop.toArgb())
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(palette.canvasBottom.toArgb())
                    } else {
                        SystemBarStyle.light(palette.canvasBottom.toArgb(), palette.canvasBottom.toArgb())
                    }
                )
            }

            AfkariTheme(themeMode = themeMode) {
                AfkariNavHost(
                    app = app,
                    openOverdueInitially = openOverdue,
                    pendingWidgetAction = widgetAction,
                    onConsumeOverdue = { openOverdue = false },
                    onConsumeWidgetAction = { widgetAction = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntentExtras(intent)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(ReminderNotificationHelper.EXTRA_OPEN_OVERDUE, false)) {
            openOverdue = true
        }
        val action = intent.getStringExtra(AfkariWidgetProvider.EXTRA_WIDGET_ACTION)
        if (!action.isNullOrBlank()) {
            widgetAction = action
        }
    }
}
