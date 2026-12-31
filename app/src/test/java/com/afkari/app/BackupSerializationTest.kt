package com.afkari.app

import com.afkari.app.data.backup.BackupManager
import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaItemType
import com.afkari.app.data.model.IdeaWithItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializationTest {

    @Test
    fun backupJsonRoundTripPreservesArabicAndMediaMetadata() {
        val sample = listOf(
            IdeaWithItems(
                idea = IdeaEntity(
                    id = 10,
                    title = "تصليح السيارة",
                    createdAt = 1000L,
                    updatedAt = 2000L,
                    lastReviewedAt = 2000L,
                    isPinned = true,
                    reminderEnabled = true
                ),
                items = listOf(
                    IdeaItemEntity(
                        id = 1,
                        ideaId = 10,
                        type = IdeaItemType.TEXT,
                        content = "تغيير زيت المحرك وفحص الفرامل قبل السفر.",
                        sortOrder = 0,
                        createdAt = 1000L,
                        updatedAt = 1000L
                    ),
                    IdeaItemEntity(
                        id = 2,
                        ideaId = 10,
                        type = IdeaItemType.AUDIO,
                        filePath = "audio/rec_1.m4a",
                        displayName = "ملاحظة صوتية عن الورشة",
                        mimeType = "audio/mp4",
                        fileSizeBytes = 123456L,
                        durationMs = 42_000L,
                        sortOrder = 1,
                        createdAt = 1500L,
                        updatedAt = 1500L
                    )
                )
            )
        )

        val json = BackupManager.serializeIdeasToJson(sample)
        val restored = BackupManager.deserializeIdeasFromJson(json)

        assertEquals(1, restored.size)
        assertEquals("تصليح السيارة", restored[0].idea.title)
        assertTrue(restored[0].idea.isPinned)
        assertEquals(2, restored[0].items.size)
        assertEquals("تغيير زيت المحرك وفحص الفرامل قبل السفر.", restored[0].items[0].content)
        assertEquals("audio/rec_1.m4a", restored[0].items[1].filePath)
        assertEquals(42_000L, restored[0].items[1].durationMs)
    }

    @Test
    fun backupJsonIgnoresUnknownItemTypesSafely() {
        val raw = """
            {
              "version": 1,
              "ideas": [
                {
                  "title": "فكرة اختبار",
                  "items": [
                    { "type": "TEXT", "content": "نص صحيح" },
                    { "type": "UNKNOWN_FUTURE_TYPE", "content": "تجاهل" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val restored = BackupManager.deserializeIdeasFromJson(raw)
        assertEquals(1, restored.size)
        assertEquals(1, restored[0].items.size)
        assertEquals("نص صحيح", restored[0].items[0].content)
    }

    @Test
    fun sanitizeFileNameKeepsArabicAndStripsForbiddenChars() {
        val cleaned = com.afkari.app.data.media.MediaStorageManager.sanitizeFileName(
            "تسجيل/السيارة:*?\"<>|  مهم...",
            fallback = "afkari"
        )
        assertEquals("تسجيل السيارة مهم", cleaned)

        val empty = com.afkari.app.data.media.MediaStorageManager.sanitizeFileName(
            "///:::***",
            fallback = "فكرة"
        )
        assertEquals("فكرة", empty)
    }
}
