package com.vocatclone.app.ui.profile

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vocatclone.app.ui.components.CatMascot
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Trạng thái cấu hình màn hình Cài Đặt Thông Báo Từ Vựng. */
data class WordNotificationSettingsState(
    val enabled: Boolean = false,
    val selectedBookcase: String = "All",
    val intervalMinutes: Int = 75, // mặc định 1giờ 15phút
    val startMinutes: Int = 9 * 60, // 09:00
    val endMinutes: Int = 22 * 60,  // 22:00
    val displayFormat: String = "Word & Meaning",
    val orderMode: String = "Random",
    val bookmarkFilter: String = "All",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
) {
    val intervalLabel: String
        get() {
            val h = intervalMinutes / 60
            val m = intervalMinutes % 60
            return when {
                h > 0 && m > 0 -> "${h}hr ${m}min"
                h > 0 -> "${h}hr"
                else -> "${m}min"
            }
        }

    val startTimeLabel: String get() = formatMinutes(startMinutes)
    val endTimeLabel: String get() = formatMinutes(endMinutes)
    val timeRangeLabel: String get() = "$startTimeLabel ~ $endTimeLabel"
}

private enum class NotificationOptionDialog {
    NONE, BOOKCASE, INTERVAL, TIME_RANGE, FORMAT, ORDER, BOOKMARK
}

/**
 * Màn hình Cài Đặt Thông Báo Từ Vựng (mở khi bấm vào "Word Notification" trong tab Của tôi / My).
 * Đã tích hợp sẵn 2 bottom sheet đặc trưng của VoCat:
 * - `Khoảng Thời Gian Nhận`: con lăn chọn giờ (00..12) và phút (bước 5 phút)
 * - `Khung Thời Gian Nhận Thông Báo`: đồng hồ tròn 24h kéo thả trực tiếp điểm bắt đầu / kết thúc
 */
@Composable
fun WordNotificationSettingsScreen(
    initialState: WordNotificationSettingsState = WordNotificationSettingsState(),
    bookcaseOptions: List<String> = listOf("All"),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onSaveClick: (WordNotificationSettingsState) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var state by remember(initialState) { mutableStateOf(initialState) }
    var activeDialog by remember { mutableStateOf(NotificationOptionDialog.NONE) }
    val hasChanges = state != initialState

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Quay lại",
                            tint = colors.onSurface
                        )
                    }
                    Text(
                        text = "Word Noti Settings",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onSaveClick(state) },
                        enabled = hasChanges || state.enabled
                    ) {
                        Text(
                            text = "Lưu",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (state.enabled || hasChanges) {
                                colors.tertiary
                            } else {
                                colors.onSurfaceVariant.copy(alpha = 0.55f)
                            }
                        )
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Công tắc chính: luôn hiển thị
            NotificationSwitchRow(
                title = "Word Notification",
                checked = state.enabled,
                onCheckedChange = { state = state.copy(enabled = it) }
            )
            HorizontalDivider(color = colors.outlineVariant)

            // Các tùy chọn chi tiết: chỉ hiển thị khi bật "Thông báo từ vựng"
            AnimatedVisibility(visible = state.enabled) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    NotificationValueRow(
                        title = "Vocabulary",
                        value = state.selectedBookcase,
                        onClick = { activeDialog = NotificationOptionDialog.BOOKCASE }
                    )
                    NotificationValueRow(
                        title = "Interval",
                        value = state.intervalLabel,
                        onClick = { activeDialog = NotificationOptionDialog.INTERVAL }
                    )
                    NotificationValueRow(
                        title = "Time",
                        value = state.timeRangeLabel,
                        onClick = { activeDialog = NotificationOptionDialog.TIME_RANGE }
                    )
                    NotificationValueRow(
                        title = "Form",
                        value = state.displayFormat,
                        onClick = { activeDialog = NotificationOptionDialog.FORMAT }
                    )
                    NotificationValueRow(
                        title = "Order",
                        value = state.orderMode,
                        onClick = { activeDialog = NotificationOptionDialog.ORDER }
                    )
                    NotificationValueRow(
                        title = "Mark",
                        value = state.bookmarkFilter,
                        onClick = { activeDialog = NotificationOptionDialog.BOOKMARK }
                    )
                    NotificationSwitchRow(
                        title = "Sound",
                        checked = state.soundEnabled,
                        onCheckedChange = { state = state.copy(soundEnabled = it) }
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    NotificationSwitchRow(
                        title = "Vibration",
                        checked = state.vibrationEnabled,
                        onCheckedChange = { state = state.copy(vibrationEnabled = it) }
                    )
                    HorizontalDivider(color = colors.outlineVariant)

                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = "Thông báo từ vựng không\nđược đồng bộ giữa các thiết bị.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    // Các hộp thoại / bottom sheet
    when (activeDialog) {
        NotificationOptionDialog.BOOKCASE -> SingleChoiceDialog(
            title = "Chọn bộ từ vựng",
            options = bookcaseOptions,
            selected = state.selectedBookcase,
            onSelect = {
                state = state.copy(selectedBookcase = it)
                activeDialog = NotificationOptionDialog.NONE
            },
            onDismiss = { activeDialog = NotificationOptionDialog.NONE }
        )

        NotificationOptionDialog.INTERVAL -> {
            IntervalWheelBottomSheet(
                initialMinutes = state.intervalMinutes,
                onDismiss = { selectedMinutes ->
                    state = state.copy(intervalMinutes = selectedMinutes.coerceAtLeast(5))
                    activeDialog = NotificationOptionDialog.NONE
                }
            )
        }

        NotificationOptionDialog.TIME_RANGE -> {
            TimeRangeClockBottomSheet(
                initialStartMinutes = state.startMinutes,
                initialEndMinutes = state.endMinutes,
                onDismiss = { newStart, newEnd ->
                    state = state.copy(startMinutes = newStart, endMinutes = newEnd)
                    activeDialog = NotificationOptionDialog.NONE
                }
            )
        }

        NotificationOptionDialog.FORMAT -> SingleChoiceDialog(
            title = "Form",
            options = listOf("Word & Meaning", "Word", "Meaning", "Rotation", "Random"),
            selected = state.displayFormat,
            onSelect = {
                state = state.copy(displayFormat = it)
                activeDialog = NotificationOptionDialog.NONE
            },
            onDismiss = { activeDialog = NotificationOptionDialog.NONE }
        )

        NotificationOptionDialog.ORDER -> SingleChoiceDialog(
            title = "Order",
            options = listOf("Latest", "Oldest", "A-Z", "Z-A", "Random"),
            selected = state.orderMode,
            onSelect = {
                state = state.copy(orderMode = it)
                activeDialog = NotificationOptionDialog.NONE
            },
            onDismiss = { activeDialog = NotificationOptionDialog.NONE }
        )

        NotificationOptionDialog.BOOKMARK -> SingleChoiceDialog(
            title = "Mark",
            options = listOf("Unmarked words", "Familiar words", "Unfamiliar words"),
            selected = state.bookmarkFilter,
            onSelect = {
                state = state.copy(bookmarkFilter = it)
                activeDialog = NotificationOptionDialog.NONE
            },
            onDismiss = { activeDialog = NotificationOptionDialog.NONE }
        )

        NotificationOptionDialog.NONE -> Unit
    }
}

// =============================================================================
// Bottom Sheet 1: Khoảng Thời Gian Nhận (Con lăn Giờ : Phút)
// =============================================================================

@Composable
private fun IntervalWheelBottomSheet(
    initialMinutes: Int,
    onDismiss: (totalMinutes: Int) -> Unit
) {
    val initHour = (initialMinutes / 60).coerceIn(0, 12)
    val initMinuteIndex = ((initialMinutes % 60) / 5).coerceIn(0, 11)
    var selectedHour by remember { mutableIntStateOf(initHour) }
    var selectedMinuteIndex by remember { mutableIntStateOf(initMinuteIndex) }

    val currentTotal = (selectedHour * 60 + selectedMinuteIndex * 5).coerceAtLeast(5)

    VoCatBottomSheetContainer(
        title = "Receive Interval",
        onClose = { onDismiss(currentTotal) }
    ) {
        IntervalWheelContent(
            initialHour = initHour,
            initialMinuteIndex = initMinuteIndex,
            onHourChange = { selectedHour = it },
            onMinuteIndexChange = { selectedMinuteIndex = it }
        )
    }
}

@Composable
private fun IntervalWheelContent(
    initialHour: Int,
    initialMinuteIndex: Int,
    onHourChange: (Int) -> Unit,
    onMinuteIndexChange: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hours = remember { (0..12).map { String.format(Locale.US, "%02dhr", it) } }
    val minutes = remember { (0..11).map { String.format(Locale.US, "%02dmin", it * 5) } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        // Thanh nền xám nổi bật hàng đang chọn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceVariant.copy(alpha = 0.75f)
        ) {}

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            WheelPickerColumn(
                items = hours,
                initialIndex = initialHour,
                onSelectedIndexChange = onHourChange,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = ":",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            WheelPickerColumn(
                items = minutes,
                initialIndex = initialMinuteIndex,
                onSelectedIndexChange = onMinuteIndexChange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WheelPickerColumn(
    items: List<String>,
    initialIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 42.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val colors = MaterialTheme.colorScheme

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index ?: initialIndex
        }
    }

    LaunchedEffect(centeredIndex) {
        onSelectedIndexChange(centeredIndex.coerceIn(0, items.lastIndex))
    }

    LazyColumn(
        state = listState,
        flingBehavior = snapBehavior,
        contentPadding = PaddingValues(vertical = itemHeight * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 5)
    ) {
        items(items.size) { index ->
            val distance = abs(index - centeredIndex)
            val fontSize = when (distance) {
                0 -> 24.sp
                1 -> 17.sp
                else -> 13.sp
            }
            val alpha = when (distance) {
                0 -> 1f
                1 -> 0.55f
                else -> 0.3f
            }
            val fontWeight = if (distance == 0) FontWeight.Medium else FontWeight.Normal

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[index],
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.alpha(alpha)
                )
            }
        }
    }
}

// =============================================================================
// Bottom Sheet 2: Khung Thời Gian Nhận Thông Báo (Đồng hồ tròn 24h)
// =============================================================================

@Composable
private fun TimeRangeClockBottomSheet(
    initialStartMinutes: Int,
    initialEndMinutes: Int,
    onDismiss: (startMinutes: Int, endMinutes: Int) -> Unit
) {
    var startMinutes by remember { mutableIntStateOf(initialStartMinutes) }
    var endMinutes by remember { mutableIntStateOf(initialEndMinutes) }

    VoCatBottomSheetContainer(
        title = "Receive Time Zone",
        onClose = { onDismiss(startMinutes, endMinutes) }
    ) {
        TimeRangeClockContent(
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            onRangeChange = { newStart, newEnd ->
                startMinutes = newStart
                endMinutes = newEnd
            }
        )
    }
}

@Composable
private fun TimeRangeClockContent(
    startMinutes: Int,
    endMinutes: Int,
    onRangeChange: (start: Int, end: Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pink = colors.tertiary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Dòng hiển thị giờ bắt đầu ~ kết thúc
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TimeEndpointDisplay(
                label = "Start",
                timeText = formatMinutes(startMinutes),
                isStart = true
            )
            Text(
                text = "~",
                fontSize = 22.sp,
                color = colors.onSurface,
                modifier = Modifier.padding(top = 18.dp)
            )
            TimeEndpointDisplay(
                label = "End",
                timeText = formatMinutes(endMinutes),
                isStart = false
            )
        }

        Spacer(Modifier.height(18.dp))

        // Đồng hồ tròn 24h tương tác kéo thả
        CircularTimeRangePicker(
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            activeColor = pink,
            onRangeChange = onRangeChange,
            modifier = Modifier.size(300.dp)
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TimeEndpointDisplay(
    label: String,
    timeText: String,
    isStart: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isStart) {
                    Icons.Outlined.Notifications
                } else {
                    Icons.Outlined.NotificationsOff
                },
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            ),
            color = colors.onSurface
        )
    }
}

private enum class DragHandle { NONE, START, END }

private const val MAX_RANGE_MINUTES = 20 * 60 // Tối đa 20 tiếng (1200 phút)

@Composable
private fun CircularTimeRangePicker(
    startMinutes: Int,
    endMinutes: Int,
    activeColor: Color,
    onRangeChange: (start: Int, end: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val trackWidth = 34.dp
    val handleSize = 42.dp
    val handleRadiusPx = with(density) { (handleSize / 2).toPx() }
    val trackWidthPx = with(density) { trackWidth.toPx() }

    var dragging by remember { mutableStateOf(DragHandle.NONE) }
    val latestStart by rememberUpdatedState(startMinutes)
    val latestEnd by rememberUpdatedState(endMinutes)
    val latestOnRangeChange by rememberUpdatedState(onRangeChange)

    Box(
        modifier = modifier.pointerInput(Unit) {
            fun minuteToPos(minutes: Int, center: Offset, radius: Float): Offset {
                val angleRad = (minutes / 1440f * 360f - 90f) * (PI / 180.0)
                return Offset(
                    x = center.x + (radius * cos(angleRad)).toFloat(),
                    y = center.y + (radius * sin(angleRad)).toFloat()
                )
            }

            fun posToMinutes(pos: Offset, center: Offset): Int {
                val rawDeg = (atan2(pos.y - center.y, pos.x - center.x) * 180.0 / PI).toFloat()
                val clockDeg = (rawDeg + 90f + 360f) % 360f
                val rawMin = (clockDeg / 360f * 1440f).roundToInt()
                // Làm tròn theo bước 15 phút
                return ((rawMin + 7) / 15 * 15) % 1440
            }

            detectDragGestures(
                onDragStart = { offset ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (minOf(size.width, size.height) - trackWidthPx) / 2f - 4f
                    val startPos = minuteToPos(latestStart, center, radius)
                    val endPos = minuteToPos(latestEnd, center, radius)
                    val dStart = hypot(offset.x - startPos.x, offset.y - startPos.y)
                    val dEnd = hypot(offset.x - endPos.x, offset.y - endPos.y)
                    val hitRadius = handleRadiusPx * 2.2f
                    dragging = when {
                        dStart <= hitRadius && dStart <= dEnd -> DragHandle.START
                        dEnd <= hitRadius -> DragHandle.END
                        else -> DragHandle.NONE
                    }
                },
                onDragEnd = { dragging = DragHandle.NONE },
                onDragCancel = { dragging = DragHandle.NONE },
                onDrag = { change, _ ->
                    if (dragging != DragHandle.NONE) {
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val newMin = posToMinutes(change.position, center)
                        if (dragging == DragHandle.START) {
                            val span = (latestEnd - newMin + 1440) % 1440
                            val adjustedEnd = if (span > MAX_RANGE_MINUTES) {
                                (newMin + MAX_RANGE_MINUTES) % 1440
                            } else {
                                latestEnd
                            }
                            latestOnRangeChange(newMin, adjustedEnd)
                        } else {
                            val span = (newMin - latestStart + 1440) % 1440
                            val adjustedStart = if (span > MAX_RANGE_MINUTES) {
                                (newMin - MAX_RANGE_MINUTES + 1440) % 1440
                            } else {
                                latestStart
                            }
                            latestOnRangeChange(adjustedStart, newMin)
                        }
                    }
                }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        // Vẽ vòng ngoài, cung hồng, vạch chia giờ, mặt đồng hồ trong
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = (diameter - trackWidthPx) / 2f - 4f

            // Vòng nền ngoài cùng
            drawCircle(
                color = colors.surface,
                radius = ringRadius + trackWidthPx / 2f,
                center = center
            )
            drawCircle(
                color = colors.outlineVariant,
                radius = ringRadius + trackWidthPx / 2f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Cung màu hồng từ startMinutes đến endMinutes (theo chiều kim đồng hồ)
            val startAngle = startMinutes / 1440f * 360f - 90f
            val sweepAngle = ((endMinutes - startMinutes + 1440) % 1440) / 1440f * 360f
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

            drawArc(
                color = activeColor,
                startAngle = startAngle,
                sweepAngle = if (sweepAngle == 0f) 360f else sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = trackWidthPx, cap = StrokeCap.Round)
            )

            // Vạch chia giờ trắng bên trong cung hồng
            for (step in 0 until 48) { // mỗi bước 30 phút
                val m = step * 30
                val inRange = isMinuteInRange(m, startMinutes, endMinutes)
                if (inRange) {
                    val isHour = step % 2 == 0
                    val rad = (m / 1440f * 360f - 90f) * (PI / 180.0)
                    val innerR = ringRadius - (if (isHour) trackWidthPx * 0.24f else trackWidthPx * 0.13f)
                    val outerR = ringRadius + (if (isHour) trackWidthPx * 0.24f else trackWidthPx * 0.13f)
                    drawLine(
                        color = Color.White.copy(alpha = if (isHour) 0.9f else 0.7f),
                        start = Offset(center.x + (innerR * cos(rad)).toFloat(), center.y + (innerR * sin(rad)).toFloat()),
                        end = Offset(center.x + (outerR * cos(rad)).toFloat(), center.y + (outerR * sin(rad)).toFloat()),
                        strokeWidth = (if (isHour) 2.2.dp else 1.4.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Mặt đồng hồ tròn bên trong
            val innerFaceRadius = ringRadius - trackWidthPx / 2f - 4f
            drawCircle(
                color = colors.surfaceVariant.copy(alpha = 0.75f),
                radius = innerFaceRadius,
                center = center
            )

            // Biểu tượng trăng khuyết (dưới số 0) & mặt trời (trên số 12)
            val iconR = innerFaceRadius * 0.62f
            drawCircle(
                color = Color(0xFF1E88E5),
                radius = 7.dp.toPx(),
                center = Offset(center.x, center.y - iconR)
            )
            drawCircle(
                color = colors.surfaceVariant.copy(alpha = 0.95f),
                radius = 5.8.dp.toPx(),
                center = Offset(center.x + 3.dp.toPx(), center.y - iconR - 2.dp.toPx())
            )
            // Mặt trời vàng
            val sunCenter = Offset(center.x, center.y + iconR)
            drawCircle(color = Color(0xFFFFC107), radius = 4.2.dp.toPx(), center = sunCenter)
            for (i in 0 until 8) {
                val a = i * 45.0 * PI / 180.0
                drawLine(
                    color = Color(0xFFFFC107),
                    start = Offset(sunCenter.x + (6.dp.toPx() * cos(a)).toFloat(), sunCenter.y + (6.dp.toPx() * sin(a)).toFloat()),
                    end = Offset(sunCenter.x + (8.2.dp.toPx() * cos(a)).toFloat(), sunCenter.y + (8.2.dp.toPx() * sin(a)).toFloat()),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Nhãn số giờ chẵn: 0, 2, 4, ..., 22
        val clockSizeDp = 300.dp
        val faceRadiusPx = with(density) { (clockSizeDp - trackWidth).toPx() / 2f - 4f }
        val numberRadiusPx = faceRadiusPx - with(density) { 36.dp.toPx() }
        for (hour in 0 until 24 step 2) {
            val angleRad = (hour / 24f * 360f - 90f) * (PI / 180.0)
            val dx = (numberRadiusPx * cos(angleRad)).roundToInt()
            val dy = (numberRadiusPx * sin(angleRad)).roundToInt()
            Text(
                text = hour.toString(),
                fontSize = 14.sp,
                color = colors.onSurface,
                modifier = Modifier.offset { IntOffset(dx, dy) }
            )
        }

        // Nút kéo Bắt đầu (chuông)
        val startRad = (startMinutes / 1440f * 360f - 90f) * (PI / 180.0)
        ClockHandle(
            isStart = true,
            borderColor = activeColor,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (faceRadiusPx * cos(startRad)).roundToInt(),
                        y = (faceRadiusPx * sin(startRad)).roundToInt()
                    )
                }
                .size(handleSize)
        )

        // Nút kéo Kết thúc (chuông gạch chéo)
        val endRad = (endMinutes / 1440f * 360f - 90f) * (PI / 180.0)
        ClockHandle(
            isStart = false,
            borderColor = activeColor,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (faceRadiusPx * cos(endRad)).roundToInt(),
                        y = (faceRadiusPx * sin(endRad)).roundToInt()
                    )
                }
                .size(handleSize)
        )
    }
}

@Composable
private fun ClockHandle(
    isStart: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isStart) {
                    Icons.Outlined.Notifications
                } else {
                    Icons.Outlined.NotificationsOff
                },
                contentDescription = if (isStart) "Giờ bắt đầu" else "Giờ kết thúc",
                tint = Color(0xFF333333),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// =============================================================================
// Khung Bottom Sheet dùng chung có mèo CatMascot bám mép trên bên trái
// =============================================================================

@Composable
private fun VoCatBottomSheetContainer(
    title: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClose),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClose) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Đóng",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        content()
                    }
                }

                // Mèo mascot bám lên góc trên trái của sheet
                CatMascot(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp)
                        .size(48.dp)
                )
            }
        }
    }
}

// =============================================================================
// Các thành phần dòng & dialog cơ bản
// =============================================================================

@Composable
private fun NotificationSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.tertiary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.outlineVariant,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun NotificationValueRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurface
        )
    }
    HorizontalDivider(color = colors.outlineVariant)
}

@Composable
private fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = option == selected,
                                onClick = { onSelect(option) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(text = option, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

private fun formatMinutes(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val h = norm / 60
    val m = norm % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

private fun isMinuteInRange(minute: Int, start: Int, end: Int): Boolean {
    return if (start <= end) {
        minute in start..end
    } else {
        minute >= start || minute <= end
    }
}

// =============================================================================
// Previews
// =============================================================================

@Preview(name = "Word Notification - ON", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 400, heightDp = 860)
@Composable
private fun WordNotificationOnPreview() {
    VoCatCloneTheme {
        WordNotificationSettingsScreen(
            initialState = WordNotificationSettingsState(enabled = true),
            bookcaseOptions = listOf("All", "TOEIC Unit 1", "Daily English")
        )
    }
}

@Preview(name = "Sheet - Khoảng Thời Gian Nhận", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 400, heightDp = 360)
@Composable
private fun IntervalSheetPreview() {
    VoCatCloneTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            IntervalWheelContent(
                initialHour = 1,
                initialMinuteIndex = 3, // 15phút
                onHourChange = {},
                onMinuteIndexChange = {}
            )
        }
    }
}

@Preview(name = "Sheet - Khung Thời Gian Nhận (24h)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 400, heightDp = 460)
@Composable
private fun TimeRangeClockSheetPreview() {
    VoCatCloneTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TimeRangeClockContent(
                startMinutes = 9 * 60,
                endMinutes = 22 * 60,
                onRangeChange = { _, _ -> }
            )
        }
    }
}