package com.vocatclone.app.ui.quiz

import com.vocatclone.app.ui.home.BookcaseUi
import com.vocatclone.app.ui.home.BookshelfUi

/**
 * 4 chế độ học và ôn tập trên tab Quiz, bám theo VoCat gốc:
 * - Nhóm Learning: [BLINKER] (xem và nghe lướt liên tục)
 * - Nhóm Quiz: [FLASH_CARD], [MULTIPLE_CHOICE], [DICTATION]
 */
enum class QuizMode(val displayName: String, val isLearningGroup: Boolean = false) {
    BLINKER("Blinker", isLearningGroup = true),
    FLASH_CARD("Flash Card"),
    MULTIPLE_CHOICE("Multiple Choice"),
    DICTATION("Dictation")
}

/** Thông tin tóm tắt của một bài Quiz đang làm dở để hiện nút "Continue..." và hộp thoại hỏi tiếp tục. */
data class QuizInProgressUi(
    val mode: QuizMode,
    /** Chuỗi thời gian hiển thị trên hộp thoại, ví dụ "10 mins ago" hoặc "Yesterday". */
    val savedTimeLabel: String
)

/** 4 tab cài đặt trước khi bắt đầu một lượt Quiz. */
enum class QuizSetupTab { SCOPE, VIEW, VOICE, OTHERS }

/** Phương thức chọn câu hỏi trong tab Scope. */
enum class QuizStudyMethod { CLASSIC, FSRS }

/** Thứ tự hỏi giữa mặt hỏi và mặt đáp trong Quiz Targets. */
enum class TargetOrderMode { SEQUENTIAL, RANDOM }

/** Thứ tự sắp xếp danh sách từ đưa vào lượt Quiz. */
enum class QuizSortOrder { LATEST, OLDEST, A_Z, Z_A, RANDOM }

/** Chế độ tự động đánh dấu đã thuộc/chưa thuộc theo kết quả trả lời (tab Others). */
enum class AutoMarkingMode { OFF, BY_ANSWER, FSRS }

/** Ký tự phân cách khi người dùng nhập nhiều đáp án ở chế độ Nghe Chép Chính Tả. */
enum class InputSeparator(val label: String, val hint: String) {
    ENTER("Enter", "Các giá trị được phân tách bằng phím Enter. Nhấn Enter ở ô trống để nộp bài."),
    COMMA("Dấu phẩy", "Các giá trị được phân tách bằng dấu phẩy. Nhấn Enter để nộp bài.")
}

/** Quy tắc chấm điểm khi một từ có nhiều nghĩa/từ đồng nghĩa ở chế độ Nghe Chép Chính Tả. */
enum class GradingRule(val label: String) {
    AT_LEAST_ONE("Một hoặc nhiều hơn"),
    MORE_THAN_HALF("Nhiều hơn một nửa"),
    ALL("Toàn bộ")
}

/**
 * Các trường dữ liệu của từ vựng có trong database (`WordEntity` + `WordMeaningEntity`)
 * dùng để chọn mặt hỏi/đáp (Scope), trường hiển thị (View) và trường đọc phát âm (Voice).
 *
 * (VoCat gốc còn có Gender, Derivative, Similar, Antonym nhưng database của nhóm không lưu các cột đó
 * nên lược bỏ để mọi tùy chọn trên giao diện đều khớp dữ liệu thật.)
 */
enum class QuizWordField(val canBeTarget: Boolean = true, val canBeSpoken: Boolean = true) {
    WORD,
    MEANING,
    PRONUNCIATION,
    PART_OF_SPEECH,
    EXAMPLE_ORIGINAL,
    EXAMPLE_TRANSLATION,
    SYNONYM,
    DESCRIPTION,
    IMAGE(canBeTarget = false, canBeSpoken = false)
}

/** Đối tượng đọc phát âm TTS trong tab Voice (ngoài các trường cụ thể của từ còn có Mặt hỏi / Mặt đáp). */
enum class QuizVoiceTarget {
    PROBLEM,
    ANSWER,
    WORD,
    MEANING,
    PRONUNCIATION,
    PART_OF_SPEECH,
    EXAMPLE_ORIGINAL,
    EXAMPLE_TRANSLATION,
    SYNONYM,
    DESCRIPTION
}

/** Gói dữ liệu khởi chạy một phiên làm bài (tiêu đề + cấu hình + danh sách thẻ). */
data class ActiveQuizSession(
    val title: String,
    val config: QuizSetupConfig,
    val cards: List<FlashcardItem>,
    val sourceLang: String = "English (US)"
)

/**
 * Toàn bộ cấu hình cho một lượt học / làm Quiz sau khi người dùng thiết lập xong ở `QuizSetupSheet`.
 * Khi bấm "Start N-Question Quiz", cấu hình này được truyền sang màn hình làm bài tương ứng.
 */
data class QuizSetupConfig(
    val mode: QuizMode = QuizMode.FLASH_CARD,
    // ----- Tab Scope -----
    val studyMethod: QuizStudyMethod = QuizStudyMethod.CLASSIC,
    val isLimitless: Boolean = true,
    val customLimit: Int = 20,
    /** Tập id các bộ từ vựng (`BookcaseEntity.id`, trên UI gọi là Vocabulary) được chọn để ôn. */
    val selectedBookcaseIds: Set<Long> = emptySet(),
    val questionField: QuizWordField = QuizWordField.WORD,
    val answerField: QuizWordField = QuizWordField.MEANING,
    val targetOrderMode: TargetOrderMode = TargetOrderMode.SEQUENTIAL,
    val includeUnmastered: Boolean = true,
    val includeMastered: Boolean = true,
    val sortOrder: QuizSortOrder = QuizSortOrder.RANDOM,
    // ----- Tab View -----
    val displayedFields: Set<QuizWordField> = DEFAULT_DISPLAYED_FIELDS,
    val showVocabularyName: Boolean = true,
    val keepImageAspectRatio: Boolean = false,
    val showPreviousCardAnswer: Boolean = true,
    // ----- Tab Voice -----
    val voiceTargets: Set<QuizVoiceTarget> = setOf(QuizVoiceTarget.ANSWER),
    val autoRead: Boolean = false,
    // ----- Tab Others -----
    val autoMarking: AutoMarkingMode = AutoMarkingMode.BY_ANSWER,
    val cheeringMessage: Boolean = true,
    // ----- Tùy chọn làm bài (Trắc nghiệm / Nghe chép chính tả) -----
    val autoNext: Boolean = true,
    val delaySeconds: Float = 1f,
    val showAnswer: Boolean = true,
    val strictMode: Boolean = false,
    val gradingRule: GradingRule = GradingRule.MORE_THAN_HALF,
    val separator: InputSeparator = InputSeparator.ENTER,
    val readOnSolved: Boolean = false
) {
    companion object {
        val DEFAULT_DISPLAYED_FIELDS = setOf(
            QuizWordField.WORD,
            QuizWordField.MEANING,
            QuizWordField.IMAGE
        )
    }
}

/** Danh sách phẳng tất cả bộ từ vựng đang có trong các tủ sách. */
fun List<BookshelfUi>.allBookcases(): List<BookcaseUi> = flatMap { it.bookcases }

/** Các bộ từ vựng đang nằm trong phạm vi được chọn của [config]. */
fun QuizSetupConfig.selectedBookcases(shelves: List<BookshelfUi>): List<BookcaseUi> =
    shelves.allBookcases().filter { it.id in selectedBookcaseIds }

/** Tổng số từ chưa thuộc và đã thuộc trong các bộ từ vựng đang được chọn. */
data class ScopeWordCounts(
    val selectedVocabularyCount: Int,
    val unmasteredCount: Int,
    val masteredCount: Int,
    val matchingTotal: Int,
    val questionCount: Int
)

/**
 * Tính số lượng từ khả dụng và số câu hỏi thực tế dựa trên các bộ từ đã chọn, bộ lọc Đã thuộc/Chưa thuộc
 * và giới hạn số câu (`isLimitless` / `customLimit`).
 */
fun QuizSetupConfig.computeWordCounts(shelves: List<BookshelfUi>): ScopeWordCounts {
    val chosen = selectedBookcases(shelves)
    val mastered = chosen.sumOf { it.masteredCount.coerceIn(0, it.wordCount) }
    val unmastered = chosen.sumOf { (it.wordCount - it.masteredCount).coerceAtLeast(0) }
    val matching = (if (includeUnmastered) unmastered else 0) +
        (if (includeMastered) mastered else 0)
    val questions = when {
        matching == 0 -> 0
        isLimitless -> matching
        else -> customLimit.coerceIn(1, matching)
    }
    return ScopeWordCounts(
        selectedVocabularyCount = chosen.size,
        unmasteredCount = unmastered,
        masteredCount = mastered,
        matchingTotal = matching,
        questionCount = questions
    )
}

/**
 * Chọn một trường trong mục Quiz Targets:
 * - Nếu bấm vào trường đang là mặt đáp (`answerField`) -> đổi chỗ mặt hỏi và mặt đáp.
 * - Nếu bấm vào trường khác mặt hỏi -> đặt trường đó làm mặt đáp mới.
 * Nhờ vậy luôn giữ đúng 1 mặt hỏi (`①`) và 1 mặt đáp (`✓`) khác nhau.
 */
fun QuizSetupConfig.withTargetClicked(field: QuizWordField): QuizSetupConfig {
    if (!field.canBeTarget) return this
    return when (field) {
        questionField -> copy(questionField = answerField, answerField = questionField)
        answerField -> copy(questionField = answerField, answerField = questionField)
        else -> copy(answerField = field)
    }
}
