package com.afkari.app.reminder

import com.afkari.app.data.model.IdeaEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ReminderHelper {
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val DEFAULT_THRESHOLD_DAYS: Int = 7

    /**
     * An idea is considered overdue/forgotten when:
     * - reminders are enabled on this idea
     * - time since last update or review >= thresholdDays
     * - user has not dismissed the reminder after the last update/review
     */
    fun isIdeaOverdue(
        idea: IdeaEntity,
        thresholdDays: Int = DEFAULT_THRESHOLD_DAYS,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!idea.reminderEnabled) return false
        val safeDays = thresholdDays.coerceAtLeast(1)
        val referenceTime = maxOf(idea.updatedAt, idea.lastReviewedAt)
        val dismissedAt = idea.reminderDismissedAt
        if (dismissedAt != null && dismissedAt >= referenceTime) {
            return false
        }
        return (nowMs - referenceTime) >= safeDays * DAY_MS
    }

    fun daysSinceLastActivity(
        idea: IdeaEntity,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val referenceTime = maxOf(idea.updatedAt, idea.lastReviewedAt)
        val diff = (nowMs - referenceTime).coerceAtLeast(0L)
        return (diff / DAY_MS).toInt()
    }

    fun formatRelativeArabic(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val safeTs = timestampMs.coerceAtMost(nowMs)
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val tsCal = Calendar.getInstance().apply { timeInMillis = safeTs }
        val timeFmt = SimpleDateFormat("h:mm a", Locale("ar"))
        val formattedTime = timeFmt.format(Date(safeTs))
            .replace("AM", "ص")
            .replace("PM", "م")

        val sameYear = nowCal.get(Calendar.YEAR) == tsCal.get(Calendar.YEAR)
        val dayDiff = if (sameYear) {
            nowCal.get(Calendar.DAY_OF_YEAR) - tsCal.get(Calendar.DAY_OF_YEAR)
        } else {
            ((nowMs - safeTs) / DAY_MS).toInt()
        }

        return when {
            dayDiff <= 0 -> "اليوم • $formattedTime"
            dayDiff == 1 -> "أمس • $formattedTime"
            dayDiff == 2 -> "قبل يومين"
            dayDiff in 3..10 -> "قبل $dayDiff أيام"
            dayDiff in 11..29 -> "قبل $dayDiff يوماً"
            dayDiff in 30..59 -> "قبل شهر"
            else -> {
                val months = (dayDiff / 30).coerceAtLeast(2)
                if (months == 2) "قبل شهرين" else "قبل $months أشهر"
            }
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe بايت"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f ك.ب", safe / 1024.0)
            else -> String.format(Locale.US, "%.1f م.ب", safe / (1024.0 * 1024.0))
        }
    }
}
