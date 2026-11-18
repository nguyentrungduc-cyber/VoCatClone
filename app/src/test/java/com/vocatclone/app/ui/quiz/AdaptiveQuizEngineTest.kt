package com.vocatclone.app.ui.quiz

import java.io.File
import kotlin.math.min
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kiểm thử đơn vị cho [AdaptiveQuizEngine] (Tầng A, B, C) và mô phỏng định lượng (Monte-Carlo Simulation)
 * so sánh chiến lược chọn câu hỏi Ngẫu nhiên (Classic) với Thích ứng (Adaptive).
 */
class AdaptiveQuizEngineTest {

    private val dayMs = 86_400_000L
    private val now = 1_800_000_000_000L

    @Test
    fun tang_A_do_kho_Laplace_va_suy_giam_thoi_gian_khop_cong_thuc_toan() {
        // 1. Khởi đầu lạnh (chưa có lịch sử) -> d = 0.5
        assertEquals(0.5, AdaptiveQuizEngine.computeDifficulty(emptyList(), now), 1e-6)

        // 2. Vừa hỏi 1 lần và trả lời đúng (delta = 0 -> w = 1) -> d = (0 + 1) / (0 + 1 + 2) = 1/3
        val oneRecentCorrect = listOf(ReviewAttempt(1L, isCorrect = true, reviewedAtMillis = now))
        assertEquals(1.0 / 3.0, AdaptiveQuizEngine.computeDifficulty(oneRecentCorrect, now), 1e-6)

        // 3. Sai liên tiếp 4 lần gần đây -> d = (4 + 1) / (4 + 0 + 2) = 5/6 ≈ 0.8333
        val fourRecentWrongs = List(4) { ReviewAttempt(1L, isCorrect = false, reviewedAtMillis = now) }
        assertEquals(5.0 / 6.0, AdaptiveQuizEngine.computeDifficulty(fourRecentWrongs, now), 1e-6)

        // 4. Suy giảm theo thời gian: sai cách đây 14 ngày (2 nửa đời) chỉ còn sức nặng 1/4 = 0.25
        val wrongTwoWeeksAgo = listOf(ReviewAttempt(1L, isCorrect = false, reviewedAtMillis = now - 14 * dayMs))
        assertEquals(1.25 / 2.25, AdaptiveQuizEngine.computeDifficulty(wrongTwoWeeksAgo, now), 1e-6)
    }

    @Test
    fun tang_B_lay_mau_co_trong_so_uu_tien_tu_kho_hon_han_tu_de_va_khong_trung_lap() {
        val rng = Random(42)
        val candidates = (1L..10L).toList()
        // Từ 1 và 2 rất hay sai (5 lần sai gần đây); từ 3..10 đã thuộc vững (5 lần đúng gần đây)
        val history = candidates.associateWith { id ->
            val correct = id > 2L
            List(5) { ReviewAttempt(id, isCorrect = correct, reviewedAtMillis = now) }
        }

        var hardAppearances = 0
        val trials = 500
        repeat(trials) {
            val picked = AdaptiveQuizEngine.selectQuestionsAdaptive(
                candidates = candidates,
                count = 3,
                wordIdOf = { it },
                attemptsByWordId = history,
                nowMillis = now,
                random = rng
            )
            assertEquals(3, picked.distinct().size)
            hardAppearances += picked.count { it == 1L || it == 2L }
        }

        // Nếu bốc ngẫu nhiên đều 3/10 câu thì kỳ vọng số từ khó (2 từ) trong 500 lượt là 500 * 3 * (2/10) = 300.
        // Với lấy mẫu thích ứng, hai từ khó phải xuất hiện vượt trội (> 750 lần trên tổng tối đa 1000).
        assertTrue("Từ khó phải được ưu tiên hỏi nhiều hơn hẳn (thực tế: $hardAppearances)", hardAppearances > 750)
    }

    @Test
    fun tang_C_khoang_cach_Levenshtein_va_dap_an_nhieu_loc_trung_nghia_da_nghia() {
        assertEquals(0, AdaptiveQuizEngine.levenshteinDistance("cook", "COOK"))
        assertEquals(1, AdaptiveQuizEngine.levenshteinDistance("cook", "book"))
        assertEquals(2, AdaptiveQuizEngine.levenshteinDistance("cook", "cooker"))

        val target = FlashcardItem(word = "cook", meaning = "nấu ăn, đầu bếp", type = "verb", id = 1L)
        val pool = listOf(
            target,
            // Trùng một nghĩa đơn lẻ "đầu bếp" -> PHẢI bị loại để không gây bẫy đáp án đúng kép
            FlashcardItem(word = "chef", meaning = "đầu bếp, bếp trưởng", type = "noun", id = 2L),
            // Các động từ có mặt chữ gần "cook"
            FlashcardItem(word = "look", meaning = "nhìn, xem", type = "verb", id = 3L),
            FlashcardItem(word = "book", meaning = "đặt chỗ", type = "verb", id = 4L),
            FlashcardItem(word = "hook", meaning = "móc vào", type = "verb", id = 5L),
            // Từ rất xa cả mặt chữ lẫn từ loại
            FlashcardItem(word = "extraordinary", meaning = "phi thường", type = "adjective", id = 6L),
            FlashcardItem(word = "refrigerator", meaning = "tủ lạnh", type = "noun", id = 7L)
        )

        val options = AdaptiveQuizEngine.buildSmartMultipleChoiceOptions(
            target = target,
            pool = pool,
            maxChoices = 4,
            random = Random(7)
        )

        assertEquals(4, options.size)
        assertTrue(options.any { it.id == 1L })
        assertFalse("Không được chọn từ trùng nghĩa đơn lẻ ('chef')", options.any { it.id == 2L })
        // Ba đáp án nhiễu phải là nhóm động từ gần mặt chữ (look, book, hook) thay vì từ dài khác loại
        val distractorIds = options.filter { it.id != 1L }.map { it.id }.toSet()
        assertEquals(setOf(3L, 4L, 5L), distractorIds)
    }

    @Test
    fun mo_phong_dinh_luong_100_tu_so_sanh_Classic_Random_va_Adaptive_Quiz() {
        // Bộ 100 từ theo kịch bản thực tế: 70 từ dễ/quen (p0 = 0.90) và 30 từ mới/khó hay sai (p0 = 0.25)
        val totalWords = 100
        val hardIds = (1L..30L).toSet()
        val allIds = (1L..totalWords.toLong()).toList()
        val questionsPerSession = 20
        val totalSessions = 25
        val learners = 200
        val masteryThreshold = 0.85

        data class SimStats(
            val hardQuestionSharePercent: Double,
            val masteredBySession: List<Double>,
            val recallBySession: List<Double>,
            val sessionsToMaster50PctHard: Double
        )

        fun simulateStrategy(adaptive: Boolean): SimStats {
            val rng = Random(20261228)
            var totalHardAsked = 0
            var totalAsked = 0
            val sumMasteredPerSession = DoubleArray(totalSessions + 1)
            val sumHardRecallPerSession = DoubleArray(totalSessions + 1)
            var sumSessionsTo50Pct = 0.0

            repeat(learners) {
                val recallProb = allIds.associateWith { id -> if (id in hardIds) 0.25 else 0.90 }.toMutableMap()
                val logs = mutableMapOf<Long, MutableList<ReviewAttempt>>()
                var reached50Session: Int? = null

                sumMasteredPerSession[0] += hardIds.count { recallProb.getValue(it) >= masteryThreshold }
                sumHardRecallPerSession[0] += hardIds.map { recallProb.getValue(it) }.average()

                for (session in 1..totalSessions) {
                    // Mỗi phiên ôn tập cách nhau 12 giờ
                    val sessionTime = now + session * (dayMs / 2)
                    val chosen = if (adaptive) {
                        AdaptiveQuizEngine.selectQuestionsAdaptive(
                            candidates = allIds,
                            count = questionsPerSession,
                            wordIdOf = { it },
                            attemptsByWordId = logs,
                            nowMillis = sessionTime,
                            random = rng
                        )
                    } else {
                        allIds.shuffled(rng).take(questionsPerSession)
                    }

                    for (wordId in chosen) {
                        totalAsked++
                        if (wordId in hardIds) totalHardAsked++
                        val p = recallProb.getValue(wordId)
                        val correct = rng.nextDouble() < p
                        logs.getOrPut(wordId) { mutableListOf() }
                            .add(ReviewAttempt(wordId, correct, sessionTime))

                        // Mô hình học tăng dần theo Active Recall + phản hồi đáp án tức thời (4-5 lần gặp đạt >= 0.85)
                        val gain = if (correct) 0.22 else 0.32
                        recallProb[wordId] = min(0.98, p + gain * (1.0 - p))
                    }

                    val masteredHardNow = hardIds.count { recallProb.getValue(it) >= masteryThreshold }
                    if (reached50Session == null && masteredHardNow >= 15) { // 15/30 = 50% nhóm từ khó
                        reached50Session = session
                    }
                    sumMasteredPerSession[session] += masteredHardNow
                    sumHardRecallPerSession[session] += hardIds.map { recallProb.getValue(it) }.average()
                }
                sumSessionsTo50Pct += (reached50Session ?: (totalSessions + 1)).toDouble()
            }

            return SimStats(
                hardQuestionSharePercent = 100.0 * totalHardAsked / totalAsked,
                masteredBySession = sumMasteredPerSession.map { it / learners },
                recallBySession = sumHardRecallPerSession.map { 100.0 * it / learners },
                sessionsToMaster50PctHard = sumSessionsTo50Pct / learners
            )
        }

        val classic = simulateStrategy(adaptive = false)
        val adaptive = simulateStrategy(adaptive = true)

        // Ghi báo cáo số liệu thực nghiệm ra build/reports để phục vụ vẽ biểu đồ & báo cáo Chương 5
        runCatching {
            val reportDir = File("build/reports").apply { mkdirs() }
            File(reportDir, "adaptive_simulation_metrics.txt").writeText(
                buildString {
                    appendLine("=== MONTE-CARLO SIMULATION (N=$learners learners, 100 words: 70 easy + 30 hard, ${totalSessions}x$questionsPerSession questions) ===")
                    appendLine("Classic  | HardShare=%.2f%% | Mastered@10=%.2f | Mastered@15=%.2f | Mastered@20=%.2f | Mastered@25=%.2f | HardRecall@15=%.2f%% | HardRecall@25=%.2f%% | SessionsTo50Pct=%.2f".format(
                        classic.hardQuestionSharePercent,
                        classic.masteredBySession[10], classic.masteredBySession[15],
                        classic.masteredBySession[20], classic.masteredBySession[25],
                        classic.recallBySession[15], classic.recallBySession[25],
                        classic.sessionsToMaster50PctHard
                    ))
                    appendLine("Adaptive | HardShare=%.2f%% | Mastered@10=%.2f | Mastered@15=%.2f | Mastered@20=%.2f | Mastered@25=%.2f | HardRecall@15=%.2f%% | HardRecall@25=%.2f%% | SessionsTo50Pct=%.2f".format(
                        adaptive.hardQuestionSharePercent,
                        adaptive.masteredBySession[10], adaptive.masteredBySession[15],
                        adaptive.masteredBySession[20], adaptive.masteredBySession[25],
                        adaptive.recallBySession[15], adaptive.recallBySession[25],
                        adaptive.sessionsToMaster50PctHard
                    ))
                    appendLine("SESSION_CURVE_CSV:session,classic_mastered,adaptive_mastered,classic_recall,adaptive_recall")
                    for (s in 0..totalSessions) {
                        appendLine("%d,%.3f,%.3f,%.3f,%.3f".format(
                            s,
                            classic.masteredBySession[s],
                            adaptive.masteredBySession[s],
                            classic.recallBySession[s],
                            adaptive.recallBySession[s]
                        ))
                    }
                }
            )
        }

        // Kiểm chứng định lượng: Adaptive phải dồn tỷ trọng câu hỏi vào nhóm 30 từ khó cao hơn hẳn 30% của Random,
        // và giúp số từ khó đạt ngưỡng thuộc (>= 0.85) sau 15, 20, 25 phiên vượt trội rõ rệt.
        assertTrue(adaptive.hardQuestionSharePercent > classic.hardQuestionSharePercent + 13.0)
        assertTrue(adaptive.masteredBySession[15] > classic.masteredBySession[15] + 7.0)
        assertTrue(adaptive.masteredBySession[20] > classic.masteredBySession[20] + 9.0)
        assertTrue(adaptive.sessionsToMaster50PctHard < classic.sessionsToMaster50PctHard - 5.0)
    }
}
