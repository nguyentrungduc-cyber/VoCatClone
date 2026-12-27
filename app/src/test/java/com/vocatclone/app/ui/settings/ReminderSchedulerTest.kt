package com.vocatclone.app.ui.settings

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {

    @Test
    fun tinh_thoi_diem_nhac_hoc_trong_ngay_hoac_ngay_mai() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 27, 19, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // 20:00 chưa tới -> đặt lịch ngay hôm nay 27/12
        val sameDay = Calendar.getInstance().apply {
            timeInMillis = computeNextReminderMillis(20, 0, now.timeInMillis)
        }
        assertEquals(27, sameDay.get(Calendar.DAY_OF_MONTH))
        assertEquals(20, sameDay.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, sameDay.get(Calendar.MINUTE))

        // 18:00 đã qua -> tự động đẩy sang ngày mai 28/12
        val nextDay = Calendar.getInstance().apply {
            timeInMillis = computeNextReminderMillis(18, 0, now.timeInMillis)
        }
        assertEquals(28, nextDay.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, nextDay.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextDay.get(Calendar.MINUTE))
    }
}
