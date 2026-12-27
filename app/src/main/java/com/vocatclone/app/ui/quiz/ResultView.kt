package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun ColumnScope.ResultView(
    bookName: String,
    deck: List<FlashcardItem>,
    wrong: List<FlashcardItem>,
    onRetryWrong: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    masteredWords: Set<String>? = null,
    onToggleMastered: ((FlashcardItem) -> Unit)? = null,
    sourceLang: String = "English (US)"
) {
    val speak = rememberSpeaker(sourceLang)
    var localMastered by remember(deck) {
        mutableStateOf(deck.filter { it.isMastered }.map { it.word }.toSet())
    }
    val currentMastered = masteredWords ?: localMastered
    val toggle: (FlashcardItem) -> Unit = { card ->
        if (onToggleMastered != null) {
            onToggleMastered(card)
        } else {
            localMastered = if (card.word in localMastered) localMastered - card.word else localMastered + card.word
        }
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        ScoreRing(deck.size - wrong.size, deck.size)
        deck.forEachIndexed { i, card ->
            HorizontalDivider()
            ResultItem(
                number = i + 1,
                bookName = bookName,
                card = card,
                color = if (card in wrong) UnknownColor else KnownColor,
                isMastered = card.word in currentMastered,
                onToggleMastered = { toggle(card) },
                onSpeak = { speak(card.word) }
            )
        }
    }
    HorizontalDivider()
    ResultButton("Thử lại!", MaterialTheme.colorScheme.onSurface, onRetry)
    if (wrong.isNotEmpty()) ResultButton("Làm lại ${wrong.size} câu sai", UnknownColor, onRetryWrong)
    else ResultButton("Thoát bài kiểm tra", MaterialTheme.colorScheme.onSurface, onExit)
}

@Composable
internal fun MasteredButton(isMastered: Boolean, onClick: () -> Unit) {
    val color = if (isMastered) KnownColor else MaterialTheme.colorScheme.outline
    OutlinedIconButton(onClick = onClick, border = BorderStroke(2.dp, color)) {
        Icon(
            Icons.Outlined.Pets,
            if (isMastered) "Đã thuộc" else "Chưa thuộc",
            tint = color
        )
    }
}

@Composable
private fun ScoreRing(correct: Int, total: Int) {
    val ratio = if (total == 0) 0f else correct.toFloat() / total
    val dot = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center) {
        // Nền chấm tròn toả ra quanh điểm số
        Canvas(Modifier.fillMaxSize()) {
            for (ring in 0..6) {
                val radius = (112 + ring * 10).dp.toPx()
                repeat(60) { n ->
                    val angle = (n + ring % 2 * 0.5f) * 2 * PI.toFloat() / 60
                    drawCircle(
                        dot,
                        radius = (2 + ring * 0.4f).dp.toPx(),
                        center = center + Offset(cos(angle) * radius, sin(angle) * radius)
                    )
                }
            }
        }
        CircularProgressIndicator(
            progress = { ratio },
            modifier = Modifier.size(190.dp),
            color = if (ratio == 1f) KnownColor else UnknownColor,
            trackColor = UnknownColor.copy(alpha = 0.25f),
            strokeWidth = 5.dp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(ratio * 100).toInt()}", fontSize = 72.sp)
            Text("$correct / $total", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultItem(
    number: Int,
    bookName: String,
    card: FlashcardItem,
    color: Color,
    isMastered: Boolean,
    onToggleMastered: () -> Unit,
    onSpeak: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$number.  $bookName", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            MasteredButton(isMastered, onToggleMastered)
            IconButton(onClick = onSpeak) {
                Icon(Icons.AutoMirrored.Outlined.VolumeUp, "Phát âm")
            }
        }
        Text(card.word, color = color, style = MaterialTheme.typography.headlineSmall)
        if (card.phonetic.isNotBlank()) Text(card.phonetic, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (card.type.isNotBlank()) Tag(card.type, MaterialTheme.colorScheme.primary)
            Tag(card.meaning)
        }
        if (card.synonyms.isNotEmpty()) {
            Text("Từ đồng nghĩa", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                card.synonyms.forEach { Tag(it) }
            }
        }
    }
}

@Composable
private fun Tag(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = color)
    }
}

@Composable
private fun ResultButton(text: String, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
    ) {
        Icon(Icons.Outlined.Refresh, null)
        Text(text, Modifier.padding(start = 8.dp))
    }
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ResultPreview() {
    VoCatCloneTheme {
        Surface {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                ResultView("dog", sampleCards, sampleCards, {}, {}, {})
            }
        }
    }
}
