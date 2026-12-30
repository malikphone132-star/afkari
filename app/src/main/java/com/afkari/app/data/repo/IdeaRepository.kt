package com.afkari.app.data.repo

import android.net.Uri
import com.afkari.app.data.db.IdeaDao
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaItemType
import com.afkari.app.data.model.IdeaWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class IdeaRepository(
    private val dao: IdeaDao,
    val mediaStorage: MediaStorageManager
) {
    fun observeAllIdeas(): Flow<List<IdeaWithItems>> = dao.observeAllIdeasWithItems()

    fun observeIdea(ideaId: Long): Flow<IdeaWithItems?> = dao.observeIdeaWithItems(ideaId)

    suspend fun getIdeaOnce(ideaId: Long): IdeaWithItems? = withContext(Dispatchers.IO) {
        dao.getIdeaWithItemsOnce(ideaId)
    }

    suspend fun createIdea(title: String, initialNote: String? = null): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val safeTitle = title.trim().ifEmpty { "فكرة جديدة" }
        val ideaId = dao.insertIdea(
            IdeaEntity(
                title = safeTitle,
                createdAt = now,
                updatedAt = now,
                lastReviewedAt = now
            )
        )
        if (!initialNote.isNullOrBlank()) {
            dao.insertItem(
                IdeaItemEntity(
                    ideaId = ideaId,
                    type = IdeaItemType.TEXT,
                    content = initialNote.trim(),
                    sortOrder = 0,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        ideaId
    }

    suspend fun renameIdea(ideaId: Long, newTitle: String) = withContext(Dispatchers.IO) {
        val safeTitle = newTitle.trim()
        if (safeTitle.isEmpty()) return@withContext
        dao.renameIdea(ideaId, safeTitle, System.currentTimeMillis())
    }

    suspend fun deleteIdea(ideaId: Long) = withContext(Dispatchers.IO) {
        val items = dao.getItemsForIdea(ideaId)
        dao.deleteIdeaById(ideaId)
        items.forEach { item ->
            mediaStorage.deleteFileSafely(item.filePath)
        }
    }

    suspend fun dismissReminder(ideaId: Long) = withContext(Dispatchers.IO) {
        dao.dismissReminder(ideaId, System.currentTimeMillis())
    }

    suspend fun markReviewed(ideaId: Long) = withContext(Dispatchers.IO) {
        dao.markReviewed(ideaId, System.currentTimeMillis())
    }

    suspend fun setReminderEnabled(ideaId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.setReminderEnabled(ideaId, enabled)
    }

    suspend fun setPinned(ideaId: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setPinned(ideaId, pinned)
    }

    suspend fun addTextItem(ideaId: Long, text: String): Long = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext -1L
        val now = System.currentTimeMillis()
        val sort = dao.nextSortOrder(ideaId)
        val itemId = dao.insertItem(
            IdeaItemEntity(
                ideaId = ideaId,
                type = IdeaItemType.TEXT,
                content = clean,
                sortOrder = sort,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.touchIdea(ideaId, now)
        itemId
    }

    suspend fun updateTextItem(ideaId: Long, itemId: Long, text: String) = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        dao.updateItemContent(itemId, clean, now)
        dao.touchIdea(ideaId, now)
    }

    suspend fun renameItem(ideaId: Long, itemId: Long, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        dao.updateItemDisplayName(itemId, clean, now)
        dao.touchIdea(ideaId, now)
    }

    suspend fun addImageFromUri(ideaId: Long, uri: Uri, caption: String = "صورة مرفقة - معرض الصور"): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stored = mediaStorage.importImageFromUri(uri, caption)
                val now = System.currentTimeMillis()
                val sort = dao.nextSortOrder(ideaId)
                val id = dao.insertItem(
                    IdeaItemEntity(
                        ideaId = ideaId,
                        type = IdeaItemType.IMAGE,
                        filePath = stored.relativePath,
                        displayName = caption,
                        mimeType = stored.mimeType,
                        fileSizeBytes = stored.sizeBytes,
                        sortOrder = sort,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                dao.touchIdea(ideaId, now)
                id
            }
        }

    suspend fun addImageFromCameraFile(ideaId: Long, tempFile: File): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stored = mediaStorage.importCameraFile(tempFile)
                val now = System.currentTimeMillis()
                val sort = dao.nextSortOrder(ideaId)
                val id = dao.insertItem(
                    IdeaItemEntity(
                        ideaId = ideaId,
                        type = IdeaItemType.IMAGE,
                        filePath = stored.relativePath,
                        displayName = stored.displayName,
                        mimeType = stored.mimeType,
                        fileSizeBytes = stored.sizeBytes,
                        sortOrder = sort,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                dao.touchIdea(ideaId, now)
                id
            }
        }

    suspend fun addAudioFromFile(ideaId: Long, audioFile: File, elapsedMs: Long): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stored = mediaStorage.finalizeAudioFile(audioFile, elapsedMs)
                val now = System.currentTimeMillis()
                val sort = dao.nextSortOrder(ideaId)
                val id = dao.insertItem(
                    IdeaItemEntity(
                        ideaId = ideaId,
                        type = IdeaItemType.AUDIO,
                        filePath = stored.relativePath,
                        displayName = stored.displayName,
                        mimeType = stored.mimeType,
                        fileSizeBytes = stored.sizeBytes,
                        durationMs = stored.durationMs,
                        sortOrder = sort,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                dao.touchIdea(ideaId, now)
                id
            }
        }

    suspend fun addFileFromUri(ideaId: Long, uri: Uri): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stored = mediaStorage.importAttachmentFromUri(uri)
                val now = System.currentTimeMillis()
                val sort = dao.nextSortOrder(ideaId)
                val id = dao.insertItem(
                    IdeaItemEntity(
                        ideaId = ideaId,
                        type = IdeaItemType.FILE,
                        filePath = stored.relativePath,
                        displayName = stored.displayName,
                        mimeType = stored.mimeType,
                        fileSizeBytes = stored.sizeBytes,
                        sortOrder = sort,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                dao.touchIdea(ideaId, now)
                id
            }
        }

    suspend fun deleteItem(item: IdeaItemEntity) = withContext(Dispatchers.IO) {
        dao.deleteItem(item)
        mediaStorage.deleteFileSafely(item.filePath)
        dao.touchIdea(item.ideaId, System.currentTimeMillis())
    }
}
