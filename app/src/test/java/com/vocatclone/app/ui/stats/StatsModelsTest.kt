package com.vocatclone.app.ui.stats

import com.vocatclone.app.data.local.entity.WordEntity
import com.vocatclone.app.ui.home.BookcaseUi
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsModelsTest {

    private fun millisDaysAgo(now: Calendar, daysAgo: Int): Long =
        (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }.timeInMillis

    @Test
    fun tinh_thong_ke_va_chuoi_ngay_on_tap_chinh_xac() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 27, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val words = listOf(
            WordEntity(id = 1, bookcaseId = 10, term = "a", isMastered = true, reviewCount = 3, lastReviewedAt = millisDaysAgo(now, 0)),
            WordEntity(id = 2, bookcaseId = 10, term = "b", isMastered = true, reviewCount = 2, lastReviewedAt = millisDaysAgo(now, 0)),
            WordEntity(id = 3, bookcaseId = 10, term = "c", isMastered = false, reviewCount = 4, lastReviewedAt = millisDaysAgo(now, 1)),
            WordEntity(id = 4, bookcaseId = 20, term = "d", isMastered = false, reviewCount = 1, lastReviewedAt = millisDaysAgo(now, 3)),
            WordEntity(id = 5, bookcaseId = 20, term = "e", isMastered = false, reviewCount = 0, lastReviewedAt = null)
        )
        val bookcases = listOf(
            BookcaseUi(10, "Set A", "English (US)", "Vietnamese", wordCount = 3, masteredCount = 2),
            BookcaseUi(20, "Set B", "English (US)", "Vietnamese", wordCount = 2, masteredCount = 0)
        )

        val stats = computeStudyStats(words, bookcases, now.timeInMillis)

        assertEquals(5, stats.totalWords)
        assertEquals(2, stats.masteredWords)
        assertEquals(3, stats.unmasteredWords)
        assertEquals(10, stats.totalReviews)
        assertEquals(2, stats.reviewedTodayCount)
        assertEquals(2, stats.streakDays) // hôm nay + hôm qua, ngày kia = 0 nên dừng ở 2
        assertEquals(7, stats.last7Days.size)
        assertEquals(2, stats.last7Days.last().count)
        assertEquals(1, stats.last7Days[5].count)
        assertEquals(1, stats.last7Days[3].count)
        assertEquals(2, stats.bookcases.size)
    }
}
