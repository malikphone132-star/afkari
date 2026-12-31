package com.afkari.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.afkari.app.MainActivity
import com.afkari.app.R
import com.afkari.app.data.db.AfkariDatabase
import com.afkari.app.data.prefs.AppPreferences
import java.util.concurrent.TimeUnit

object ReminderNotificationHelper {
    const val CHANNEL_ID = "afkari_forgotten_ideas"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_OPEN_OVERDUE = "extra_open_overdue"
    private const val WORK_NAME = "afkari_periodic_reminder_check"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun schedulePeriodicCheck(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS)
                .setInitialDelay(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showOverdueNotification(context: Context, overdueCount: Int, sampleTitle: String?) {
        if (overdueCount <= 0 || !canPostNotifications(context)) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_OVERDUE, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (overdueCount) {
            1 -> "فكرة واحدة بانتظار مراجعتك"
            2 -> "فكرتان قديمتان لم تراجعهما منذ فترة"
            else -> "$overdueCount أفكار قديمة لم تراجعها منذ فترة!"
        }
        val body = if (!sampleTitle.isNullOrBlank()) {
            "منها: \"$sampleTitle\" — افتحها لمراجعتها أو تحديثها."
        } else {
            "راجع أفكارك القديمة لتطويرها أو تجاهل التنبيه."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_afkari)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val prefs = AppPreferences(applicationContext)
            if (!prefs.notificationsEnabled) return Result.success()
            val dao = AfkariDatabase.getInstance(applicationContext).ideaDao()
            val ideas = dao.getAllIdeasWithItemsOnce()
            val threshold = prefs.reminderThresholdDays
            val now = System.currentTimeMillis()
            val overdue = ideas.filter { ReminderHelper.isIdeaOverdue(it.idea, threshold, now) }
            if (overdue.isNotEmpty()) {
                ReminderNotificationHelper.showOverdueNotification(
                    context = applicationContext,
                    overdueCount = overdue.size,
                    sampleTitle = overdue.firstOrNull()?.idea?.title
                )
            }
            com.afkari.app.widget.AfkariWidgetProvider.updateAllWidgets(applicationContext)
            Result.success()
        } catch (_: Throwable) {
            Result.success()
        }
    }
}
