package com.afkari.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.afkari.app.data.model.IdeaSortOrder
import com.afkari.app.reminder.ReminderHelper

enum class ThemeMode(val label: String) {
    LIGHT("نهاري"),
    DARK("ليلي"),
    SYSTEM("تلقائي")
}

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var didSeedV1: Boolean
        get() = prefs.getBoolean(KEY_DID_SEED_V1, false)
        set(value) { prefs.edit().putBoolean(KEY_DID_SEED_V1, value).apply() }

    var reminderThresholdDays: Int
        get() = prefs.getInt(KEY_REMINDER_DAYS, ReminderHelper.DEFAULT_THRESHOLD_DAYS)
            .coerceIn(1, 90)
        set(value) { prefs.edit().putInt(KEY_REMINDER_DAYS, value.coerceIn(1, 90)).apply() }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) { prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply() }

    var sortOrder: IdeaSortOrder
        get() {
            val raw = prefs.getString(KEY_SORT_ORDER, IdeaSortOrder.NEWEST.name)
            return runCatching { IdeaSortOrder.valueOf(raw ?: "") }
                .getOrDefault(IdeaSortOrder.NEWEST)
        }
        set(value) { prefs.edit().putString(KEY_SORT_ORDER, value.name).apply() }

    var themeMode: ThemeMode
        get() {
            val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
            return runCatching { ThemeMode.valueOf(raw ?: "") }
                .getOrDefault(ThemeMode.LIGHT)
        }
        set(value) { prefs.edit().putString(KEY_THEME_MODE, value.name).apply() }

    companion object {
        private const val PREFS_NAME = "afkari_prefs"
        private const val KEY_DID_SEED_V1 = "did_seed_v1"
        private const val KEY_REMINDER_DAYS = "reminder_threshold_days"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_SORT_ORDER = "sort_order"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
