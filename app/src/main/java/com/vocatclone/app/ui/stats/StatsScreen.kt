package com.vocatclone.app.ui.stats

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/**
 * Màn hình Thống kê tiến độ học tập (biểu đồ + số liệu tổng quan + tiến độ từng bộ từ vựng).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    stats: StudyStatsUi,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Thống kê học tập") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onBackground,
                    navigationIconContentColor = colors.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MasterySummaryCard(stats)

            // Lưới 2x2 các chỉ số chính
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    icon = Icons.Outlined.Book,
                    label = "Tổng số từ",
                    value = "${stats.totalWords}",
                    tint = colors.primary,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    icon = Icons.Outlined.CheckCircleOutline,
                    label = "Đã thuộc",
                    value = "${stats.masteredWords}",
                    tint = Color(0xFF3DBE96),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    icon = Icons.Outlined.Refresh,
                    label = "Tổng lượt ôn",
                    value = "${stats.totalReviews}",
                    tint = colors.tertiary,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    icon = Icons.Outlined.AutoGraph,
                    label = "Ôn hôm nay",
                    value = "${stats.reviewedTodayCount}",
                    tint = colors.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            WeeklyReviewChartCard(stats.last7Days)

            BookcasesProgressCard(stats.bookcases)
        }
    }
}

@Composable
private fun MasterySummaryCard(stats: StudyStatsUi) {
    val colors = MaterialTheme.colorScheme
    val ratio = if (stats.totalWords == 0) 0f else stats.masteredWords.toFloat() / stats.totalWords
    val percent = (ratio * 100).toInt()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF3DBE96),
                    trackColor = colors.surfaceVariant,
                    strokeWidth = 9.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tỷ lệ ghi nhớ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Text(
                    text = "${stats.masteredWords} / ${stats.totalWords} từ đã thuộc",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Chuỗi ôn tập: ${stats.streakDays} ngày",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyReviewChartCard(days: List<DailyReviewStat>) {
    val colors = MaterialTheme.colorScheme
    val maxCount = (days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Hoạt động 7 ngày gần đây",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                text = "Số từ đã ôn theo từng ngày",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            if (days.isEmpty()) {
                Text(
                    text = "Chưa có dữ liệu ôn tập",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { index, item ->
                        val isToday = index == days.lastIndex
                        val fraction = if (item.count == 0) 0.04f else (item.count.toFloat() / maxCount).coerceAtLeast(0.12f)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = if (item.count > 0) "${item.count}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) colors.primary else colors.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .fillMaxHeight(fraction)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            when {
                                                item.count == 0 -> colors.surfaceVariant
                                                isToday -> colors.primary
                                                else -> colors.primary.copy(alpha = 0.65f)
                                            }
                                        )
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isToday) colors.primary else colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookcasesProgressCard(bookcases: List<BookcaseProgressUi>) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tiến độ theo bộ từ vựng",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            if (bookcases.isEmpty()) {
                Text(
                    text = "Chưa có bộ từ vựng nào. Hãy thêm từ ở tab Vocabulary hoặc làm bài Quiz để bắt đầu theo dõi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                bookcases.forEach { bc ->
                    val progress = if (bc.total == 0) 0f else bc.mastered.toFloat() / bc.total
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = bc.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${bc.mastered}/${bc.total}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF3DBE96),
                            trackColor = colors.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private val previewStats = StudyStatsUi(
    totalWords = 42,
    masteredWords = 28,
    unmasteredWords = 14,
    totalReviews = 96,
    reviewedTodayCount = 12,
    streakDays = 4,
    last7Days = listOf(
        DailyReviewStat("T3", 20261221, 0),
        DailyReviewStat("T4", 20261222, 6),
        DailyReviewStat("T5", 20261223, 0),
        DailyReviewStat("T6", 20261224, 5),
        DailyReviewStat("T7", 20261225, 9),
        DailyReviewStat("CN", 20261226, 7),
        DailyReviewStat("Nay", 20261227, 12)
    ),
    bookcases = listOf(
        BookcaseProgressUi(1, "Household items", 14, 18),
        BookcaseProgressUi(2, "Travel", 9, 14),
        BookcaseProgressUi(3, "Kitchen", 5, 10)
    )
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, widthDp = 390, heightDp = 844)
@Composable
private fun StatsScreenLightPreview() {
    VoCatCloneTheme {
        StatsScreen(stats = previewStats)
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 390, heightDp = 844)
@Composable
private fun StatsScreenDarkPreview() {
    VoCatCloneTheme {
        StatsScreen(stats = previewStats)
    }
}
