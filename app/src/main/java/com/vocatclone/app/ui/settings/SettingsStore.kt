package com.vocatclone.app.ui.settings

import android.content.Context
import androidx.core.content.edit

data class AppSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val autoSyncEnabled: Boolean = true,
    val syncWifiOnly: Boolean = true,
    val lastBackupAt: Long? = null,
    val lastSyncAt: Long? = null
)

/** Lưu cấu hình Settings (nhắc học, backup, đồng bộ) vào SharedPreferences. */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
        reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
        reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
        autoSyncEnabled = prefs.getBoolean(KEY_AUTO_SYNC, true),
        syncWifiOnly = prefs.getBoolean(KEY_SYNC_WIFI_ONLY, true),
        lastBackupAt = prefs.getLong(KEY_LAST_BACKUP_AT, -1L).takeIf { it > 0L },
        lastSyncAt = prefs.getLong(KEY_LAST_SYNC_AT, -1L).takeIf { it > 0L }
    )

    fun saveReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
            putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
        }
    }

    fun saveSyncOptions(autoSync: Boolean, wifiOnly: Boolean) {
        prefs.edit {
            putBoolean(KEY_AUTO_SYNC, autoSync)
            putBoolean(KEY_SYNC_WIFI_ONLY, wifiOnly)
        }
    }

    fun setLastBackupAt(millis: Long) {
        prefs.edit { putLong(KEY_LAST_BACKUP_AT, millis) }
    }

    fun setLastSyncAt(millis: Long) {
        prefs.edit { putLong(KEY_LAST_SYNC_AT, millis) }
    }

    private companion object {
        const val PREFS_NAME = "vocat_settings"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_REMINDER_MINUTE = "reminder_minute"
        const val KEY_AUTO_SYNC = "auto_sync"
        const val KEY_SYNC_WIFI_ONLY = "sync_wifi_only"
        const val KEY_LAST_BACKUP_AT = "last_backup_at"
        const val KEY_LAST_SYNC_AT = "last_sync_at"
    }
}
