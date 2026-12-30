package com.afkari.app.util

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-only crash logger. Writes the most recent uncaught exception to app-private
 * storage so nothing ever leaves the device and the user can inspect stability locally.
 */
object CrashLogger {
    private const val LOG_FILE_NAME = "crash_log.txt"
    private const val MAX_LOG_BYTES = 64 * 1024L

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                log(appContext, "Crash on thread ${thread.name}", throwable)
            } catch (_: Throwable) {
                // Never throw inside uncaught exception handler
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun log(context: Context, tag: String, throwable: Throwable) {
        runCatching {
            val file = File(context.filesDir, LOG_FILE_NAME)
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val entry = "=== [$ts] $tag ===\n$sw\n"
            val existing = if (file.exists()) file.readText() else ""
            val combined = (entry + existing)
            val trimmed = if (combined.length > MAX_LOG_BYTES) {
                combined.take(MAX_LOG_BYTES.toInt())
            } else {
                combined
            }
            file.writeText(trimmed)
        }
    }

    fun readLog(context: Context): String {
        return runCatching {
            val file = File(context.filesDir, LOG_FILE_NAME)
            if (file.exists()) file.readText().trim() else ""
        }.getOrDefault("")
    }

    fun clearLog(context: Context) {
        runCatching {
            val file = File(context.filesDir, LOG_FILE_NAME)
            if (file.exists()) file.delete()
        }
    }
}
