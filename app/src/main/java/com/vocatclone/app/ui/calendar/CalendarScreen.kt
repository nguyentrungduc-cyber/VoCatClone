package com.vocatclone.app.ui.calendar

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocatclone.app.ui.components.CatMascot
import com.vocatclone.app.ui.components.MainTab
import com.vocatclone.app.ui.components.VoCatBottomBar
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import java.util.Calendar
import java.util.Locale

/** Chế độ hiển thị của tab Lịch: Từ vựng / Trắc nghiệm. */
enum class CalendarMode(val label: String) {
    WORD("Từ vựng"),
    QUIZ("Trắc nghiệm")
}

/** Khóa ngày dạng yyyyMMdd (dùng Calendar thay java.time để tương thích minSdk = 24). */
data class CalendarDayKey(
    val year: Int,
    val month: Int, // 0..11 (theo Calendar.MONTH)
    val day: Int    // 1..31
) {
    fun toCompactInt(): Int = year * 10_000 + (month + 1) * 100 + day

    companion object {
        fun today(): CalendarDayKey {
            val cal = Calendar.getInstance()
            return CalendarDayKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH),
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

/** Dữ liệu UI cho 1 từ hiển thị theo dạng timeline bên dưới Lịch. */
data class CalendarWordUi(
    val id: Long,
    val term: String,
    val bookcaseName: String,
    val partOfSpeech: String? = null,
    val meanings: List<String>,
    val synonyms: List<String> = emptyList(),
    val timeLabel: String, // ví dụ "17:45"
    val isMastered: Boolean = false
)

/** Dữ liệu UI cho 1 lượt làm Quiz hiển thị bên dưới Lịch. */
data class CalendarQuizHistoryUi(
    val id: Long,
    val bookcaseName: String,
    val modeName: String,
    val score: Int,
    val total: Int,
    val timeLabel: String
)

/**
 * Màn hình Lịch (tab Lịch) điều chỉnh bám sát giao diện VoCat tiếng Việt:
 * 1. TopBar: `< 2026.12 >` bên trái | toggle `[Từ vựng | Trắc nghiệm]` bên phải
 * 2. Lưới lịch: `CN, Th 2..Th 6, Th 7` (CN & Th 7 màu hồng), ngày chọn viền hồng bo góc + badge số góc dưới phải
 * 3. Thanh công cụ: mèo `CatMascot` bám đường kẻ bên trái + 4 nút (thu gọn/mở rộng, về hôm nay, bộ lọc, menu 3 chấm)
 * 4. Danh sách dạng timeline: cột trái có icon cá + giờ + đường kẻ dọc nối các từ; cột phải có tên bộ từ,
 *    nút dấu chân (đã thuộc/chưa thuộc), nút loa phát âm, từ vựng, chip viền cho loại từ/nghĩa và mục `Từ đồng nghĩa`.
 */
@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    wordCountsByDay: Map<Int, Int> = emptyMap(),
    quizCountsByDay: Map<Int, Int> = emptyMap(),
    wordsForSelectedDay: List<CalendarWordUi> = emptyList(),
    quizzesForSelectedDay: List<CalendarQuizHistoryUi> = emptyList(),
    initialYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    initialMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    initialSelectedDay: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    onDaySelected: (CalendarDayKey) -> Unit = {},
    onWordClick: (Long) -> Unit = {},
    onToggleMastered: (Long) -> Unit = {},
    onSpeakWord: (String) -> Unit = {},
    onFilterClick: () -> Unit = {},
    onStartQuizForDay: (CalendarDayKey) -> Unit = {},
    onShuffleDayWords: (CalendarDayKey) -> Unit = {},
    onQuizHistoryClick: (Long) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    var mode by rememberSaveable { mutableStateOf(CalendarMode.WORD) }
    var currentYear by rememberSaveable { mutableIntStateOf(initialYear) }
    var currentMonth by rememberSaveable { mutableIntStateOf(initialMonth) } // 0..11
    var selectedDay by rememberSaveable { mutableIntStateOf(initialSelectedDay) }
    var isMonthExpanded by rememberSaveable { mutableStateOf(true) }
    var meaningsVisible by rememberSaveable { mutableStateOf(true) }

    val selectedKey = CalendarDayKey(currentYear, currentMonth, selectedDay)
    val activeCounts = if (mode == CalendarMode.WORD) wordCountsByDay else quizCountsByDay

    val monthCells = remember(currentYear, currentMonth) {
        buildMonthCells(currentYear, currentMonth)
    }
    val weekCells = remember(monthCells, selectedDay) {
        val index = monthCells.indexOfFirst { it == selectedDay }.coerceAtLeast(0)
        val rowStart = (index / 7) * 7
        monthCells.subList(rowStart, (rowStart + 7).coerceAtMost(monthCells.size))
    }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        currentYear = cal.get(Calendar.YEAR)
        currentMonth = cal.get(Calendar.MONTH)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        selectedDay = selectedDay.coerceAtMost(maxDay)
        onDaySelected(CalendarDayKey(currentYear, currentMonth, selectedDay))
    }

    fun jumpToToday() {
        val today = CalendarDayKey.today()
        currentYear = today.year
        currentMonth = today.month
        selectedDay = today.day
        onDaySelected(today)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // 1. TopBar
        CalendarTopBar(
            year = currentYear,
            month = currentMonth,
            selectedMode = mode,
            onPrevMonth = { shiftMonth(-1) },
            onNextMonth = { shiftMonth(1) },
            onModeChange = { mode = it }
        )

        Spacer(Modifier.height(6.dp))

        // 2. Nhãn thứ (CN, Th 2..Th 7) + Lưới lịch
        WeekdayHeader()
        Spacer(Modifier.height(6.dp))

        val rows = if (isMonthExpanded) monthCells.chunked(7) else listOf(weekCells)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            rows.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val count = if (day != null) {
                            activeCounts[CalendarDayKey(currentYear, currentMonth, day).toCompactInt()] ?: 0
                        } else 0

                        CalendarDayCell(
                            day = day,
                            count = count,
                            isSelected = day == selectedDay,
                            onClick = {
                                if (day != null) {
                                    selectedDay = day
                                    onDaySelected(CalendarDayKey(currentYear, currentMonth, day))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 3. Thanh công cụ có mèo Mascot đè lên đường kẻ ngang
        CalendarDividerToolbar(
            mode = mode,
            isMonthExpanded = isMonthExpanded,
            meaningsVisible = meaningsVisible,
            onToggleExpand = { isMonthExpanded = !isMonthExpanded },
            onTodayClick = ::jumpToToday,
            onFilterClick = onFilterClick,
            onToggleMeanings = { meaningsVisible = !meaningsVisible },
            onShuffleClick = { onShuffleDayWords(selectedKey) },
            onStartQuizClick = { onStartQuizForDay(selectedKey) }
        )

        // 4. Danh sách dữ liệu bên dưới
        when (mode) {
            CalendarMode.WORD -> {
                if (wordsForSelectedDay.isEmpty()) {
                    CalendarEmptyState(
                        message = "Chưa có từ nào được thêm ngày $selectedDay/${currentMonth + 1}/$currentYear"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp)
                    ) {
                        itemsIndexed(wordsForSelectedDay, key = { _, item -> item.id }) { index, item ->
                            TimelineWordRow(
                                item = item,
                                meaningsVisible = meaningsVisible,
                                isLast = index == wordsForSelectedDay.lastIndex,
                                onClick = { onWordClick(item.id) },
                                onToggleMastered = { onToggleMastered(item.id) },
                                onSpeakClick = { onSpeakWord(item.term) }
                            )
                        }
                    }
                }
            }

            CalendarMode.QUIZ -> {
                if (quizzesForSelectedDay.isEmpty()) {
                    CalendarEmptyState(
                        message = "Chưa có lịch sử trắc nghiệm ngày $selectedDay/${currentMonth + 1}/$currentYear"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(quizzesForSelectedDay, key = { _, item -> item.id }) { _, history ->
                            CalendarQuizHistoryCard(
                                item = history,
                                onClick = { onQuizHistoryClick(history.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarTopBar(
    year: Int,
    month: Int,
    selectedMode: CalendarMode,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onModeChange: (CalendarMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val monthText = String.format(Locale.US, "%d.%02d", year, month + 1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevMonth, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Tháng trước",
                    tint = colors.onBackground
                )
            }
            Text(
                text = monthText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp
                ),
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = onNextMonth, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Tháng sau",
                    tint = colors.onBackground
                )
            }
        }

        // Toggle pill: Từ vựng | Trắc nghiệm (chỉnh padding gọn để không bị cắt chữ)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceVariant.copy(alpha = 0.7f)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                CalendarMode.entries.forEach { item ->
                    val selected = item == selectedMode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) colors.surface else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onModeChange(item) }
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) colors.primary else colors.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val colors = MaterialTheme.colorScheme
    val days = listOf("CN", "Th 2", "Th 3", "Th 4", "Th 5", "Th 6", "Th 7")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        days.forEachIndexed { index, label ->
            val isWeekend = index == 0 || index == 6
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = if (isWeekend) colors.tertiary else colors.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int?,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val cellShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .aspectRatio(1.06f)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clickable(enabled = day != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (day != null) {
            // Ô ngày (viền hồng bo góc khi đang chọn)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isSelected) {
                            Modifier.border(BorderStroke(1.8.dp, colors.tertiary), cellShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 18.sp
                    ),
                    color = colors.onSurface
                )
            }

            // Badge số lượng đè ở góc dưới phải như VoCat gốc
            if (count > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                ) {
                    Text(
                        text = if (count > 99) "99+" else count.toString(),
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tertiary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDividerToolbar(
    mode: CalendarMode,
    isMonthExpanded: Boolean,
    meaningsVisible: Boolean,
    onToggleExpand: () -> Unit,
    onTodayClick: () -> Unit,
    onFilterClick: () -> Unit,
    onToggleMeanings: () -> Unit,
    onShuffleClick: () -> Unit,
    onStartQuizClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(46.dp)) // Chừa chỗ cho mascot mèo bên trái
            Spacer(Modifier.weight(1f))

            IconButton(onClick = onToggleExpand, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isMonthExpanded) {
                        Icons.Outlined.VerticalAlignTop
                    } else {
                        Icons.Outlined.VerticalAlignBottom
                    },
                    contentDescription = if (isMonthExpanded) "Thu gọn tuần" else "Mở rộng tháng",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onTodayClick, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = "Về hôm nay",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onFilterClick, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Tùy chọn hiển thị",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Thêm tùy chọn",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (mode == CalendarMode.WORD) {
                        DropdownMenuItem(
                            text = { Text(if (meaningsVisible) "Ẩn nghĩa" else "Hiện nghĩa") },
                            onClick = {
                                menuExpanded = false
                                onToggleMeanings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Xáo trộn từ") },
                            onClick = {
                                menuExpanded = false
                                onShuffleClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Làm quiz với từ trong ngày") },
                            onClick = {
                                menuExpanded = false
                                onStartQuizClick()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Về hôm nay") },
                            onClick = {
                                menuExpanded = false
                                onTodayClick()
                            }
                        )
                    }
                }
            }
        }

        // Đường kẻ ngang ngăn giữa lịch và danh sách
        HorizontalDivider(
            color = colors.outlineVariant,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        )

        // Mèo mascot bám lên đường kẻ giống mẫu VoCat
        CatMascot(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp)
                .offset(y = 12.dp)
                .size(48.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineWordRow(
    item: CalendarWordUi,
    meaningsVisible: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    onToggleMastered: () -> Unit,
    onSpeakClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 12.dp, top = 16.dp, bottom = 6.dp)
    ) {
        // Cột timeline bên trái: icon cá + giờ + đường kẻ dọc
        Column(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MiniFishIcon(
                color = colors.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = item.timeLabel,
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
                color = colors.primary.copy(alpha = 0.9f),
                maxLines = 1
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(1.dp)
                        .weight(1f)
                        .background(colors.outlineVariant)
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        // Nội dung từ vựng bên phải
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.bookcaseName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleMastered, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Pets,
                        contentDescription = if (item.isMastered) "Đã thuộc" else "Chưa thuộc",
                        tint = if (item.isMastered) colors.tertiary else colors.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onSpeakClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = "Phát âm",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = item.term,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp
                ),
                color = colors.onSurface
            )

            AnimatedVisibility(visible = meaningsVisible) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!item.partOfSpeech.isNullOrBlank()) {
                            OutlinedWordChip(
                                text = item.partOfSpeech,
                                textColor = colors.primary,
                                borderColor = colors.primary.copy(alpha = 0.35f)
                            )
                        }
                        item.meanings.forEach { meaning ->
                            OutlinedWordChip(
                                text = meaning,
                                textColor = colors.onSurface,
                                borderColor = colors.outlineVariant
                            )
                        }
                    }

                    if (item.synonyms.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Từ đồng nghĩa",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item.synonyms.forEach { synonym ->
                                OutlinedWordChip(
                                    text = synonym,
                                    textColor = colors.onSurface,
                                    borderColor = colors.primary.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlinedWordChip(
    text: String,
    textColor: Color,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** Icon chú cá nhỏ ở đầu mỗi mốc giờ (tương tự VoCat gốc). */
@Composable
private fun MiniFishIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val path = Path().apply {
            // Thân cá (xoay chéo nhẹ)
            moveTo(w * 0.18f, h * 0.82f)
            quadraticTo(w * 0.42f, h * 0.25f, w * 0.85f, h * 0.18f)
            quadraticTo(w * 0.75f, h * 0.62f, w * 0.18f, h * 0.82f)
            // Đuôi cá
            moveTo(w * 0.22f, h * 0.78f)
            lineTo(w * 0.08f, h * 0.62f)
            moveTo(w * 0.22f, h * 0.78f)
            lineTo(w * 0.38f, h * 0.92f)
        }
        drawPath(path = path, color = color, style = stroke)
        // Mắt cá nhỏ
        drawCircle(
            color = color,
            radius = w * 0.045f,
            center = Offset(w * 0.68f, h * 0.34f)
        )
    }
}

@Composable
private fun CalendarQuizHistoryCard(
    item: CalendarQuizHistoryUi,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val percent = if (item.total > 0) (item.score * 100) / item.total else 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.modeName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${item.bookcaseName} • ${item.timeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (percent >= 80) colors.tertiary else colors.primary
                )
                Text(
                    text = "${item.score}/${item.total}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarEmptyState(message: String) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Tạo danh sách các ô trong lưới tháng (null = ô trống đầu/cuối tuần). */
private fun buildMonthCells(year: Int, month: Int): List<Int?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0 = CN
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = mutableListOf<Int?>()
    repeat(firstDayOffset) { cells.add(null) }
    for (day in 1..daysInMonth) { cells.add(day) }
    while (cells.size % 7 != 0) { cells.add(null) }
    return cells
}

// -----------------------------------------------------------------------------
// Previews
// -----------------------------------------------------------------------------

private val previewWords = listOf(
    CalendarWordUi(
        id = 1L,
        term = "Work",
        bookcaseName = "Hello",
        partOfSpeech = "noun, verb",
        meanings = listOf("làm việc", "công việc", "tác phẩm", "tạo ra"),
        synonyms = listOf("work", "performance", "fatigue"),
        timeLabel = "17:45",
        isMastered = false
    ),
    CalendarWordUi(
        id = 2L,
        term = "Hi",
        bookcaseName = "Hello",
        partOfSpeech = "thán từ",
        meanings = listOf("xin chào", "chào nhé"),
        synonyms = listOf("Hi!", "Adieu!", "Au revoir!"),
        timeLabel = "17:41",
        isMastered = true
    )
)

private val previewQuizzes = listOf(
    CalendarQuizHistoryUi(
        id = 1L,
        bookcaseName = "Hello",
        modeName = "Trắc nghiệm",
        score = 18,
        total = 20,
        timeLabel = "18:10"
    ),
    CalendarQuizHistoryUi(
        id = 2L,
        bookcaseName = "Daily English",
        modeName = "Chính tả",
        score = 7,
        total = 10,
        timeLabel = "18:35"
    )
)

@Preview(name = "Calendar - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 400, heightDp = 860)
@Composable
private fun CalendarScreenLightPreview() {
    VoCatCloneTheme {
        Scaffold(bottomBar = { VoCatBottomBar(selected = MainTab.CALENDAR, onSelect = {}) }) { padding ->
            CalendarScreen(
                modifier = Modifier.padding(padding),
                initialYear = 2026,
                initialMonth = Calendar.DECEMBER,
                initialSelectedDay = 27,
                wordCountsByDay = mapOf(20261227 to 2),
                quizCountsByDay = mapOf(20261227 to 2),
                wordsForSelectedDay = previewWords,
                quizzesForSelectedDay = previewQuizzes
            )
        }
    }
}

@Preview(name = "Calendar - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 400, heightDp = 860)
@Composable
private fun CalendarScreenDarkPreview() {
    VoCatCloneTheme {
        Scaffold(bottomBar = { VoCatBottomBar(selected = MainTab.CALENDAR, onSelect = {}) }) { padding ->
            CalendarScreen(
                modifier = Modifier.padding(padding),
                initialYear = 2026,
                initialMonth = Calendar.DECEMBER,
                initialSelectedDay = 27,
                wordCountsByDay = mapOf(20261227 to 2),
                quizCountsByDay = mapOf(20261227 to 2),
                wordsForSelectedDay = previewWords,
                quizzesForSelectedDay = previewQuizzes
            )
        }
    }
}