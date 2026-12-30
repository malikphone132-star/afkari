package com.afkari.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity

@Database(
    entities = [IdeaEntity::class, IdeaItemEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AfkariDatabase : RoomDatabase() {
    abstract fun ideaDao(): IdeaDao

    companion object {
        private const val DB_NAME = "afkari_local.db"

        @Volatile
        private var instance: AfkariDatabase? = null

        fun getInstance(context: Context): AfkariDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AfkariDatabase::class.java,
                    DB_NAME
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys=ON;")
                        }
                    })
                    .build()
                    .also { instance = it }
            }
        }
    }
}
