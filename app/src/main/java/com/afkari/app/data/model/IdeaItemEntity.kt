package com.afkari.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object IdeaItemType {
    const val TEXT = "TEXT"
    const val IMAGE = "IMAGE"
    const val AUDIO = "AUDIO"
    const val FILE = "FILE"
}

@Entity(
    tableName = "idea_items",
    foreignKeys = [
        ForeignKey(
            entity = IdeaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ideaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ideaId"])]
)
data class IdeaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ideaId: Long,
    val type: String,
    val content: String = "",
    val filePath: String? = null,
    val displayName: String? = null,
    val mimeType: String? = null,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
