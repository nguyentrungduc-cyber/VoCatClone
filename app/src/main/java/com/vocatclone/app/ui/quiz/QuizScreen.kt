package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.R
import com.vocatclone.app.ui.components.MainTab
import com.vocatclone.app.ui.components.VoCatBottomBar
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/**
 * Màn hình tab "Quiz" (Câu đố) — bám sát giao diện VoCat gốc:
 * - Nhóm **Learning**: thẻ **Blinker** ("Watch and listen over and over!") có chú mèo Nero bám mép trên góc phải.
 * - Nhóm **Quiz**: khung 3 chế độ **Flash Card**, **Multiple Choice**, **Dictation**.
 * - Nút **Continue the ... quiz >** (chỉ hiện khi có bài Quiz đang làm dở [inProgressQuiz]).
 *
 * Màn hình CHỈ vẽ giao diện (state hoisting), không phụ thuộc database hay Firebase nên chạy được `@Preview`.
 */
@Composable
fun QuizScreen(
    modifier: Modifier = Modifier,
    inProgressQuiz: QuizInProgressUi? = null,
    onModeClick: (QuizMode) -> Unit = {},
    onContinueClick: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        // ----- Nhóm 1: Learning (Blinker + mèo Nero bám góc phải) -----
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.quiz_section_learning),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                modifier = Modifier.align(Alignment.TopStart)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
            ) {
                BlinkerCard(
                    onClick = { onModeClick(QuizMode.BLINKER) },
                    modifier = Modifier
                        .padding(top = PEEKING_CAT_OVERHANG)
                        .fillMaxWidth()
                )
                PeekingCat(
                    fillColor = colors.background,
                    lineColor = colors.onBackground,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 22.dp)
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        // ----- Nhóm 2: Quiz (Flash Card / Multiple Choice / Dictation) -----
        Text(
            text = stringResource(R.string.quiz_section_quiz),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )
        Spacer(Modifier.height(14.dp))
        QuizModesCard(onModeClick = onModeClick)

        // ----- Nút tiếp tục bài Quiz đang làm dở (nếu có) -----
        if (inProgressQuiz != null) {
            Spacer(Modifier.height(24.dp))
            ContinueQuizButton(
                inProgress = inProgressQuiz,
                onClick = onContinueClick,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

/** Thẻ lớn của chế độ Blinker: biểu tượng lấp lánh + tiêu đề màu nhấn + dòng mô tả căn giữa. */
@Composable
private fun BlinkerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)

    Surface(
        shape = shape,
        color = colors.background,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = QuizMode.BLINKER.icon(),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.quiz_mode_blinker),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary
                )
            }
            Text(
                text = stringResource(R.string.quiz_blinker_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

/** Khung bo tròn chứa 3 dòng chế độ Quiz ngăn cách bằng đường kẻ mảnh. */
@Composable
private fun QuizModesCard(onModeClick: (QuizMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val quizModes = listOf(QuizMode.FLASH_CARD, QuizMode.MULTIPLE_CHOICE, QuizMode.DICTATION)

    Surface(
        shape = shape,
        color = colors.background,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            quizModes.forEachIndexed { index, mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onModeClick(mode) }
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = mode.icon(),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = quizModeLabel(mode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary
                    )
                }
                if (index < quizModes.lastIndex) {
                    HorizontalDivider(
                        color = colors.outlineVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

/** Nút viền màu nhấn "Continue the ... quiz >" ở dưới cùng. */
@Composable
private fun ContinueQuizButton(
    inProgress: QuizInProgressUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val modeName = quizModeLabel(inProgress.mode)

    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.primary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = inProgress.mode.icon(),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.quiz_continue_format, modeName),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = colors.primary
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ---------------------------------------------------------------------------------------
// Preview — giao diện Sáng / Xanh Đen và trạng thái có bài Quiz làm dở
// ---------------------------------------------------------------------------------------

@Preview(showBackground = true, name = "Tab Quiz - Sáng (có bài làm dở)", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 390, heightDp = 844)
@Composable
private fun QuizScreenLightPreview() {
    VoCatCloneTheme {
        Scaffold(bottomBar = { VoCatBottomBar(selected = MainTab.QUIZ, onSelect = {}) }) { padding ->
            QuizScreen(
                modifier = Modifier.padding(padding),
                inProgressQuiz = QuizInProgressUi(QuizMode.MULTIPLE_CHOICE, "4 months ago")
            )
        }
    }
}

@Preview(showBackground = true, name = "Tab Quiz - Xanh Đen", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 844)
@Composable
private fun QuizScreenDarkPreview() {
    VoCatCloneTheme {
        Scaffold(bottomBar = { VoCatBottomBar(selected = MainTab.QUIZ, onSelect = {}) }) { padding ->
            QuizScreen(modifier = Modifier.padding(padding))
        }
    }
}
