package com.vocatclone.app.ui.quiz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import android.content.res.Configuration
import androidx.compose.ui.unit.dp

enum class WordField(val label: String) {
    WORD("Từ vựng"), MEANING("Nghĩa"), PHONETIC("Phát âm"), TYPE("Loại từ"),
    EXAMPLE("Ví dụ"), SYNONYM("Từ đồng nghĩa"), IMAGE("Hình ảnh")
}

enum class WordMark(val label: String) { UNMARKED("Từ chưa đánh dấu"), KNOWN("Từ đã biết"), UNKNOWN("Từ chưa biết") }

enum class SortOrder(val label: String) {
    NEWEST("Mới nhất"), OLDEST("Cũ nhất"), AZ("A-Z"), ZA("Z-A"), RANDOM("Ngẫu nhiên")
}

enum class StudyMode(val title: String) {
    FLASHCARD("Thẻ Ghi Nhớ"), QUIZ("Trắc Nghiệm"), DICTATION("Nghe Chép Chính Tả")
}

enum class InputSeparator(val label: String, val hint: String) {
    ENTER("Enter", "Các giá trị được phân tách bằng phím Enter. Nhấn Enter ở ô trống để nộp bài."),
    COMMA("Dấu phẩy", "Các giá trị được phân tách bằng dấu phẩy. Nhấn Enter để nộp bài.")
}

enum class GradingRule(val label: String) {
    AT_LEAST_ONE("Một hoặc nhiều hơn"), MORE_THAN_HALF("Nhiều hơn một nửa"), ALL("Toàn bộ")
}

data class FlashcardSettings(
    val unlimited: Boolean = true,
    val targets: Set<WordField> = setOf(WordField.WORD, WordField.MEANING),
    val visible: Set<WordField> = setOf(WordField.WORD, WordField.MEANING),
    val spoken: Set<WordField> = setOf(WordField.WORD),
    val marks: Set<WordMark> = setOf(WordMark.UNMARKED),
    val sort: SortOrder = SortOrder.RANDOM,
    val showBookcaseName: Boolean = true,
    val showPreviousAnswer: Boolean = true,
    val autoRead: Boolean = false,
    val autoGrade: Boolean = false,
    val encourage: Boolean = true,
    val autoNext: Boolean = true,
    val delaySeconds: Float = 1f,
    // Các mục riêng của Nghe Chép Chính Tả
    val keepImageRatio: Boolean = false,
    val showAnswer: Boolean = true,
    val markWrongChars: Boolean = false,
    val strictMode: Boolean = false,
    val gradingRule: GradingRule = GradingRule.MORE_THAN_HALF,
    val speakError: Boolean = false,
    val speakAnswer: Boolean = false,
    val readOnSolved: Boolean = false,
    val separator: InputSeparator = InputSeparator.ENTER,
    val autoFix: Boolean = false,
    // Phạm vi kiểm tra: rỗng nghĩa là tất cả
    val books: Set<String> = emptySet(),
    val dates: Set<Int> = emptySet()
)

private fun <T> Set<T>.toggle(item: T) = if (item in this) this - item else this + item

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardSettingsSheet(
    wordCount: Int,
    onDismiss: () -> Unit,
    onStart: (FlashcardSettings) -> Unit,
    mode: StudyMode = StudyMode.FLASHCARD
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        FlashcardSettingsContent(wordCount, onDismiss, onStart, Modifier.fillMaxHeight(0.9f), mode)
    }
}

// Tách phần nội dung để Preview hiển thị được (Preview không vẽ tốt ModalBottomSheet).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlashcardSettingsContent(
    wordCount: Int,
    onDismiss: () -> Unit,
    onStart: (FlashcardSettings) -> Unit,
    modifier: Modifier = Modifier,
    mode: StudyMode = StudyMode.FLASHCARD
) {
    var s by remember { mutableStateOf(FlashcardSettings()) }
    var tab by remember { mutableIntStateOf(0) }
    var pickingBooks by remember { mutableStateOf(false) }
    var pickingDates by remember { mutableStateOf(false) }
    val bookLabel = when (s.books.size) {
        0 -> "Tất cả từ vựng"
        1 -> s.books.first()
        else -> "${s.books.size} bộ từ vựng"
    }
    val dateLabel = if (s.dates.isEmpty()) "Tất cả ngày" else "${s.dates.size} ngày"

    if (pickingBooks) {
        BookPickerSheet(sampleBookcases, s.books, { s = s.copy(books = it) }) { pickingBooks = false }
    }
    if (pickingDates) {
        DatePickerSheet(sampleWordDates, s.dates, { s = s.copy(dates = it) }) { pickingDates = false }
    }

    Column(modifier) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(mode.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, "Đóng") }
        }
        TabRow(selectedTabIndex = tab, containerColor = BottomSheetDefaults.ContainerColor) {
            listOf("Mục tiêu", "Xem", "Giọng nói", "Khác").forEachIndexed { i, title ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
            }
        }
        key(tab) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (tab) {
                    0 -> {
                        SwitchRow("Không giới hạn số câu", s.unlimited) { s = s.copy(unlimited = it) }
                        Header("Phạm vi kiểm tra")
                        PickerRow(bookLabel) { pickingBooks = true }
                        PickerRow(dateLabel) { pickingDates = true }
                        HorizontalDivider()
                        Header("Mục tiêu kiểm tra")
                        FieldGrid(WordField.entries - WordField.IMAGE, s.targets) {
                            s = s.copy(targets = s.targets.toggle(it))
                        }
                        HorizontalDivider()
                        Header("Đánh dấu từ")
                        WordMark.entries.forEach { mark ->
                            val flip = { s = s.copy(marks = s.marks.toggle(mark)) }
                            OptionRow(mark.label, flip) { Checkbox(mark in s.marks, { flip() }) }
                        }
                        HorizontalDivider()
                        Header("Sắp xếp theo")
                        SortOrder.entries.forEach { order ->
                            val pick = { s = s.copy(sort = order) }
                            OptionRow(order.label, pick) { RadioButton(s.sort == order, pick) }
                        }
                    }
                    1 -> {
                        Header("Các mục được hiển thị")
                        FieldGrid(WordField.entries, s.visible) { s = s.copy(visible = s.visible.toggle(it)) }
                        HorizontalDivider()
                        SwitchRow("Hiển thị tên bộ từ vựng", s.showBookcaseName) { s = s.copy(showBookcaseName = it) }
                        if (mode == StudyMode.DICTATION) {
                            SwitchRow("Giữ tỷ lệ khung hình ảnh", s.keepImageRatio) { s = s.copy(keepImageRatio = it) }
                            SwitchRow("Hiển thị câu trả lời", s.showAnswer) { s = s.copy(showAnswer = it) }
                            SwitchRow("Đánh dấu các ký tự không chính xác", s.markWrongChars) { s = s.copy(markWrongChars = it) }
                            SwitchRow("Chế độ nghiêm khắc", s.strictMode) { s = s.copy(strictMode = it) }
                            Header("Tiêu chí chấm điểm")
                            GradingRule.entries.forEach { rule ->
                                val pick = { s = s.copy(gradingRule = rule) }
                                OptionRow(rule.label, pick) { RadioButton(s.gradingRule == rule, pick) }
                            }
                        } else {
                            SwitchRow("Hiển thị câu trả lời thẻ trước đó", s.showPreviousAnswer) { s = s.copy(showPreviousAnswer = it) }
                        }
                    }
                    2 -> {
                        Header("Mục tiêu giọng nói")
                        if (mode == StudyMode.DICTATION) {
                            Row(Modifier.padding(horizontal = 12.dp)) {
                                Box(Modifier.weight(1f)) {
                                    FilterChip(s.speakError, { s = s.copy(speakError = !s.speakError) }, { Text("Lỗi") })
                                }
                                Box(Modifier.weight(1f)) {
                                    FilterChip(s.speakAnswer, { s = s.copy(speakAnswer = !s.speakAnswer) }, { Text("Đáp án") })
                                }
                            }
                        }
                        FieldGrid(WordField.entries - WordField.IMAGE, s.spoken) {
                            s = s.copy(spoken = s.spoken.toggle(it))
                        }
                        HorizontalDivider()
                        SwitchRow("Tự động đọc", s.autoRead) { s = s.copy(autoRead = it) }
                        if (mode == StudyMode.DICTATION) {
                            SwitchRow("Tự động đọc khi giải xong", s.readOnSolved) { s = s.copy(readOnSolved = it) }
                        }
                    }
                    else -> {
                        if (mode == StudyMode.DICTATION) {
                            Header("Dấu phân cách mục nhập vào")
                            Segmented(InputSeparator.entries.map { it.label }, s.separator.ordinal) {
                                s = s.copy(separator = InputSeparator.entries[it])
                            }
                            Text(
                                s.separator.hint,
                                Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            SwitchRow("Tự động sửa lỗi", s.autoFix) { s = s.copy(autoFix = it) }
                        }
                        if (mode != StudyMode.FLASHCARD) {
                            SwitchRow("Bỏ qua tự động", s.autoNext) { s = s.copy(autoNext = it) }
                            if (s.autoNext) {
                                Header("Thời gian chờ: %.1f giây".format(s.delaySeconds))
                                Slider(
                                    value = s.delaySeconds,
                                    onValueChange = { s = s.copy(delaySeconds = it) },
                                    valueRange = 0.5f..5f,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                        if (mode == StudyMode.DICTATION) {
                            Header("Tự động chấm điểm")
                            Segmented(listOf("Tắt", "Theo câu trả lời"), if (s.autoGrade) 1 else 0) {
                                s = s.copy(autoGrade = it == 1)
                            }
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider()
                        } else {
                            SwitchRow("Tự động chấm điểm theo câu trả lời", s.autoGrade) { s = s.copy(autoGrade = it) }
                        }
                        SwitchRow("Thông điệp cổ vũ", s.encourage) { s = s.copy(encourage = it) }
                    }
                }
            }
        }
        HorizontalDivider()
        if (mode == StudyMode.DICTATION) {
            Text(
                "$wordCount từ · $dateLabel",
                Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        OutlinedButton(
            onClick = { onStart(s) },
            enabled = wordCount > 0 && s.targets.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)
        ) {
            Icon(
                when (mode) {
                    StudyMode.FLASHCARD -> Icons.Outlined.Style
                    StudyMode.QUIZ -> Icons.Outlined.GridView
                    StudyMode.DICTATION -> Icons.Outlined.EditNote
                },
                null
            )
            Spacer(Modifier.width(8.dp))
            Text("Bắt đầu bài kiểm tra $wordCount câu")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        labels.forEachIndexed { i, label ->
            SegmentedButton(
                selected = i == selected,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(i, labels.size)
            ) { Text(label) }
        }
    }
}

@Composable
private fun Header(text: String) =
    Text(text, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun OptionRow(text: String, onClick: () -> Unit, control: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, Modifier.weight(1f))
        control()
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    OptionRow(text, { onChange(!checked) }) { Switch(checked, onChange) }
    HorizontalDivider()
}

@Composable
private fun PickerRow(text: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.padding(14.dp)) {
            Text(text, Modifier.weight(1f))
            Icon(Icons.Outlined.ChevronRight, null)
        }
    }
}

@Composable
private fun FieldGrid(fields: List<WordField>, selected: Set<WordField>, onToggle: (WordField) -> Unit) {
    fields.chunked(2).forEach { pair ->
        Row(Modifier.padding(horizontal = 12.dp)) {
            pair.forEach { field ->
                Box(Modifier.weight(1f)) {
                    FilterChip(
                        selected = field in selected,
                        onClick = { onToggle(field) },
                        label = { Text(field.label) }
                    )
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FlashcardSettingsPreview() {
    VoCatCloneTheme {
        Surface {
            FlashcardSettingsContent(wordCount = 1, onDismiss = {}, onStart = {})
        }
    }
}
