package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vocatclone.app.R
import com.vocatclone.app.ui.home.BookcaseUi
import com.vocatclone.app.ui.home.BookshelfUi
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import kotlin.math.roundToInt

/**
 * Hộp thoại cài đặt trước khi bắt đầu một lượt Quiz / Blinker (4 tab: Scope, View, Voice, Others),
 * bám sát giao diện của VoCat gốc với chú mèo Nero thò đầu góc trên trái và thanh "Start N-Question Quiz" cố định ở đáy.
 *
 * Chỉ vẽ giao diện (state hoisting): toàn bộ cấu hình nằm ở [config] và danh sách tủ sách truyền qua [shelves].
 */
@Composable
fun QuizSetupDialog(
    config: QuizSetupConfig,
    shelves: List<BookshelfUi>,
    onConfigChange: (QuizSetupConfig) -> Unit,
    onResetScope: () -> Unit,
    onStartQuiz: (QuizSetupConfig) -> Unit,
    onDismiss: () -> Unit,
    initialTab: QuizSetupTab = QuizSetupTab.SCOPE
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var showScopePicker by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        QuizSetupCard(
            config = config,
            shelves = shelves,
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            onConfigChange = onConfigChange,
            onOpenScopePicker = { showScopePicker = true },
            onResetScope = onResetScope,
            onStartQuiz = { onStartQuiz(config) },
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        )
    }

    if (showScopePicker) {
        QuizScopePickerDialog(
            shelves = shelves,
            selectedIds = config.selectedBookcaseIds,
            onConfirm = { ids ->
                showScopePicker = false
                onConfigChange(config.copy(selectedBookcaseIds = ids))
            },
            onDismiss = { showScopePicker = false }
        )
    }
}

/**
 * Bản thân thẻ cài đặt 4 tab (tách riêng khỏi `Dialog` để nhúng trực tiếp vào `@Preview`).
 */
@Composable
fun QuizSetupCard(
    config: QuizSetupConfig,
    shelves: List<BookshelfUi>,
    selectedTab: QuizSetupTab,
    onSelectTab: (QuizSetupTab) -> Unit,
    onConfigChange: (QuizSetupConfig) -> Unit,
    onOpenScopePicker: () -> Unit,
    onResetScope: () -> Unit,
    onStartQuiz: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val counts = remember(config, shelves) { config.computeWordCounts(shelves) }
    val canStart = counts.questionCount > 0

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier
                .padding(top = PEEKING_CAT_OVERHANG)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // ----- Thanh tiêu đề: tên chế độ + nút đóng -----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 10.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = quizModeLabel(config.mode),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.quiz_close),
                            tint = colors.onSurface
                        )
                    }
                }

                // ----- 4 tab: Scope | View | Voice | Others -----
                TabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = colors.surface,
                    contentColor = colors.tertiary,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab.ordinal]),
                            color = colors.tertiary
                        )
                    }
                ) {
                    QuizSetupTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        Tab(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            text = {
                                Text(
                                    text = stringResource(tabTitleRes(tab)),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) colors.tertiary else colors.onSurface
                                )
                            }
                        )
                    }
                }

                // ----- Nội dung cuộn của từng tab -----
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    when (selectedTab) {
                        QuizSetupTab.SCOPE -> ScopeTabContent(
                            config = config,
                            shelves = shelves,
                            counts = counts,
                            onConfigChange = onConfigChange,
                            onOpenScopePicker = onOpenScopePicker,
                            onResetScope = onResetScope
                        )
                        QuizSetupTab.VIEW -> ViewTabContent(
                            config = config,
                            onConfigChange = onConfigChange
                        )
                        QuizSetupTab.VOICE -> VoiceTabContent(
                            config = config,
                            onConfigChange = onConfigChange
                        )
                        QuizSetupTab.OTHERS -> OthersTabContent(
                            config = config,
                            onConfigChange = onConfigChange
                        )
                    }
                }

                // ----- Đáy cố định: tóm tắt phạm vi + nút Start N-Question Quiz -----
                HorizontalDivider(color = colors.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (counts.matchingTotal > 0) {
                            stringResource(
                                R.string.quiz_summary_format,
                                counts.selectedVocabularyCount,
                                counts.matchingTotal
                            )
                        } else {
                            stringResource(R.string.quiz_summary_empty)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (counts.matchingTotal > 0) colors.primary else colors.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onStartQuiz,
                        enabled = canStart,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (canStart) colors.onSurface else colors.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = config.mode.icon(),
                                contentDescription = null,
                                tint = if (canStart) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.CenterStart)
                            )
                            Text(
                                text = stringResource(R.string.quiz_start_button, counts.questionCount),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (canStart) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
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

// =======================================================================================
// Tab 1: Scope
// =======================================================================================

@Composable
private fun ScopeTabContent(
    config: QuizSetupConfig,
    shelves: List<BookshelfUi>,
    counts: ScopeWordCounts,
    onConfigChange: (QuizSetupConfig) -> Unit,
    onOpenScopePicker: () -> Unit,
    onResetScope: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pinkSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.tertiary
    )

    // 1. Study method (Classic | FSRS ★)
    SetupSectionTitle(stringResource(R.string.quiz_study_method))
    Spacer(Modifier.height(10.dp))
    SegmentedSelector(
        options = listOf(
            stringResource(R.string.quiz_method_classic),
            stringResource(R.string.quiz_method_fsrs)
        ),
        selectedIndex = config.studyMethod.ordinal,
        badgeIndices = setOf(1),
        onSelect = { idx -> onConfigChange(config.copy(studyMethod = QuizStudyMethod.entries[idx])) }
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(
            if (config.studyMethod == QuizStudyMethod.CLASSIC) R.string.quiz_method_classic_desc
            else R.string.quiz_method_fsrs_desc
        ),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )

    SectionDivider()

    // 2. Limit the number of quiz
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.quiz_limit_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.quiz_limitless),
            style = MaterialTheme.typography.bodyMedium,
            color = if (config.isLimitless) colors.tertiary else colors.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = config.isLimitless,
            onCheckedChange = { limitless ->
                val defaultCustom = counts.matchingTotal.coerceAtLeast(1)
                onConfigChange(
                    config.copy(
                        isLimitless = limitless,
                        customLimit = if (!limitless) config.customLimit.coerceIn(1, defaultCustom) else config.customLimit
                    )
                )
            },
            colors = pinkSwitchColors
        )
    }
    Spacer(Modifier.height(8.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!config.isLimitless && counts.matchingTotal > 1) {
                Slider(
                    value = counts.questionCount.toFloat(),
                    onValueChange = { v -> onConfigChange(config.copy(customLimit = v.roundToInt().coerceAtLeast(1))) },
                    valueRange = 1f..counts.matchingTotal.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.tertiary,
                        activeTrackColor = colors.tertiary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = "${counts.questionCount}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.quiz_ea_suffix),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }

    SectionDivider()

    // 3. Quiz Scope (chọn bộ từ vựng)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.quiz_scope_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onResetScope, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.quiz_scope_reset),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    val selectedSets = config.selectedBookcases(shelves)
    val scopeLabel = when {
        selectedSets.isEmpty() -> stringResource(R.string.quiz_scope_empty)
        selectedSets.size == 1 -> selectedSets.first().name
        else -> stringResource(R.string.quiz_scope_more_format, selectedSets.first().name, selectedSets.size - 1)
    }
    ScopeSelectorRow(
        icon = Icons.Outlined.Book,
        text = scopeLabel,
        onClick = onOpenScopePicker
    )
    Spacer(Modifier.height(8.dp))
    ScopeSelectorRow(
        icon = Icons.Outlined.CalendarMonth,
        text = stringResource(R.string.quiz_scope_all_dates),
        onClick = null
    )

    SectionDivider()

    // 4. Quiz Targets (mặt hỏi ① và mặt đáp ✓)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.quiz_targets_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    val next = if (config.targetOrderMode == TargetOrderMode.SEQUENTIAL) {
                        TargetOrderMode.RANDOM
                    } else {
                        TargetOrderMode.SEQUENTIAL
                    }
                    onConfigChange(config.copy(targetOrderMode = next))
                }
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(
                    if (config.targetOrderMode == TargetOrderMode.SEQUENTIAL) R.string.quiz_targets_sequential
                    else R.string.quiz_targets_random
                ),
                fontSize = 11.sp,
                color = colors.tertiary
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    val targetFields = remember { QuizWordField.entries.filter { it.canBeTarget } }
    TwoColumnGrid(items = targetFields) { field ->
        val isQuestion = field == config.questionField
        val isAnswer = field == config.answerField
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onConfigChange(config.withTargetClicked(field)) }
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                isQuestion -> Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(1.3.dp, colors.tertiary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "1", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.tertiary)
                }
                isAnswer -> Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                else -> Icon(
                    imageVector = Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = colors.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(fieldLabelRes(field)),
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isQuestion -> colors.tertiary
                    isAnswer -> colors.onSurface
                    else -> colors.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    SectionDivider()

    // 5. Mark (Chưa thuộc / Đã thuộc — khớp cột WordEntity.isMastered)
    SetupSectionTitle(stringResource(R.string.quiz_mark_title))
    Spacer(Modifier.height(8.dp))
    MarkCheckboxRow(
        label = stringResource(R.string.quiz_mark_unmastered, counts.unmasteredCount),
        pawTint = colors.tertiary,
        checked = config.includeUnmastered,
        onToggle = { onConfigChange(config.copy(includeUnmastered = !config.includeUnmastered)) }
    )
    MarkCheckboxRow(
        label = stringResource(R.string.quiz_mark_mastered, counts.masteredCount),
        pawTint = colors.primary,
        checked = config.includeMastered,
        onToggle = { onConfigChange(config.copy(includeMastered = !config.includeMastered)) }
    )

    SectionDivider()

    // 6. Sort By
    SetupSectionTitle(stringResource(R.string.quiz_sort_title))
    Spacer(Modifier.height(6.dp))
    QuizSortOrder.entries.forEach { order ->
        val selected = config.sortOrder == order
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onConfigChange(config.copy(sortOrder = order)) }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(sortLabelRes(order)),
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) colors.tertiary else colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = colors.tertiary)
            )
        }
    }
}

// =======================================================================================
// Tab 2: View
// =======================================================================================

@Composable
private fun ViewTabContent(
    config: QuizSetupConfig,
    onConfigChange: (QuizSetupConfig) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    SetupSectionTitle(stringResource(R.string.quiz_displayed_items))
    Spacer(Modifier.height(10.dp))

    TwoColumnGrid(items = QuizWordField.entries) { field ->
        val shown = field in config.displayedFields
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    val next = if (shown) {
                        // Giữ lại ít nhất 1 trường hiển thị để thẻ Quiz không bị trắng trơn
                        if (config.displayedFields.size > 1) config.displayedFields - field else config.displayedFields
                    } else {
                        config.displayedFields + field
                    }
                    onConfigChange(config.copy(displayedFields = next))
                }
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (shown) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                contentDescription = null,
                tint = if (shown) colors.tertiary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(fieldLabelRes(field)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (shown) colors.tertiary else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    SectionDivider()
    SetupSwitchRow(
        label = stringResource(R.string.quiz_show_vocab_name),
        checked = config.showVocabularyName,
        onCheckedChange = { onConfigChange(config.copy(showVocabularyName = it)) }
    )
    SectionDivider()
    SetupSwitchRow(
        label = stringResource(R.string.quiz_keep_aspect_ratio),
        checked = config.keepImageAspectRatio,
        onCheckedChange = { onConfigChange(config.copy(keepImageAspectRatio = it)) }
    )
    SectionDivider()
    SetupSwitchRow(
        label = stringResource(R.string.quiz_show_prev_answer),
        checked = config.showPreviousCardAnswer,
        onCheckedChange = { onConfigChange(config.copy(showPreviousCardAnswer = it)) }
    )
}

// =======================================================================================
// Tab 3: Voice
// =======================================================================================

@Composable
private fun VoiceTabContent(
    config: QuizSetupConfig,
    onConfigChange: (QuizSetupConfig) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    SetupSectionTitle(stringResource(R.string.quiz_voice_target))
    Spacer(Modifier.height(10.dp))

    TwoColumnGrid(items = QuizVoiceTarget.entries) { target ->
        val active = target in config.voiceTargets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    val next = if (active) config.voiceTargets - target else config.voiceTargets + target
                    onConfigChange(config.copy(voiceTargets = next))
                }
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                tint = if (active) colors.tertiary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(voiceTargetLabelRes(target)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (active) colors.tertiary else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    SectionDivider()
    SetupSwitchRow(
        label = stringResource(R.string.quiz_auto_read),
        checked = config.autoRead,
        onCheckedChange = { onConfigChange(config.copy(autoRead = it)) }
    )
}

// =======================================================================================
// Tab 4: Others
// =======================================================================================

@Composable
private fun OthersTabContent(
    config: QuizSetupConfig,
    onConfigChange: (QuizSetupConfig) -> Unit
) {
    SetupSectionTitle(stringResource(R.string.quiz_auto_marking))
    Spacer(Modifier.height(10.dp))
    SegmentedSelector(
        options = listOf(
            stringResource(R.string.quiz_auto_marking_off),
            stringResource(R.string.quiz_auto_marking_by_answer),
            stringResource(R.string.quiz_method_fsrs)
        ),
        selectedIndex = config.autoMarking.ordinal,
        badgeIndices = setOf(2),
        onSelect = { idx -> onConfigChange(config.copy(autoMarking = AutoMarkingMode.entries[idx])) }
    )

    SectionDivider()
    SetupSwitchRow(
        label = stringResource(R.string.quiz_cheering_message),
        checked = config.cheeringMessage,
        onCheckedChange = { onConfigChange(config.copy(cheeringMessage = it)) }
    )
}

// =======================================================================================
// Các thành phần con dùng chung trong hộp thoại Setup
// =======================================================================================

@Composable
private fun SetupSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(vertical = 14.dp)
    )
}

@Composable
private fun ScopeSelectorRow(
    icon: ImageVector,
    text: String,
    onClick: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceVariant.copy(alpha = 0.55f))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = 14.dp, vertical = 12.dp)

    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MarkCheckboxRow(
    label: String,
    pawTint: Color,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = Icons.Outlined.Pets, contentDescription = null, tint = pawTint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = colors.tertiary)
        )
    }
}

@Composable
private fun SetupSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.tertiary
            )
        )
    }
}

/** Lưới 2 cột gọn nhẹ không dùng LazyVerticalGrid (để đặt được bên trong Column có verticalScroll). */
@Composable
private fun <T> TwoColumnGrid(
    items: List<T>,
    itemContent: @Composable (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) { itemContent(pair[0]) }
                Box(modifier = Modifier.weight(1f)) {
                    if (pair.size > 1) itemContent(pair[1])
                }
            }
        }
    }
}

@StringRes
private fun tabTitleRes(tab: QuizSetupTab): Int = when (tab) {
    QuizSetupTab.SCOPE -> R.string.quiz_tab_scope
    QuizSetupTab.VIEW -> R.string.quiz_tab_view
    QuizSetupTab.VOICE -> R.string.quiz_tab_voice
    QuizSetupTab.OTHERS -> R.string.quiz_tab_others
}

@StringRes
private fun fieldLabelRes(field: QuizWordField): Int = when (field) {
    QuizWordField.WORD -> R.string.quiz_field_word
    QuizWordField.MEANING -> R.string.quiz_field_meaning
    QuizWordField.PRONUNCIATION -> R.string.quiz_field_pronunciation
    QuizWordField.PART_OF_SPEECH -> R.string.quiz_field_pos
    QuizWordField.EXAMPLE_ORIGINAL -> R.string.quiz_field_example_en
    QuizWordField.EXAMPLE_TRANSLATION -> R.string.quiz_field_example_vi
    QuizWordField.SYNONYM -> R.string.quiz_field_synonym
    QuizWordField.DESCRIPTION -> R.string.quiz_field_description
    QuizWordField.IMAGE -> R.string.quiz_field_image
}

@StringRes
private fun voiceTargetLabelRes(target: QuizVoiceTarget): Int = when (target) {
    QuizVoiceTarget.PROBLEM -> R.string.quiz_voice_problem
    QuizVoiceTarget.ANSWER -> R.string.quiz_voice_answer
    QuizVoiceTarget.WORD -> R.string.quiz_field_word
    QuizVoiceTarget.MEANING -> R.string.quiz_field_meaning
    QuizVoiceTarget.PRONUNCIATION -> R.string.quiz_field_pronunciation
    QuizVoiceTarget.PART_OF_SPEECH -> R.string.quiz_field_pos
    QuizVoiceTarget.EXAMPLE_ORIGINAL -> R.string.quiz_field_example_en
    QuizVoiceTarget.EXAMPLE_TRANSLATION -> R.string.quiz_field_example_vi
    QuizVoiceTarget.SYNONYM -> R.string.quiz_field_synonym
    QuizVoiceTarget.DESCRIPTION -> R.string.quiz_field_description
}

@StringRes
private fun sortLabelRes(order: QuizSortOrder): Int = when (order) {
    QuizSortOrder.LATEST -> R.string.quiz_sort_latest
    QuizSortOrder.OLDEST -> R.string.quiz_sort_oldest
    QuizSortOrder.A_Z -> R.string.quiz_sort_az
    QuizSortOrder.Z_A -> R.string.quiz_sort_za
    QuizSortOrder.RANDOM -> R.string.quiz_sort_random
}

// ---------------------------------------------------------------------------------------
// Preview — kiểm tra trực quan từng tab ở cả chế độ Sáng và Xanh Đen, không cần database
// ---------------------------------------------------------------------------------------

private val previewShelves = listOf(
    BookshelfUi(
        id = 1,
        name = "English vlog-home",
        bookcases = listOf(
            BookcaseUi(1, "Household items", "English (US)", "Vietnamese", wordCount = 80, masteredCount = 78),
            BookcaseUi(2, "Supermarket", "English (US)", "Vietnamese", wordCount = 67, masteredCount = 61),
            BookcaseUi(3, "Hotel", "English (US)", "Vietnamese", wordCount = 55, masteredCount = 50)
        )
    )
)

@Preview(showBackground = true, name = "Setup - Tab Scope (sáng)", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 390, heightDp = 760)
@Composable
private fun QuizSetupScopeLightPreview() {
    VoCatCloneTheme {
        QuizSetupCard(
            config = QuizSetupConfig(selectedBookcaseIds = setOf(1L, 2L, 3L)),
            shelves = previewShelves,
            selectedTab = QuizSetupTab.SCOPE,
            onSelectTab = {},
            onConfigChange = {},
            onOpenScopePicker = {},
            onResetScope = {},
            onStartQuiz = {},
            onDismiss = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, name = "Setup - Tab View (tối)", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 680)
@Composable
private fun QuizSetupViewDarkPreview() {
    VoCatCloneTheme {
        QuizSetupCard(
            config = QuizSetupConfig(selectedBookcaseIds = setOf(1L, 2L, 3L)),
            shelves = previewShelves,
            selectedTab = QuizSetupTab.VIEW,
            onSelectTab = {},
            onConfigChange = {},
            onOpenScopePicker = {},
            onResetScope = {},
            onStartQuiz = {},
            onDismiss = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, name = "Setup - Tab Voice & Others (sáng)", uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 390, heightDp = 560)
@Composable
private fun QuizSetupOthersLightPreview() {
    VoCatCloneTheme {
        QuizSetupCard(
            config = QuizSetupConfig(selectedBookcaseIds = setOf(1L, 2L, 3L)),
            shelves = previewShelves,
            selectedTab = QuizSetupTab.OTHERS,
            onSelectTab = {},
            onConfigChange = {},
            onOpenScopePicker = {},
            onResetScope = {},
            onStartQuiz = {},
            onDismiss = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
