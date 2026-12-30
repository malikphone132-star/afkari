package com.afkari.app.data.db

import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaItemType
import com.afkari.app.data.prefs.AppPreferences
import com.afkari.app.reminder.ReminderHelper

/**
 * Seeds three welcoming Arabic sample ideas on first launch only so the user can
 * immediately see how pages, notes, and forgotten-idea reminders work.
 * Deleting them never causes them to reappear.
 */
object SeedData {
    suspend fun seedIfFirstLaunch(dao: IdeaDao, prefs: AppPreferences) {
        if (prefs.didSeedV1) return
        if (dao.countIdeas() > 0) {
            prefs.didSeedV1 = true
            return
        }

        val now = System.currentTimeMillis()
        val day = ReminderHelper.DAY_MS

        val carId = dao.insertIdea(
            IdeaEntity(
                title = "تصليح السيارة",
                createdAt = now - 2 * 60 * 60 * 1000L,
                updatedAt = now - 2 * 60 * 60 * 1000L,
                lastReviewedAt = now - 2 * 60 * 60 * 1000L,
                isPinned = true
            )
        )
        dao.insertItem(
            IdeaItemEntity(
                ideaId = carId,
                type = IdeaItemType.TEXT,
                content = "تغيير زيت المحرك وفحص الفرامل قبل السفر الأسبوع القادم. تأكد من قياس ضغط الإطارات وتغيير الفلتر.",
                sortOrder = 0,
                createdAt = now - 2 * 60 * 60 * 1000L,
                updatedAt = now - 2 * 60 * 60 * 1000L
            )
        )
        dao.insertItem(
            IdeaItemEntity(
                ideaId = carId,
                type = IdeaItemType.TEXT,
                content = "اسأل الورشة عن سعر فحمات الفرامل الأصلية ومدة التركيب.",
                sortOrder = 1,
                createdAt = now - 90 * 60 * 1000L,
                updatedAt = now - 90 * 60 * 1000L
            )
        )

        val shopId = dao.insertIdea(
            IdeaEntity(
                title = "مشروع المتجر المحلي",
                createdAt = now - day,
                updatedAt = now - day,
                lastReviewedAt = now - day
            )
        )
        dao.insertItem(
            IdeaItemEntity(
                ideaId = shopId,
                type = IdeaItemType.TEXT,
                content = "فكرة لبيع المنتجات الحرفية وتوصيلها داخل الحي بتغليف بسيط وأنيق.",
                sortOrder = 0,
                createdAt = now - day,
                updatedAt = now - day
            )
        )

        val kitchenId = dao.insertIdea(
            IdeaEntity(
                title = "تطبيق الطبخ المنزلي",
                createdAt = now - 12 * day,
                updatedAt = now - 10 * day,
                lastReviewedAt = now - 10 * day
            )
        )
        dao.insertItem(
            IdeaItemEntity(
                ideaId = kitchenId,
                type = IdeaItemType.TEXT,
                content = "جمع الوصفات العائلية اليومية مع صور المكونات ومؤقت طبخ سهل يعمل بدون إنترنت.",
                sortOrder = 0,
                createdAt = now - 10 * day,
                updatedAt = now - 10 * day
            )
        )

        prefs.didSeedV1 = true
    }
}
