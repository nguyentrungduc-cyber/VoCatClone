package com.vocatclone.app.ui.quiz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vocatclone.app.data.local.AppDatabase
import com.vocatclone.app.data.local.entity.WordWithMeanings
import com.vocatclone.app.data.repository.AuthRepository
import com.vocatclone.app.data.repository.BookshelfRepository
import com.vocatclone.app.data.repository.WordRepository
import com.vocatclone.app.ui.home.BookcaseUi
import com.vocatclone.app.ui.home.BookshelfUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
 * Nếu chưa có dữ liệu trong Room thì tự động dùng bộ từ vựng mẫu (`sampleCards`) để demo ngay.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val auth = AuthRepository()
    private val shelfRepo = BookshelfRepository(db)
    private val wordRepo = WordRepository(db)
    private val wordDao = db.wordDao()
    private val reviewLogDao = db.reviewLogDao()

    private val realShelves: StateFlow<List<BookshelfUi>> = auth.uidFlow
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else shelfRepo.observeShelves(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val shelves: StateFlow<List<BookshelfUi>> = realShelves
        .map { current -> if (current.allBookcases().isEmpty()) DEMO_SHELVES else current }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DEMO_SHELVES)

    private val _config = MutableStateFlow(QuizSetupConfig(selectedBookcaseIds = setOf(DEMO_BOOKCASE_ID)))
    val config: StateFlow<QuizSetupConfig> = _config.asStateFlow()

    private val _dialog = MutableStateFlow<QuizDialogState>(QuizDialogState.None)
    val dialog: StateFlow<QuizDialogState> = _dialog.asStateFlow()

    /** Bài Quiz đang làm dở (sẽ được các màn Flashcard / Trắc nghiệm / Chính tả cập nhật khi lưu giữa chừng). */
    private val _inProgress = MutableStateFlow<QuizInProgressUi?>(null)
    val inProgress: StateFlow<QuizInProgressUi?> = _inProgress.asStateFlow()

    private var initializedSelection = false

    init {
        // Mặc định chọn toàn bộ bộ từ vựng thật của user khi tải xong; nếu chưa có thì giữ demo.
        viewModelScope.launch {
            realShelves.collect { currentReal ->
                val validIds = currentReal.allBookcases().map { it.id }.toSet()
                _config.update { old ->
                    if (validIds.isNotEmpty()) {
                        val kept = old.selectedBookcaseIds.intersect(validIds)
                        if (!initializedSelection) {
                            initializedSelection = true
                            old.copy(selectedBookcaseIds = validIds)
                        } else {
                            old.copy(selectedBookcaseIds = kept)
                        }
                    } else {
                        old.copy(selectedBookcaseIds = setOf(DEMO_BOOKCASE_ID))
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

    /** Chuẩn bị danh sách thẻ (lấy từ Room hoặc fallback `sampleCards`) rồi gọi [onReady]. */
    fun startQuiz(finalConfig: QuizSetupConfig, onReady: (ActiveQuizSession) -> Unit) {
        viewModelScope.launch {
            val currentReal = realShelves.value
            val useDemo = currentReal.allBookcases().isEmpty() || DEMO_BOOKCASE_ID in finalConfig.selectedBookcaseIds
            if (useDemo) {
                val demoCards = applyOrderAndLimit(sampleCards, finalConfig)
                onReady(ActiveQuizSession(title = DEMO_BOOKCASE_NAME, config = finalConfig, cards = demoCards))
                return@launch
            }

            val chosenBookcases = finalConfig.selectedBookcases(currentReal)
            val title = when (chosenBookcases.size) {
                0 -> DEMO_BOOKCASE_NAME
                1 -> chosenBookcases.first().name
                else -> "${chosenBookcases.size} bộ từ vựng"
            }
            val sourceLang = chosenBookcases.firstOrNull()?.sourceLang ?: "English (US)"

            val rawWords = finalConfig.selectedBookcaseIds.flatMap { bookcaseId ->
                wordDao.getByBookcase(bookcaseId).first()
            }.filter { item ->
                (item.word.isMastered && finalConfig.includeMastered) ||
                    (!item.word.isMastered && finalConfig.includeUnmastered)
            }

            val allScopedCards = rawWords.map { it.toFlashcardItem() }
            val desiredCount = if (finalConfig.isLimitless) {
                rawWords.size
            } else {
                finalConfig.customLimit.coerceAtLeast(1)
            }

            val selectedWords = if (finalConfig.studyMethod == QuizStudyMethod.FSRS && rawWords.isNotEmpty()) {
                // Chế độ Thích ứng (Adaptive): tính độ khó d từ bảng review_logs và bốc câu theo trọng số
                val now = System.currentTimeMillis()
                val attemptsByWord = rawWords
                    .map { it.word.id }
                    .chunked(SQLITE_IN_CLAUSE_LIMIT)
                    .flatMap { chunk -> reviewLogDao.getByWordIds(chunk) }
                    .groupBy(
                        keySelector = { it.wordId },
                        valueTransform = { ReviewAttempt(it.wordId, it.isCorrect, it.reviewedAt) }
                    )
                AdaptiveQuizEngine.selectQuestionsAdaptive(
                    candidates = rawWords,
                    count = desiredCount,
                    wordIdOf = { it.word.id },
                    isMasteredOf = { it.word.isMastered },
                    attemptsByWordId = attemptsByWord,
                    nowMillis = now
                )
            } else {
                when (finalConfig.sortOrder) {
                    QuizSortOrder.LATEST -> rawWords.sortedByDescending { it.word.createdAt }
                    QuizSortOrder.OLDEST -> rawWords.sortedBy { it.word.createdAt }
                    QuizSortOrder.A_Z -> rawWords.sortedBy { it.word.term.lowercase() }
                    QuizSortOrder.Z_A -> rawWords.sortedByDescending { it.word.term.lowercase() }
                    QuizSortOrder.RANDOM -> rawWords.shuffled()
                }.take(desiredCount)
            }

            val cards = selectedWords.map { it.toFlashcardItem() }.ifEmpty { sampleCards }
            val pool = allScopedCards.ifEmpty { cards }
            onReady(
                ActiveQuizSession(
                    title = title,
                    config = finalConfig,
                    cards = cards,
                    sourceLang = sourceLang,
                    distractorPool = pool
                )
            )
        }
    }

    fun toggleMastered(wordId: Long) {
        if (wordId <= 0L) return
        viewModelScope.launch { wordDao.toggleMastered(wordId) }
    }

    fun setMastered(wordId: Long, mastered: Boolean) {
        if (wordId <= 0L) return
        viewModelScope.launch { wordDao.setMastered(wordId, mastered) }
    }

    fun recordSessionReviews(
        results: Map<Long, Boolean>,
        updateMastered: Boolean,
        quizMode: QuizMode = QuizMode.MULTIPLE_CHOICE
    ) {
        val valid = results.filterKeys { it > 0L }
        if (valid.isEmpty()) return
        viewModelScope.launch {
            runCatching { wordRepo.recordSessionReviews(valid, updateMastered, quizMode = quizMode.name) }
        }
    }

    private fun applyOrderAndLimit(cards: List<FlashcardItem>, config: QuizSetupConfig): List<FlashcardItem> {
        val ordered = when (config.sortOrder) {
            QuizSortOrder.LATEST, QuizSortOrder.OLDEST -> cards
            QuizSortOrder.A_Z -> cards.sortedBy { it.word.lowercase() }
            QuizSortOrder.Z_A -> cards.sortedByDescending { it.word.lowercase() }
            QuizSortOrder.RANDOM -> cards.shuffled()
        }
        return if (config.isLimitless) ordered else ordered.take(config.customLimit.coerceAtLeast(1))
    }

    private fun WordWithMeanings.toFlashcardItem(): FlashcardItem = FlashcardItem(
        word = word.term,
        meaning = sortedMeanings.joinToString(", ") { it.meaning },
        phonetic = word.pronunciation.orEmpty(),
        type = word.partOfSpeech.orEmpty(),
        synonyms = word.synonym
            ?.split(',', ';')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty(),
        id = word.id,
        isMastered = word.isMastered
    )

    private companion object {
        const val SQLITE_IN_CLAUSE_LIMIT = 500
        const val DEMO_BOOKCASE_ID = -1L
        const val DEMO_BOOKCASE_NAME = "Từ vựng mẫu"
        val DEMO_SHELVES = listOf(
            BookshelfUi(
                id = -1L,
                name = "Demo",
                bookcases = listOf(
                    BookcaseUi(
                        id = DEMO_BOOKCASE_ID,
                        name = DEMO_BOOKCASE_NAME,
                        sourceLang = "English (US)",
                        targetLang = "Vietnamese",
                        wordCount = sampleCards.size,
                        masteredCount = 0
                    )
                )
            )
        )
    }
}
