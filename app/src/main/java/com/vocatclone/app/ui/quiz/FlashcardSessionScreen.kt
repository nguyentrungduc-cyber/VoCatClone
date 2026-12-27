package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/** Dữ liệu một thẻ. Sau này map từ Word + WordMeaning của Room sang. */
data class FlashcardItem(
    val word: String,
    val meaning: String,
    val phonetic: String = "",
    val type: String = "",
    val synonyms: List<String> = emptyList(),
    val id: Long = 0L,
    val isMastered: Boolean = false
)

val sampleCards = listOf(
    FlashcardItem("bottle", "cái chai", "[bo ồ]", "danh từ", listOf("pitcher", "jar")),
    FlashcardItem("love", "yêu"),
    FlashcardItem("cat", "mèo")
)

internal val KnownColor = Color(0xFF3DBE96)
internal val UnknownColor = Color(0xFFE0B400)

@Composable
fun FlashcardSessionScreen(
    title: String,
    cards: List<FlashcardItem>,
    onExit: () -> Unit,
    autoRead: Boolean = false,
    sourceLang: String = "English (US)"
) {
    val speak = rememberSpeaker(sourceLang)
    var deck by remember { mutableStateOf(cards) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(listOf<FlashcardItem>()) }

    LaunchedEffect(deck, index, autoRead) {
        if (autoRead && index < deck.size) speak(deck[index].word)
    }

    fun restart(newDeck: List<FlashcardItem>) {
        deck = newDeck; index = 0; revealed = false; wrong = emptyList()
    }

    fun answer(known: Boolean) {
        if (!known) wrong = wrong + deck[index]
        index++
        revealed = false
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBackIosNew, "Thoát") }
            Text(
                if (index < deck.size) title else "Thẻ Ghi Nhớ",
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.width(48.dp))
        }

        if (index < deck.size) {
            val card = deck[index]
            OutlinedCard(
                onClick = { revealed = !revealed },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp)
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${index + 1}/${deck.size}", Modifier.align(Alignment.Start))
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (revealed) CardDetail(card)
                        else Text(card.meaning, style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        if (revealed) "Chạm để ẩn" else "Chạm để xem từ vựng",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                AnswerButton(UnknownColor, "Chưa thuộc", { answer(false) }) { Icon(Icons.Outlined.Close, it) }
                AnswerButton(KnownColor, "Đã thuộc", { answer(true) }) { Icon(Icons.Outlined.RadioButtonUnchecked, it) }
                AnswerButton(MaterialTheme.colorScheme.outline, "Phát âm", { speak(card.word) }) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, it)
                }
            }
        } else {
            ResultView(title, deck, wrong, { restart(wrong) }, { restart(cards) }, onExit, sourceLang = sourceLang)
        }
    }
}

@Composable
internal fun CardDetail(card: FlashcardItem) {
    Text(card.word, style = MaterialTheme.typography.displaySmall)
    Text(card.phonetic, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("${card.type} · ${card.meaning}", style = MaterialTheme.typography.titleMedium)
    if (card.synonyms.isNotEmpty()) {
        HorizontalDivider()
        Text("Từ đồng nghĩa: ${card.synonyms.joinToString()}")
    }
}

@Composable
private fun AnswerButton(color: Color, label: String, onClick: () -> Unit, icon: @Composable (String) -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        modifier = Modifier.size(64.dp),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(2.dp, color)
    ) { icon(label) }
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FlashcardSessionPreview() {
    VoCatCloneTheme {
        Surface { FlashcardSessionScreen("dog", sampleCards, onExit = {}) }
    }
}
