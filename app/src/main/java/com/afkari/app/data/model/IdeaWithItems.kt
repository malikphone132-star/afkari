package com.afkari.app.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class IdeaWithItems(
    @Embedded val idea: IdeaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ideaId"
    )
    val items: List<IdeaItemEntity>
) {
    val sortedItems: List<IdeaItemEntity>
        get() = items.sortedWith(compareBy<IdeaItemEntity> { it.sortOrder }.thenBy { it.createdAt })

    val previewText: String
        get() = sortedItems
            .firstOrNull { it.type == IdeaItemType.TEXT && it.content.isNotBlank() }
            ?.content
            ?.replace('\n', ' ')
            ?.trim()
            ?: ""

    val firstImageItem: IdeaItemEntity?
        get() = sortedItems.firstOrNull { it.type == IdeaItemType.IMAGE && !it.filePath.isNullOrBlank() }

    val firstAudioItem: IdeaItemEntity?
        get() = sortedItems.firstOrNull { it.type == IdeaItemType.AUDIO && !it.filePath.isNullOrBlank() }

    val textCount: Int get() = items.count { it.type == IdeaItemType.TEXT }
    val imageCount: Int get() = items.count { it.type == IdeaItemType.IMAGE }
    val audioCount: Int get() = items.count { it.type == IdeaItemType.AUDIO }
    val fileCount: Int get() = items.count { it.type == IdeaItemType.FILE }

    val totalSizeBytes: Long get() = items.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
}
