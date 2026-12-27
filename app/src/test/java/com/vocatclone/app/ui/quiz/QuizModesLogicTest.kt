package com.vocatclone.app.ui.quiz

import java.text.Normalizer
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizModesLogicTest {

    private val pool = listOf(
        FlashcardItem("bottle", "cái chai"),
        FlashcardItem("love", "yêu"),
        FlashcardItem("cat", "mèo"),
        FlashcardItem("dog", "chó"),
        FlashcardItem("bird", "chim")
    )

    @Test
    fun flashcard_lat_the_va_dieu_huong_khong_trung_cau_sai() {
        var state = FlashcardDeckState(pool.take(3))
        assertFalse(state.revealed)

        state = state.flip()
        assertTrue(state.revealed)

        // Đánh dấu thẻ 0 là chưa thuộc -> sang thẻ 1 và tự úp mặt thẻ
        state = state.mark(known = false)
        assertEquals(1, state.index)
        assertFalse(state.revealed)
        assertEquals(listOf(pool[0]), state.wrongCards())

        // Quay lại thẻ 0 và sửa thành đã thuộc -> không còn trong danh sách sai
        state = state.goTo(0).mark(known = true)
        assertEquals(1, state.index)
        assertTrue(state.wrongCards().isEmpty())

        // Đi hết bộ thẻ
        state = state.mark(known = false).mark(known = true)
        assertTrue(state.isFinished)
        assertEquals(listOf(pool[1]), state.wrongCards())
    }

    @Test
    fun trac_nghiem_sinh_dap_an_nhieu_du_so_luong_va_khong_trung_nghia() {
        val target = pool.first()
        val withDuplicate = pool + FlashcardItem("flask", "cái chai") + FlashcardItem("empty", "")

        val options = buildMultipleChoiceOptions(target, withDuplicate, maxChoices = 4, random = Random(42))
        assertEquals(4, options.size)
        assertTrue(options.any { it.meaning == target.meaning })
        assertEquals(4, options.map { it.meaning }.distinct().size)

        // Khi bộ từ ít hơn 4 nghĩa khác nhau vẫn hoạt động không lỗi
        val smallOptions = buildMultipleChoiceOptions(target, pool.take(2), maxChoices = 4, random = Random(1))
        assertEquals(2, smallOptions.size)
        assertTrue(smallOptions.any { it.meaning == target.meaning })
    }

    @Test
    fun trac_nghiem_cham_diem_dung_ngay_lan_dau() {
        val deck = pool.take(3)
        val answers = mapOf(
            0 to setOf("cái chai"),          // Đúng ngay lần đầu
            1 to setOf("mèo", "yêu"),        // Chọn sai trước rồi mới đúng -> tính sai
            2 to setOf("chó")                // Chưa chọn đúng
        )
        val wrong = evaluateMultipleChoiceWrong(deck, answers)
        assertEquals(listOf(deck[1], deck[2]), wrong)
    }

    @Test
    fun chinh_ta_tach_va_chuan_hoa_tieng_viet() {
        assertEquals(listOf("rèm cửa", "màn"), splitDictationItems(" rèm cửa ; màn , "))

        val nfd = Normalizer.normalize("mèo", Normalizer.Form.NFD)
        assertEquals(
            normalizeDictationText("  MÈO  ", strict = false),
            normalizeDictationText(nfd, strict = false)
        )
        assertFalse(normalizeDictationText("Mèo", strict = true) == normalizeDictationText("mèo", strict = true))
    }

    @Test
    fun chinh_ta_cham_diem_theo_cac_quy_tac() {
        val answer = "rèm cửa, màn"

        assertTrue(gradeDictationAnswer(listOf("màn"), answer, strict = false, rule = GradingRule.AT_LEAST_ONE))
        assertFalse(gradeDictationAnswer(listOf("màn"), answer, strict = false, rule = GradingRule.MORE_THAN_HALF))
        assertTrue(gradeDictationAnswer(listOf("rèm cửa", "màn"), answer, strict = false, rule = GradingRule.ALL))

        // Chế độ nghiêm khắc: dư đáp án sai hoặc sai hoa/thường bị tính sai
        assertFalse(gradeDictationAnswer(listOf("rèm cửa", "sai"), answer, strict = true, rule = GradingRule.AT_LEAST_ONE))
        assertFalse(gradeDictationAnswer(listOf("MÀN"), answer, strict = true, rule = GradingRule.AT_LEAST_ONE))
    }
}
