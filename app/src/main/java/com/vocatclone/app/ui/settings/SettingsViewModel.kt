package com.vocatclone.app.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vocatclone.app.data.backup.BackupManager
import com.vocatclone.app.data.local.AppDatabase
import com.vocatclone.app.data.repository.AuthRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val userEmail: String? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val store = SettingsStore(appContext)
    private val db = AppDatabase.getInstance(appContext)
    private val auth = AuthRepository()

    private val _state = MutableStateFlow(
        SettingsUiState(
            settings = store.load(),
            userEmail = auth.currentUser?.email
        )
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.userFlow.collect { user ->
                _state.update { old -> old.copy(userEmail = user?.email) }
            }
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        val current = _state.value.settings
        store.saveReminder(enabled, current.reminderHour, current.reminderMinute)
        if (enabled) {
            ReminderScheduler.scheduleDaily(appContext, current.reminderHour, current.reminderMinute)
        } else {
            ReminderScheduler.cancel(appContext)
        }
        val msg = if (enabled) {
            "Đã bật nhắc học lúc %02d:%02d hằng ngày".format(current.reminderHour, current.reminderMinute)
        } else {
            "Đã tắt nhắc học hằng ngày"
        }
        _state.update { it.copy(settings = store.load(), statusMessage = msg) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val current = _state.value.settings
        store.saveReminder(current.reminderEnabled, hour, minute)
        if (current.reminderEnabled) {
            ReminderScheduler.scheduleDaily(appContext, hour, minute)
        }
        _state.update {
            it.copy(
                settings = store.load(),
                statusMessage = "Đã đặt giờ nhắc học: %02d:%02d".format(hour, minute)
            )
        }
    }

    fun sendTestNotification() {
        val shown = ReminderScheduler.showNotification(appContext)
        val msg = if (shown) {
            "Đã gửi thông báo nhắc học thử"
        } else {
            "Chưa có quyền thông báo (hãy cấp quyền Thông báo cho ứng dụng)"
        }
        _state.update { it.copy(statusMessage = msg) }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        val current = _state.value.settings
        store.saveSyncOptions(enabled, current.syncWifiOnly)
        _state.update { it.copy(settings = store.load()) }
    }

    fun setSyncWifiOnly(wifiOnly: Boolean) {
        val current = _state.value.settings
        store.saveSyncOptions(current.autoSyncEnabled, wifiOnly)
        _state.update { it.copy(settings = store.load()) }
    }

    fun exportBackup(uri: Uri) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _state.update { it.copy(statusMessage = "Vui lòng đăng nhập trước khi sao lưu dữ liệu") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val result = runCatching {
                val backup = withContext(Dispatchers.IO) { BackupManager.exportToJson(db, uid) }
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(backup.json.toByteArray(Charsets.UTF_8))
                    } ?: error("Không mở được tệp đích")
                }
                val now = System.currentTimeMillis()
                store.setLastBackupAt(now)
                backup.stats
            }
            _state.update {
                it.copy(
                    isBusy = false,
                    settings = store.load(),
                    statusMessage = result.fold(
                        onSuccess = { s -> "Đã sao lưu ${s.wordCount} từ (${s.bookcaseCount} bộ từ vựng)" },
                        onFailure = { e -> "Sao lưu thất bại: ${e.message ?: "Lỗi không xác định"}" }
                    )
                )
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _state.update { it.copy(statusMessage = "Vui lòng đăng nhập trước khi khôi phục dữ liệu") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val result = runCatching {
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Không đọc được tệp sao lưu")
                }
                withContext(Dispatchers.IO) { BackupManager.restoreFromJson(db, uid, raw) }
            }
            _state.update {
                it.copy(
                    isBusy = false,
                    statusMessage = result.fold(
                        onSuccess = { s -> "Đã khôi phục ${s.wordCount} từ mới (${s.bookcaseCount} bộ từ mới)" },
                        onFailure = { e -> "Khôi phục thất bại: ${e.message ?: "Tệp không hợp lệ"}" }
                    )
                )
            }
        }
    }

    fun syncNow() {
        val user = auth.currentUser
        val uid = user?.uid
        val email = user?.email
        if (uid == null) {
            _state.update { it.copy(statusMessage = "Vui lòng đăng nhập để đồng bộ dữ liệu") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            val result = runCatching {
                val backup = withContext(Dispatchers.IO) { BackupManager.exportToJson(db, uid) }
                withContext(Dispatchers.IO) {
                    val file = File(appContext.filesDir, "sync_snapshot_$uid.json")
                    file.writeText(backup.json, Charsets.UTF_8)
                }
                store.setLastSyncAt(System.currentTimeMillis())
                backup.stats
            }
            _state.update {
                it.copy(
                    isBusy = false,
                    settings = store.load(),
                    statusMessage = result.fold(
                        onSuccess = { s -> "Đã đồng bộ ${s.wordCount} từ cho ${email ?: "tài khoản hiện tại"}" },
                        onFailure = { e -> "Đồng bộ thất bại: ${e.message ?: "Lỗi không xác định"}" }
                    )
                )
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(statusMessage = null) }
    }
}
