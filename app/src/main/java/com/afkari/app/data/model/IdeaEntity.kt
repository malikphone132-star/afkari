package com.afkari.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ideas")
data class IdeaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = System.currentTimeMillis(),
    val reminderDismissedAt: Long? = null,
    val reminderEnabled: Boolean = true,
    val isPinned: Boolean = false
)
