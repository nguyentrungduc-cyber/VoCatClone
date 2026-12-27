package com.vocatclone.app.ui.quiz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vocatclone.app.data.local.AppDatabase
import com.vocatclone.app.data.repository.AuthRepository
import com.vocatclone.app.data.repository.BookshelfRepository
import com.vocatclone.app.ui.home.BookshelfUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Hộp thoại đang mở trên tab Quiz (mỗi thời điểm chỉ mở tối đa một hộp thoại). */
sealed interface QuizDialogState {
    data object None : QuizDialogState
    /** Đang có bài làm dở mà người dùng bấm mở chế độ mới -> hỏi Xóa làm mới hay Tải lại bài cũ. */
    data class AskOverwriteInProgress(val requestedMode: QuizMode) : QuizDialogState
    /** Hộp thoại 4 tab cài đặt phạm vi và tùy chọn trước khi bắt đầu lượt học / làm Quiz. */
    data object Setup : QuizDialogState
}

/**
 * State cho tab Quiz: lấy danh sách Tủ sách / Bộ từ vựng thật của tài khoản đang đăng nhập để
 * người dùng chọn phạm vi (`Quiz Scope`) và tính chính xác số câu hỏi khả dụng.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val auth = AuthRepository()
    private val shelfRepo = BookshelfRepository(db)

    val shelves: StateFlow<List<BookshelfUi>> = auth.uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else shelfRepo.observeShelves(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _config = MutableStateFlow(QuizSetupConfig())
    val config: StateFlow<QuizSetupConfig> = _config.asStateFlow()

    private val _dialog = MutableStateFlow<QuizDialogState>(QuizDialogState.None)
    val dialog: StateFlow<QuizDialogState> = _dialog.asStateFlow()

    /** Bài Quiz đang làm dở (sẽ được các màn Flashcard / Trắc nghiệm / Chính tả cập nhật khi lưu giữa chừng). */
    private val _inProgress = MutableStateFlow<QuizInProgressUi?>(null)
    val inProgress: StateFlow<QuizInProgressUi?> = _inProgress.asStateFlow()

    private var initializedSelection = false

    init {
        // Mặc định chọn toàn bộ bộ từ vựng của user trong lần đầu tải xong danh sách.
        viewModelScope.launch {
            shelves.collect { currentShelves ->
                val validIds = currentShelves.allBookcases().map { it.id }.toSet()
                _config.update { old ->
                    val kept = old.selectedBookcaseIds.intersect(validIds)
                    if (!initializedSelection && validIds.isNotEmpty()) {
                        initializedSelection = true
                        old.copy(selectedBookcaseIds = validIds)
                    } else {
                        old.copy(selectedBookcaseIds = kept)
                    }
                }
            }
        }
    }

    /** Người dùng bấm một trong 4 chế độ trên màn hình tab Quiz. */
    fun onModeSelected(mode: QuizMode) {
        if (!mode.isLearningGroup && _inProgress.value != null) {
            _dialog.value = QuizDialogState.AskOverwriteInProgress(mode)
        } else {
            openSetup(mode)
        }
    }

    /** Xóa bài làm dở cũ và mở hộp thoại cài đặt cho [mode] mới. */
    fun discardInProgressAndOpenSetup(mode: QuizMode) {
        _inProgress.value = null
        openSetup(mode)
    }

    private fun openSetup(mode: QuizMode) {
        val allIds = shelves.value.allBookcases().map { it.id }.toSet()
        _config.update { old ->
            val selected = old.selectedBookcaseIds.ifEmpty { allIds }
            old.copy(mode = mode, selectedBookcaseIds = selected)
        }
        _dialog.value = QuizDialogState.Setup
    }

    fun updateConfig(newConfig: QuizSetupConfig) {
        _config.value = newConfig
    }

    /** Đặt lại phạm vi về toàn bộ bộ từ vựng đang có của người dùng. */
    fun resetScope() {
        val allIds = shelves.value.allBookcases().map { it.id }.toSet()
        _config.update { it.copy(selectedBookcaseIds = allIds, includeUnmastered = true, includeMastered = true) }
    }

    fun dismissDialog() {
        _dialog.value = QuizDialogState.None
    }
}
