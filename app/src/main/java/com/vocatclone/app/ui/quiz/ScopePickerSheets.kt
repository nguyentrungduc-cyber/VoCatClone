package com.vocatclone.app.ui.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar

/** TODO: lấy từ Room. Id của bộ từ đang dùng luôn là tên bộ. */
data class Book(val name: String, val wordCount: Int)
data class Bookcase(val name: String, val books: List<Book>)

val sampleBookcases = listOf(
    Bookcase(
        "Bookcase",
        listOf("core", "home", "house", "traggic", "cat", "human", "bad", "bird", "mute")
            .map { Book(it, 0) } + Book("dog", 3)
    )
)

/** Khoá ngày dạng yyyymmdd -> số từ. TODO: lấy từ Room. */
val sampleWordDates = mapOf(20261227 to 2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerSheet(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.72f)) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                actions()
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Đóng") }
            }
            content()
        }
    }
}

/** Tập rỗng nghĩa là "Tất cả từ vựng". */
@Composable
fun BookPickerSheet(
    bookcases: List<Bookcase>,
    selected: Set<String>,
    onChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var expanded by remember { mutableStateOf(bookcases.map { it.name }.toSet()) }
    val all = bookcases.flatMap { it.books }.map { it.name }.toSet()
    val allSelected = selected.containsAll(all)

    PickerSheet("Chọn Từ vựng", onDismiss) {
        LazyColumn(Modifier.weight(1f)) {
            bookcases.forEach { case ->
                val names = case.books.map { it.name }.toSet()
                val open = case.name in expanded
                item {
                    val count = names.count { it in selected }
                    PickerLine(
                        icon = {
                            IconButton(onClick = {
                                expanded = if (open) expanded - case.name else expanded + case.name
                            }) {
                                Icon(
                                    if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    if (open) "Thu gọn" else "Mở rộng"
                                )
                            }
                        },
                        name = case.name,
                        count = count,
                        highlight = false,
                        countHighlight = count > 0
                    ) { onChange(if (selected.containsAll(names)) selected - names else selected + names) }
                }
                if (open) items(case.books) { book ->
                    val on = book.name in selected
                    PickerLine(
                        icon = { Icon(Icons.Outlined.Book, null, Modifier.padding(start = 24.dp, end = 12.dp)) },
                        name = book.name,
                        count = book.wordCount,
                        highlight = on,
                        countHighlight = on
                    ) { onChange(if (on) selected - book.name else selected + book.name) }
                }
                item { HorizontalDivider() }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            // Chân mèo: chọn hoặc bỏ chọn tất cả bookcase
            OutlinedIconButton(
                onClick = { onChange(if (allSelected) emptySet() else all) },
                modifier = Modifier.size(56.dp),
                border = BorderStroke(
                    1.dp,
                    if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) { Icon(Icons.Outlined.Pets, "Chọn tất cả") }
            val anyOpen = expanded.isNotEmpty()
            OutlinedIconButton(
                onClick = { expanded = if (anyOpen) emptySet() else bookcases.map { it.name }.toSet() },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    if (anyOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    if (anyOpen) "Thu gọn tất cả" else "Mở tất cả"
                )
            }
        }
    }
}

@Composable
private fun PickerLine(
    icon: @Composable () -> Unit,
    name: String,
    count: Int,
    highlight: Boolean,
    countHighlight: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val normal = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(name, Modifier.weight(1f), color = if (highlight) primary else normal, style = MaterialTheme.typography.titleMedium)
        Text("$count", color = if (countHighlight) primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Outlined.Pets, null, Modifier.padding(horizontal = 8.dp), tint = if (highlight) primary else normal)
    }
}

/** Tập rỗng nghĩa là "Tất cả ngày". */
@Composable
fun DatePickerSheet(
    wordDates: Map<Int, Int>,
    selected: Set<Int>,
    onChange: (Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { Calendar.getInstance() }
    // Số tháng tính liên tục để chuyển năm không cần xử lý riêng
    val thisMonth = today.get(Calendar.YEAR) * 12 + today.get(Calendar.MONTH)
    var shown by remember { mutableIntStateOf(thisMonth) }
    val year = shown / 12
    val month = shown % 12
    val first = Calendar.getInstance().apply { clear(); set(year, month, 1) }
    val blanks = first.get(Calendar.DAY_OF_WEEK) - 1
    val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthDates = wordDates.keys.filter { it / 100 == year * 100 + month + 1 }.toSet()
    val monthSelected = monthDates.isNotEmpty() && selected.containsAll(monthDates)

    PickerSheet("Chọn Ngày", onDismiss, actions = {
        IconButton(
            onClick = { onChange(if (monthSelected) selected - monthDates else selected + monthDates) },
            enabled = monthDates.isNotEmpty()
        ) {
            Icon(
                if (monthSelected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                "Chọn cả tháng"
            )
        }
        IconButton(onClick = { shown = thisMonth }) { Icon(Icons.Outlined.MyLocation, "Về hôm nay") }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { shown-- }) { Icon(Icons.Outlined.ChevronLeft, "Tháng trước") }
            Text("tháng ${month + 1} năm $year", Modifier.weight(1f), textAlign = TextAlign.Center)
            IconButton(onClick = { shown++ }) { Icon(Icons.Outlined.ChevronRight, "Tháng sau") }
        }
        Row(Modifier.padding(horizontal = 8.dp)) {
            listOf("CN", "Th 2", "Th 3", "Th 4", "Th 5", "Th 6", "Th 7").forEachIndexed { i, label ->
                Text(
                    label, Modifier.weight(1f), textAlign = TextAlign.Center,
                    color = if (i == 0 || i == 6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            repeat(6) { week ->
                Row(Modifier.weight(1f)) {
                    repeat(7) { weekday ->
                        val day = week * 7 + weekday - blanks + 1
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            if (day in 1..days) {
                                val key = year * 10000 + (month + 1) * 100 + day
                                DayCell(day, wordDates[key], key in selected) {
                                    onChange(if (key in selected) selected - key else selected + key)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Bạn chỉ có thể xem từ trong bộ từ vựng được chọn.",
            Modifier.fillMaxWidth().padding(16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun DayCell(day: Int, count: Int?, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().clickable(enabled = count != null, onClick = onClick).padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = MaterialTheme.shapes.small, color = if (selected) colors.primaryContainer else colors.surface.copy(alpha = 0f)) {
            Text(
                "$day", Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                color = when {
                    selected -> colors.onPrimaryContainer
                    count != null -> colors.onSurface
                    else -> colors.onSurface.copy(alpha = 0.45f)
                }
            )
        }
        if (count != null) Text("$count", color = colors.primary, style = MaterialTheme.typography.labelSmall)
    }
}
