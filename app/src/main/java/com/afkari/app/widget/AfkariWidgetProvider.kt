package com.afkari.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.afkari.app.MainActivity
import com.afkari.app.R
import com.afkari.app.data.db.AfkariDatabase
import com.afkari.app.data.prefs.AppPreferences
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.reminder.ReminderNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AfkariWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val overdueCount = computeOverdueCount(context)
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildRemoteViews(context, overdueCount))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "extra_widget_action"
        const val ACTION_NEW_IDEA = "new_idea"
        const val ACTION_NEW_TEXT = "text"
        const val ACTION_NEW_CAMERA = "camera"
        const val ACTION_NEW_AUDIO = "audio"

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, AfkariWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    val overdueCount = computeOverdueCount(appContext)
                    val views = buildRemoteViews(appContext, overdueCount)
                    ids.forEach { id -> manager.updateAppWidget(id, views) }
                }
            }
        }

        fun canRequestPinWidget(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching {
                    AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
                }.getOrDefault(false)
            } else false
        }

        fun requestPinWidget(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching {
                    val manager = AppWidgetManager.getInstance(context)
                    if (!manager.isRequestPinAppWidgetSupported) return false
                    val provider = ComponentName(context, AfkariWidgetProvider::class.java)
                    manager.requestPinAppWidget(provider, null, null)
                }.getOrDefault(false)
            } else false
        }

        private suspend fun computeOverdueCount(context: Context): Int {
            return runCatching {
                val prefs = AppPreferences(context)
                val ideas = AfkariDatabase.getInstance(context).ideaDao().getAllIdeasWithItemsOnce()
                val now = System.currentTimeMillis()
                ideas.count { ReminderHelper.isIdeaOverdue(it.idea, prefs.reminderThresholdDays, now) }
            }.getOrDefault(0)
        }

        private fun buildRemoteViews(context: Context, overdueCount: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_afkari)

            val subtitle = when (overdueCount) {
                0 -> "محلي بالكامل • وصول سريع"
                1 -> "فكرة واحدة بانتظار مراجعتك"
                2 -> "فكرتان بانتظار مراجعتك"
                else -> "$overdueCount أفكار قديمة للمراجعة"
            }
            views.setTextViewText(R.id.widget_subtitle, subtitle)

            val overdueLabel = if (overdueCount > 0) "🔔 ($overdueCount)" else "🔔 مراجعة"
            views.setTextViewText(R.id.widget_btn_overdue, overdueLabel)

            views.setOnClickPendingIntent(
                R.id.widget_header_area,
                makeLaunchPendingIntent(context, requestCode = 200, widgetAction = null, openOverdue = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_new,
                makeLaunchPendingIntent(context, requestCode = 201, widgetAction = ACTION_NEW_IDEA, openOverdue = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_text,
                makeLaunchPendingIntent(context, requestCode = 202, widgetAction = ACTION_NEW_TEXT, openOverdue = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_camera,
                makeLaunchPendingIntent(context, requestCode = 203, widgetAction = ACTION_NEW_CAMERA, openOverdue = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_voice,
                makeLaunchPendingIntent(context, requestCode = 204, widgetAction = ACTION_NEW_AUDIO, openOverdue = false)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_overdue,
                makeLaunchPendingIntent(context, requestCode = 205, widgetAction = null, openOverdue = true)
            )

            return views
        }

        private fun makeLaunchPendingIntent(
            context: Context,
            requestCode: Int,
            widgetAction: String?,
            openOverdue: Boolean
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (!widgetAction.isNullOrBlank()) {
                    putExtra(EXTRA_WIDGET_ACTION, widgetAction)
                }
                if (openOverdue) {
                    putExtra(ReminderNotificationHelper.EXTRA_OPEN_OVERDUE, true)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
