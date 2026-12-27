package com.vocatclone.app.ui.quiz

import com.vocatclone.app.ui.home.BookcaseUi
import com.vocatclone.app.ui.home.BookshelfUi
import org.junit.Assert.assertEquals
import org.junit.Test

/** Kiểm thử tính toán số từ / số câu hỏi trong phạm vi Quiz và chọn cặp mặt hỏi - mặt đáp. */
class QuizModelsTest {

    private val shelves = listOf(
        BookshelfUi(
            id = 1,
            name = "Shelf 1",
            bookcases = listOf(
                BookcaseUi(10, "Set A", "English (US)", "Vietnamese", wordCount = 10, masteredCount = 4),
                BookcaseUi(20, "Set B", "English (US)", "Vietnamese", wordCount = 5, masteredCount = 5)
            )
        )
    )

    @Test
    fun tinh_so_cau_hoi_theo_bo_tu_da_chon_va_bo_loc_Mastered() {
        val all = QuizSetupConfig(selectedBookcaseIds = setOf(10L, 20L))
        val countsAll = all.computeWordCounts(shelves)
        assertEquals(2, countsAll.selectedVocabularyCount)
        assertEquals(6, countsAll.unmasteredCount)
        assertEquals(9, countsAll.masteredCount)
        assertEquals(15, countsAll.matchingTotal)
        assertEquals(15, countsAll.questionCount)

        val onlyUnmastered = all.copy(includeMastered = false)
        assertEquals(6, onlyUnmastered.computeWordCounts(shelves).questionCount)

        val limited = all.copy(isLimitless = false, customLimit = 8)
        assertEquals(8, limited.computeWordCounts(shelves).questionCount)

        val clampedLimit = all.copy(isLimitless = false, customLimit = 999)
        assertEquals(15, clampedLimit.computeWordCounts(shelves).questionCount)
    }

    @Test
    fun chon_Quiz_Targets_luon_giu_mat_hoi_va_mat_dap_khac_nhau() {
        val initial = QuizSetupConfig(
            questionField = QuizWordField.WORD,
            answerField = QuizWordField.MEANING
        )
        // Bấm vào mặt đáp hiện tại -> đảo chiều hỏi/đáp
        val swapped = initial.withTargetClicked(QuizWordField.MEANING)
        assertEquals(QuizWordField.MEANING, swapped.questionField)
        assertEquals(QuizWordField.WORD, swapped.answerField)

        // Bấm vào trường thứ ba -> đổi mặt đáp sang trường đó, giữ nguyên mặt hỏi
        val third = initial.withTargetClicked(QuizWordField.EXAMPLE_ORIGINAL)
        assertEquals(QuizWordField.WORD, third.questionField)
        assertEquals(QuizWordField.EXAMPLE_ORIGINAL, third.answerField)
    }
}
