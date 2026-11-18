package com.vocatclone.app.ui.quiz

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Bản ghi lịch sử rút gọn dùng cho tầng thuật toán Kotlin thuần (không phụ thuộc Room / Android SDK),
 * giúp kiểm thử đơn vị và chạy mô phỏng (simulation) trực tiếp trên JVM.
 */
data class ReviewAttempt(
    val wordId: Long,
    val isCorrect: Boolean,
    val reviewedAtMillis: Long
)

/**
 * Bộ máy Trắc nghiệm thích ứng (Adaptive Quiz Engine) viết bằng Kotlin thuần:
 * - **Tầng A**: Ước lượng độ khó cá nhân `d in (0, 1)` bằng Làm mịn Laplace + Suy giảm mũ theo thời gian.
 * - **Tầng B**: Chọn câu hỏi bằng Lấy mẫu có trọng số không hoàn lại (Efraimidis–Spirakis, `O(N log N)`).
 * - **Tầng C**: Sinh đáp án nhiễu thông minh dựa trên lọc nghĩa trùng, khớp từ loại và khoảng cách Levenshtein.
 */
object AdaptiveQuizEngine {

    /** Nửa đời suy giảm trí nhớ / lịch sử làm bài: sau 7 ngày sức nặng của 1 lần làm bài giảm còn 1/2. */
    const val DEFAULT_HALF_LIFE_DAYS = 7.0

    /** Bậc khuếch đại trọng số `w = d^gamma` khi bốc thăm câu hỏi (gamma = 3 ưu tiên rõ rệt từ hay sai nhưng vẫn giữ xác suất dương cho từ dễ). */
    const val DEFAULT_FOCUS_GAMMA = 3.0

    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val EPSILON_WEIGHT = 1e-6

    // ===================================================================================
    // Tầng A: Ước lượng độ khó cá nhân d in (0, 1)
    // ===================================================================================

    /**
     * Tính độ khó `d in (0, 1)` của một từ đối với người dùng tại thời điểm [nowMillis]:
     * - Mỗi lần trả lời cách hiện tại `deltaDays` ngày có trọng số suy giảm `w_i = 2^(-deltaDays / halfLifeDays)`.
     * - Cộng tổng trọng số các lần sai (`W_wrong`) và các lần đúng (`W_correct`).
     * - Làm mịn Laplace (+1 lần sai ảo, +1 lần đúng ảo):
     *   `d = (W_wrong + 1) / (W_wrong + W_correct + 2)`
     *   + Từ mới chưa hỏi lần nào (cold start): `d = 1 / 2 = 0.5`.
     *   + Hỏi 1 lần vừa trả lời đúng: `d = 1 / 3 ≈ 0.333`.
     *   + Sai liên tiếp nhiều lần gần đây: `d -> 1.0`.
     */
    fun computeDifficulty(
        attempts: List<ReviewAttempt>,
        nowMillis: Long,
        halfLifeDays: Double = DEFAULT_HALF_LIFE_DAYS
    ): Double {
        require(halfLifeDays > 0.0) { "halfLifeDays phải dương" }
        var weightedWrong = 0.0
        var weightedCorrect = 0.0

        for (attempt in attempts) {
            val deltaDays = max(0L, nowMillis - attempt.reviewedAtMillis) / MILLIS_PER_DAY
            val decayWeight = 2.0.pow(-deltaDays / halfLifeDays)
            if (attempt.isCorrect) {
                weightedCorrect += decayWeight
            } else {
                weightedWrong += decayWeight
            }
        }
        return (weightedWrong + 1.0) / (weightedWrong + weightedCorrect + 2.0)
    }

    // ===================================================================================
    // Tầng B: Lấy mẫu có trọng số không hoàn lại (Efraimidis–Spirakis, O(N log N))
    // ===================================================================================

    /**
     * Chọn [count] phần tử không hoàn lại từ [items] theo trọng số `weight(item) = d^gamma`.
     *
     * Sử dụng thuật toán khóa mũ của Efraimidis & Spirakis (2006) trên miền logarit:
     * với mỗi phần tử `j` có trọng số `w_j > 0`, sinh `u_j ~ Uniform(0, 1)` và tính khóa
     * `k_j = ln(u_j) / w_j` (tương đương `u_j^(1 / w_j)` nhưng không bị tràn dưới số thực dấu phẩy động).
     * Chọn `count` phần tử có `k_j` lớn nhất -> độ phức tạp thời gian `O(N log N)`, bộ nhớ `O(N)`.
     */
    fun <T> selectWeightedWithoutReplacement(
        items: List<T>,
        count: Int,
        weightOf: (T) -> Double,
        random: Random = Random.Default
    ): List<T> {
        if (count <= 0 || items.isEmpty()) return emptyList()
        if (count >= items.size) {
            // Vẫn sắp thứ tự ưu tiên từ khó lên trước theo khóa ngẫu nhiên có trọng số
            return items
                .map { item -> item to exponentialKey(weightOf(item), random) }
                .sortedByDescending { it.second }
                .map { it.first }
        }
        return items
            .map { item -> item to exponentialKey(weightOf(item), random) }
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
    }

    /**
     * Chọn danh sách câu hỏi thích ứng từ [candidates] dựa trên lịch sử [attemptsByWordId].
     */
    fun <T> selectQuestionsAdaptive(
        candidates: List<T>,
        count: Int,
        wordIdOf: (T) -> Long,
        isMasteredOf: (T) -> Boolean = { false },
        attemptsByWordId: Map<Long, List<ReviewAttempt>>,
        nowMillis: Long,
        halfLifeDays: Double = DEFAULT_HALF_LIFE_DAYS,
        focusGamma: Double = DEFAULT_FOCUS_GAMMA,
        random: Random = Random.Default
    ): List<T> = selectWeightedWithoutReplacement(
        items = candidates,
        count = count,
        weightOf = { item ->
            val logs = attemptsByWordId[wordIdOf(item)].orEmpty()
            val baseDifficulty = if (logs.isEmpty() && isMasteredOf(item)) {
                // Từ đã được người dùng đánh dấu thuộc tay nhưng chưa có log thì ưu tiên thấp hơn từ mới
                0.25
            } else {
                computeDifficulty(logs, nowMillis, halfLifeDays)
            }
            baseDifficulty.pow(focusGamma).coerceAtLeast(EPSILON_WEIGHT)
        },
        random = random
    )

    private fun exponentialKey(rawWeight: Double, random: Random): Double {
        val weight = rawWeight.coerceAtLeast(EPSILON_WEIGHT)
        // Tránh u = 0 tuyệt đối vì ln(0) = -Infinity
        val u = random.nextDouble(from = 1e-12, until = 1.0)
        return ln(u) / weight
    }

    // ===================================================================================
    // Tầng C: Khoảng cách chỉnh sửa Levenshtein & Đáp án nhiễu thông minh
    // ===================================================================================

    /**
     * Khoảng cách chỉnh sửa Levenshtein (số phép thêm, xóa, thay ký tự tối thiểu để biến [a] thành [b]).
     * Tối ưu quy hoạch động mảng cuộn 1 chiều: thời gian `O(|a| * |b|)`, bộ nhớ `O(min(|a|, |b|))`.
     */
    fun levenshteinDistance(a: String, b: String): Int {
        val s1 = a.trim().lowercase()
        val s2 = b.trim().lowercase()
        if (s1 == s2) return 0
        if (s1.isEmpty()) return s2.length
        if (s2.isEmpty()) return s1.length

        // Giữ chuỗi ngắn hơn làm cột để tiết kiệm bộ nhớ O(min(m, n))
        val (shortStr, longStr) = if (s1.length <= s2.length) s1 to s2 else s2 to s1
        val cols = shortStr.length
        val prev = IntArray(cols + 1) { it }
        val curr = IntArray(cols + 1)

        for (i in 1..longStr.length) {
            curr[0] = i
            val cLong = longStr[i - 1]
            for (j in 1..cols) {
                val cost = if (cLong == shortStr[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            System.arraycopy(curr, 0, prev, 0, cols + 1)
        }
        return prev[cols]
    }

    /** Tách tập các nghĩa đơn lẻ đã chuẩn hóa của một thẻ để phát hiện trùng nghĩa ở từ đa nghĩa. */
    fun normalizedMeaningSet(rawMeaning: String): Set<String> =
        rawMeaning
            .split(',', ';', '/')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

    /**
     * Điểm tương đồng `in [0, 1]` giữa từ ứng viên [candidate] và đáp án đúng [target]:
     * - Cùng từ loại (`type`): +0.40
     * - Độ gần mặt chữ theo Levenshtein chuẩn hóa: tối đa +0.45
     * - Độ gần chiều dài từ gốc: tối đa +0.15
     */
    fun distractorSimilarityScore(target: FlashcardItem, candidate: FlashcardItem): Double {
        val w1 = target.word.trim().lowercase()
        val w2 = candidate.word.trim().lowercase()
        val maxLen = max(w1.length, w2.length).coerceAtLeast(1)

        val editSim = 1.0 - (levenshteinDistance(w1, w2).toDouble() / maxLen)
        val lenSim = 1.0 - (abs(w1.length - w2.length).toDouble() / maxLen)
        val samePos = target.type.isNotBlank() &&
            target.type.trim().equals(candidate.type.trim(), ignoreCase = true)
        val posBonus = if (samePos) 0.40 else 0.0

        return (posBonus + 0.45 * editSim + 0.15 * lenSim).coerceIn(0.0, 1.0)
    }

    /**
     * Sinh danh sách lựa chọn cho một câu Trắc nghiệm ở chế độ Thích ứng:
     * 1. Loại bỏ mọi ứng viên có từ gốc trùng [target] hoặc có **bất kỳ nghĩa đơn lẻ nào** giao với tập nghĩa của [target].
     * 2. Khử trùng nghĩa giữa các ứng viên nhiễu với nhau.
     * 3. Chấm điểm tương đồng (từ loại + Levenshtein + độ dài), cộng nhiễu nhỏ `0..0.05` để phá hòa tự nhiên,
     *    lấy `maxChoices - 1` đáp án nhiễu có điểm cao nhất rồi trộn vị trí với [target].
     */
    fun buildSmartMultipleChoiceOptions(
        target: FlashcardItem,
        pool: List<FlashcardItem>,
        maxChoices: Int = 4,
        random: Random = Random.Default
    ): List<FlashcardItem> {
        val needed = (maxChoices - 1).coerceAtLeast(0)
        if (needed == 0) return listOf(target)

        val targetWordKey = target.word.trim().lowercase()
        val targetMeanings = normalizedMeaningSet(target.meaning)

        val seenDisplayMeanings = mutableSetOf(target.meaning.trim().lowercase())
        val validCandidates = mutableListOf<FlashcardItem>()

        for (candidate in pool) {
            if (candidate.meaning.isBlank()) continue
            if (candidate.word.trim().lowercase() == targetWordKey) continue
            val candidateMeanings = normalizedMeaningSet(candidate.meaning)
            if (candidateMeanings.isEmpty()) continue
            // Không lấy từ có chung bất kỳ nghĩa nào với từ đang hỏi (tránh bẫy trùng nghĩa)
            if (candidateMeanings.any { it in targetMeanings }) continue
            val displayKey = candidate.meaning.trim().lowercase()
            if (!seenDisplayMeanings.add(displayKey)) continue
            validCandidates.add(candidate)
        }

        val distractors = validCandidates
            .map { candidate ->
                val jitter = random.nextDouble(0.0, 0.05)
                candidate to (distractorSimilarityScore(target, candidate) + jitter)
            }
            .sortedByDescending { it.second }
            .take(needed)
            .map { it.first }

        return (distractors + target).shuffled(random)
    }
}
