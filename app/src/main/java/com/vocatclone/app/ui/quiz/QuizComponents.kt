package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vocatclone.app.R
import com.vocatclone.app.ui.components.drawFilledOval
import com.vocatclone.app.ui.components.drawPolygon
import com.vocatclone.app.ui.home.BookshelfUi
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/** Chiều cao phần đầu mèo nhô lên phía trên đường viền thẻ. */
internal val PEEKING_CAT_OVERHANG: Dp = 22.dp

/**
 * Chú mèo Nero nhắm mắt thò đầu và hai bàn chân bám lên mép trên của khung thẻ / hộp thoại.
 *
 * Hệ tọa độ vẽ: 84 x 60, trong đó đường viền trên của khung nằm đúng ở `y = 44` (tương ứng [PEEKING_CAT_OVERHANG]
 * khi chiều cao Canvas là `30.dp`). Hai bàn chân lấn xuống tới `y = 54` để ôm qua đường viền khung.
 */
@Composable
fun PeekingCat(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.onSurface,
    fillColor: Color = MaterialTheme.colorScheme.surface
) {
    Canvas(
        modifier = modifier
            .size(width = 42.dp, height = 30.dp)
            .semantics { contentDescription = "Chú mèo Nero bám mép khung" }
    ) {
        val kx = size.width / 84f
        val ky = size.height / 60f
        fun p(x: Float, y: Float) = Offset(x * kx, y * ky)
        val stroke = Stroke(width = 2.4f * kx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Hai tai nhọn (vẽ trước để vòm đầu che phần chân tai)
        drawPolygon(listOf(p(15f, 27f), p(18f, 6f), p(34f, 16f)), fillColor, lineColor, stroke)
        drawPolygon(listOf(p(69f, 27f), p(66f, 6f), p(50f, 16f)), fillColor, lineColor, stroke)

        // Vòm đầu mèo dừng ở y = 44 (mép trên của khung)
        val headFill = Path().apply {
            moveTo(13f * kx, 44f * ky)
            cubicTo(11f * kx, 16f * ky, 26f * kx, 13f * ky, 42f * kx, 13f * ky)
            cubicTo(58f * kx, 13f * ky, 73f * kx, 16f * ky, 71f * kx, 44f * ky)
            close()
        }
        drawPath(path = headFill, color = fillColor)

        val headOutline = Path().apply {
            moveTo(13f * kx, 44f * ky)
            cubicTo(11f * kx, 16f * ky, 26f * kx, 13f * ky, 42f * kx, 13f * ky)
            cubicTo(58f * kx, 13f * ky, 73f * kx, 16f * ky, 71f * kx, 44f * ky)
        }
        drawPath(path = headOutline, color = lineColor, style = stroke)

        // Mắt nhắm và mũi nhỏ
        drawLine(color = lineColor, start = p(25f, 28f), end = p(34f, 28f), strokeWidth = 2.3f * kx, cap = StrokeCap.Round)
        drawLine(color = lineColor, start = p(50f, 28f), end = p(59f, 28f), strokeWidth = 2.3f * kx, cap = StrokeCap.Round)
        drawLine(color = lineColor, start = p(39.5f, 33f), end = p(44.5f, 33f), strokeWidth = 2.0f * kx, cap = StrokeCap.Round)

        // Hai bàn chân tròn ôm qua mép trên của khung (y = 37..53)
        drawFilledOval(p(14f, 37f), Size(12f * kx, 16f * ky), fillColor, lineColor, stroke)
        drawFilledOval(p(58f, 37f), Size(12f * kx, 16f * ky), fillColor, lineColor, stroke)
    }
}

/** Biểu tượng tương ứng với từng chế độ [QuizMode]. */
fun QuizMode.icon(): ImageVector = when (this) {
    QuizMode.BLINKER -> Icons.Outlined.AutoAwesome
    QuizMode.FLASH_CARD -> Icons.Outlined.Style
    QuizMode.MULTIPLE_CHOICE -> Icons.Outlined.GridView
    QuizMode.DICTATION -> Icons.Outlined.RateReview
}

@Composable
fun quizModeLabel(mode: QuizMode): String = stringResource(
    when (mode) {
        QuizMode.BLINKER -> R.string.quiz_mode_blinker
        QuizMode.FLASH_CARD -> R.string.quiz_mode_flash_card
        QuizMode.MULTIPLE_CHOICE -> R.string.quiz_mode_multiple_choice
        QuizMode.DICTATION -> R.string.quiz_mode_dictation
    }
)

/**
 * Hộp thoại "There's a quiz in progress" khi người dùng bấm chọn một chế độ mới trong lúc vẫn còn
 * bài Quiz cũ đang lưu dở (khớp màn hình popup của VoCat gốc, có mèo Nero bám góc trên trái).
 */
@Composable
fun QuizInProgressDialog(
    inProgress: QuizInProgressUi,
    onDeleteAndStartNew: () -> Unit,
    onLoadPrevious: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val modeName = quizModeLabel(inProgress.mode)

    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier
                    .padding(top = PEEKING_CAT_OVERHANG)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.quiz_close),
                                tint = colors.onSurface
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.quiz_in_progress_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.quiz_in_progress_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = inProgress.mode.icon(),
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = modeName,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = inProgress.savedTimeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = onDeleteAndStartNew,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.tertiary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = colors.tertiary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.CenterStart)
                            )
                            Text(
                                text = stringResource(R.string.quiz_delete_and_start),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.tertiary,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onLoadPrevious,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = inProgress.mode.icon(),
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.CenterStart)
                            )
                            Text(
                                text = stringResource(R.string.quiz_load_previous),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }

            PeekingCat(
                fillColor = colors.surface,
                lineColor = colors.onSurface,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 18.dp)
            )
        }
    }
}

/**
 * Hộp thoại chọn các bộ từ vựng (Vocabulary / `BookcaseUi`) đưa vào phạm vi ôn tập (`Quiz Scope`).
 * Nhóm theo từng tủ sách (`BookshelfUi`), có nút Chọn tất cả / Bỏ chọn nhanh.
 */
@Composable
fun QuizScopePickerDialog(
    shelves: List<BookshelfUi>,
    selectedIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val allIds = shelves.allBookcases().map { it.id }.toSet()
    var working by rememberSaveable { mutableStateOf(selectedIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.quiz_scope_picker_title),
                    modifier = Modifier.weight(1f)
                )
                if (allIds.isNotEmpty()) {
                    val allSelected = working.containsAll(allIds)
                    TextButton(onClick = { working = if (allSelected) emptySet() else allIds }) {
                        Text(
                            stringResource(
                                if (allSelected) R.string.quiz_scope_clear_all else R.string.quiz_scope_select_all
                            )
                        )
                    }
                }
            }
        },
        text = {
            if (allIds.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    shelves.filter { it.bookcases.isNotEmpty() }.forEach { shelf ->
                        Text(
                            text = shelf.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                        shelf.bookcases.forEach { bc ->
                            val checked = bc.id in working
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        working = if (checked) working - bc.id else working + bc.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bc.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "${bc.wordCount} words · ${bc.sourceLang} / ${bc.targetLang}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = colors.tertiary)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(working) }) {
                Text(stringResource(R.string.mg_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.mg_cancel))
            }
        }
    )
}

/** Khung chọn kiểu Segmented Control (dùng cho Study method và Auto Marking). */
@Composable
internal fun SegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badgeIndices: Set<Int> = emptySet()
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) colors.surface else Color.Transparent,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.primary else colors.onSurface
                        )
                        if (index in badgeIndices) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "★",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Popup đang làm dở (sáng)", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 380, heightDp = 420)
@Composable
private fun QuizInProgressDialogLightPreview() {
    VoCatCloneTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            QuizInProgressDialog(
                inProgress = QuizInProgressUi(QuizMode.MULTIPLE_CHOICE, "4 months ago"),
                onDeleteAndStartNew = {},
                onLoadPrevious = {},
                onDismiss = {}
            )
        }
    }
}

