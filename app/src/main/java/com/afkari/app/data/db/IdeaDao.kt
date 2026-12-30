package com.afkari.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface IdeaDao {

    @Transaction
    @Query("SELECT * FROM ideas ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllIdeasWithItems(): Flow<List<IdeaWithItems>>

    @Transaction
    @Query("SELECT * FROM ideas ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllIdeasWithItemsOnce(): List<IdeaWithItems>

    @Transaction
    @Query("SELECT * FROM ideas WHERE id = :ideaId LIMIT 1")
    fun observeIdeaWithItems(ideaId: Long): Flow<IdeaWithItems?>

    @Transaction
    @Query("SELECT * FROM ideas WHERE id = :ideaId LIMIT 1")
    suspend fun getIdeaWithItemsOnce(ideaId: Long): IdeaWithItems?

    @Query("SELECT * FROM ideas WHERE id = :ideaId LIMIT 1")
    suspend fun getIdeaById(ideaId: Long): IdeaEntity?

    @Query("SELECT COUNT(*) FROM ideas")
    suspend fun countIdeas(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdea(idea: IdeaEntity): Long

    @Update
    suspend fun updateIdea(idea: IdeaEntity)

    @Delete
    suspend fun deleteIdea(idea: IdeaEntity)

    @Query("DELETE FROM ideas WHERE id = :ideaId")
    suspend fun deleteIdeaById(ideaId: Long)

    @Query("UPDATE ideas SET title = :newTitle, updatedAt = :now WHERE id = :ideaId")
    suspend fun renameIdea(ideaId: Long, newTitle: String, now: Long)

    @Query("UPDATE ideas SET updatedAt = :now, lastReviewedAt = :now WHERE id = :ideaId")
    suspend fun touchIdea(ideaId: Long, now: Long)

    @Query("UPDATE ideas SET lastReviewedAt = :now, reminderDismissedAt = :now WHERE id = :ideaId")
    suspend fun markReviewed(ideaId: Long, now: Long)

    @Query("UPDATE ideas SET reminderDismissedAt = :now WHERE id = :ideaId")
    suspend fun dismissReminder(ideaId: Long, now: Long)

    @Query("UPDATE ideas SET reminderEnabled = :enabled, reminderDismissedAt = NULL WHERE id = :ideaId")
    suspend fun setReminderEnabled(ideaId: Long, enabled: Boolean)

    @Query("UPDATE ideas SET isPinned = :pinned WHERE id = :ideaId")
    suspend fun setPinned(ideaId: Long, pinned: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: IdeaItemEntity): Long

    @Update
    suspend fun updateItem(item: IdeaItemEntity)

    @Delete
    suspend fun deleteItem(item: IdeaItemEntity)

    @Query("SELECT * FROM idea_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemById(itemId: Long): IdeaItemEntity?

    @Query("SELECT * FROM idea_items WHERE ideaId = :ideaId")
    suspend fun getItemsForIdea(ideaId: Long): List<IdeaItemEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM idea_items WHERE ideaId = :ideaId")
    suspend fun nextSortOrder(ideaId: Long): Int

    @Query("UPDATE idea_items SET content = :content, updatedAt = :now WHERE id = :itemId")
    suspend fun updateItemContent(itemId: Long, content: String, now: Long)

    @Query("UPDATE idea_items SET displayName = :displayName, updatedAt = :now WHERE id = :itemId")
    suspend fun updateItemDisplayName(itemId: Long, displayName: String, now: Long)
}
