package com.afkari.app

import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.reminder.ReminderHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderHelperTest {

    private val day = ReminderHelper.DAY_MS
    private val now = 1_767_000_000_000L

    @Test
    fun recentIdeaIsNotOverdue() {
        val idea = IdeaEntity(
            id = 1,
            title = "تصليح السيارة",
            createdAt = now - 2 * day,
            updatedAt = now - 2 * day,
            lastReviewedAt = now - 2 * day
        )
        assertFalse(ReminderHelper.isIdeaOverdue(idea, thresholdDays = 7, nowMs = now))
    }

    @Test
    fun oldUntouchedIdeaIsOverdue() {
        val idea = IdeaEntity(
            id = 2,
            title = "تطبيق الطبخ المنزلي",
            createdAt = now - 12 * day,
            updatedAt = now - 10 * day,
            lastReviewedAt = now - 10 * day
        )
        assertTrue(ReminderHelper.isIdeaOverdue(idea, thresholdDays = 7, nowMs = now))
        assertEquals(10, ReminderHelper.daysSinceLastActivity(idea, nowMs = now))
    }

    @Test
    fun dismissedReminderClearsOverdueUntilUpdatedAgain() {
        val dismissed = IdeaEntity(
            id = 3,
            title = "مشروع قديم",
            createdAt = now - 15 * day,
            updatedAt = now - 12 * day,
            lastReviewedAt = now - 12 * day,
            reminderDismissedAt = now - 1 * day
        )
        assertFalse(ReminderHelper.isIdeaOverdue(dismissed, thresholdDays = 7, nowMs = now))

        val reopenedAndLeftAgain = dismissed.copy(
            updatedAt = now - 8 * day,
            lastReviewedAt = now - 8 * day,
            reminderDismissedAt = now - 10 * day
        )
        assertTrue(ReminderHelper.isIdeaOverdue(reopenedAndLeftAgain, thresholdDays = 7, nowMs = now))
    }

    @Test
    fun disabledReminderIsNeverOverdue() {
        val idea = IdeaEntity(
            id = 4,
            title = "أرشيف",
            createdAt = now - 30 * day,
            updatedAt = now - 30 * day,
            lastReviewedAt = now - 30 * day,
            reminderEnabled = false
        )
        assertFalse(ReminderHelper.isIdeaOverdue(idea, thresholdDays = 7, nowMs = now))
    }

    @Test
    fun durationAndFileSizeFormatCleanly() {
        assertEquals("0:00", ReminderHelper.formatDuration(0L))
        assertEquals("0:42", ReminderHelper.formatDuration(42_000L))
        assertEquals("2:05", ReminderHelper.formatDuration(125_000L))
        assertEquals("512 بايت", ReminderHelper.formatFileSize(512L))
        assertEquals("2.0 ك.ب", ReminderHelper.formatFileSize(2048L))
        assertEquals("1.5 م.ب", ReminderHelper.formatFileSize((1.5 * 1024 * 1024).toLong()))
    }
}
