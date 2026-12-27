package com.vocatclone.app.ui.stats

import com.vocatclone.app.data.local.entity.WordEntity
import com.vocatclone.app.ui.home.BookcaseUi
import java.util.Calendar

data class DailyReviewStat(
    val dayLabel: String,
    val dayKey: Int,
    val count: Int
)

data class BookcaseProgressUi(
    val bookcaseId: Long,
    val name: String,
    val mastered: Int,
    val total: Int
)

data class StudyStatsUi(
    val totalWords: Int = 0,
    val masteredWords: Int = 0,
    val unmasteredWords: Int = 0,
    val totalReviews: Int = 0,
    val reviewedTodayCount: Int = 0,
    val streakDays: Int = 0,
    val last7Days: List<DailyReviewStat> = emptyList(),
    val bookcases: List<BookcaseProgressUi> = emptyList()
)

private fun dayKeyOf(millis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) * 10_000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
}

private fun shortDayLabel(cal: Calendar): String = when (cal.get(Calendar.DAY_OF_WEEK)) {
    Calendar.SUNDAY -> "CN"
    Calendar.MONDAY -> "T2"
    Calendar.TUESDAY -> "T3"
    Calendar.WEDNESDAY -> "T4"
    Calendar.THURSDAY -> "T5"
    Calendar.FRIDAY -> "T6"
    else -> "T7"
}

/** Tính toàn bộ số liệu thống kê và biểu đồ 7 ngày từ danh sách từ trong Room. */
fun computeStudyStats(
    words: List<WordEntity>,
    bookcases: List<BookcaseUi>,
    nowMillis: Long = System.currentTimeMillis()
): StudyStatsUi {
    val totalWords = words.size
    val masteredWords = words.count { it.isMastered }
    val unmasteredWords = (totalWords - masteredWords).coerceAtLeast(0)
    val totalReviews = words.sumOf { it.reviewCount.coerceAtLeast(0) }

    val reviewedCountsByDay = words
        .mapNotNull { it.lastReviewedAt }
        .groupingBy { dayKeyOf(it) }
        .eachCount()

    val last7Days = (6 downTo 0).map { daysAgo ->
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val key = dayKeyOf(cal.timeInMillis)
        DailyReviewStat(
            dayLabel = if (daysAgo == 0) "Nay" else shortDayLabel(cal),
            dayKey = key,
            count = reviewedCountsByDay[key] ?: 0
        )
    }

    val reviewedTodayCount = last7Days.lastOrNull()?.count ?: 0

    // Tính chuỗi ngày liên tiếp có ôn tập (tính lùi từ hôm nay)
    var streakDays = 0
    val streakCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    while (true) {
        val key = dayKeyOf(streakCal.timeInMillis)
        if ((reviewedCountsByDay[key] ?: 0) > 0) {
            streakDays++
            streakCal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            break
        }
    }

    val bookcaseProgress = bookcases
        .sortedByDescending { it.wordCount }
        .map { bc ->
            BookcaseProgressUi(
                bookcaseId = bc.id,
                name = bc.name,
                mastered = bc.masteredCount.coerceIn(0, bc.wordCount),
                total = bc.wordCount
            )
        }

    return StudyStatsUi(
        totalWords = totalWords,
        masteredWords = masteredWords,
        unmasteredWords = unmasteredWords,
        totalReviews = totalReviews,
        reviewedTodayCount = reviewedTodayCount,
        streakDays = streakDays,
        last7Days = last7Days,
        bookcases = bookcaseProgress
    )
}
