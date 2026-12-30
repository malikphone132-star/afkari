package com.afkari.app

import android.app.Application
import com.afkari.app.data.backup.BackupManager
import com.afkari.app.data.db.AfkariDatabase
import com.afkari.app.data.db.SeedData
import com.afkari.app.data.media.AudioPlayerManager
import com.afkari.app.data.media.AudioRecorderManager
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.prefs.AppPreferences
import com.afkari.app.data.repo.IdeaRepository
import com.afkari.app.reminder.ReminderNotificationHelper
import com.afkari.app.util.CrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AfkariApplication : Application() {
    lateinit var preferences: AppPreferences
        private set
    lateinit var database: AfkariDatabase
        private set
    lateinit var mediaStorage: MediaStorageManager
        private set
    lateinit var repository: IdeaRepository
        private set
    lateinit var audioPlayer: AudioPlayerManager
        private set
    lateinit var audioRecorder: AudioRecorderManager
        private set
    lateinit var backupManager: BackupManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)

        preferences = AppPreferences(this)
        database = AfkariDatabase.getInstance(this)
        mediaStorage = MediaStorageManager(this)
        repository = IdeaRepository(database.ideaDao(), mediaStorage)
        audioPlayer = AudioPlayerManager(mediaStorage)
        audioRecorder = AudioRecorderManager(this, mediaStorage)
        backupManager = BackupManager(this, database.ideaDao(), mediaStorage)

        ReminderNotificationHelper.ensureChannel(this)
        ReminderNotificationHelper.schedulePeriodicCheck(this)

        appScope.launch {
            runCatching {
                SeedData.seedIfFirstLaunch(database.ideaDao(), preferences)
            }.onFailure {
                CrashLogger.log(this@AfkariApplication, "SeedData", it)
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            mediaStorage.clearBitmapCache()
        }
    }
}
