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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

@Composable
fun MultipleChoiceScreen(
    title: String,
    cards: List<FlashcardItem>,
    onExit: () -> Unit,
    autoNext: Boolean = true,
    delaySeconds: Float = 1f,
    autoRead: Boolean = false,
    sourceLang: String = "English (US)",
    onToggleMastered: ((FlashcardItem) -> Unit)? = null
) {
    val speak = rememberSpeaker(sourceLang)
    var masteredWords by remember(cards) {
        mutableStateOf(cards.filter { it.isMastered }.map { it.word }.toSet())
    }
    var deck by remember { mutableStateOf(cards) }
    var index by remember { mutableIntStateOf(0) }
    // Các nghĩa đã bấm ở từng câu
    var answers by remember { mutableStateOf(mapOf<Int, Set<String>>()) }
    var pending by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(deck, index, autoRead) {
        if (autoRead && index < deck.size) speak(deck[index].word)
    }

    fun toggleMastered(card: FlashcardItem) {
        masteredWords = if (card.word in masteredWords) masteredWords - card.word else masteredWords + card.word
        onToggleMastered?.invoke(card)
    }
    // Đáp án nhiễu lấy từ toàn bộ bộ từ, chỉ trộn một lần cho mỗi lượt
    val options = remember(deck) {
        deck.map { card ->
            (cards.filter { it.meaning != card.meaning }.shuffled()
                .distinctBy { it.meaning }.take(2) + card).shuffled()
        }
    }

    fun restart(newDeck: List<FlashcardItem>) {
        deck = newDeck; index = 0; answers = emptyMap(); pending = null
    }

    fun go(to: Int) {
        pending = null
        index = to
    }

    LaunchedEffect(pending) {
        val answered = pending ?: return@LaunchedEffect
        delay((delaySeconds * 1000).toLong().milliseconds)
        if (index == answered) index++
        pending = null
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBackIosNew, "Thoát") }
            Text(
                if (index < deck.size) title else "Trắc Nghiệm",
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.width(48.dp))
        }

        if (index < deck.size) {
            val card = deck[index]
            val tried = answers[index].orEmpty()
            val solved = card.meaning in tried
            Text("${index + 1}/${deck.size}")
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!solved) Text(card.word, style = MaterialTheme.typography.displaySmall)
                else CardDetail(card)
            }
            options[index].forEach { option ->
                val correct = option.meaning == card.meaning
                val picked = option.meaning in tried
                val color = when {
                    !picked -> MaterialTheme.colorScheme.outline
                    correct -> KnownColor
                    else -> UnknownColor
                }
                OutlinedButton(
                    onClick = {
                        if (!solved && !picked) {
                            answers = answers + (index to tried + option.meaning)
                            // Chỉ chuyển câu khi bấm đúng
                            if (correct && autoNext) pending = index
                        }
                    },
                    border = BorderStroke(if (picked) 2.dp else 1.dp, color),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 56.dp)
                ) {
                    Text(
                        if (!picked) option.meaning
                        else "${if (correct) "Đúng" else "Sai"}: ${option.meaning} / ${option.word}",
                        Modifier.fillMaxWidth(),
                        color = if (!picked) MaterialTheme.colorScheme.onSurface else color
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                MasteredButton(card.word in masteredWords) { toggleMastered(card) }
                OutlinedIconButton(onClick = { go(index - 1) }, enabled = index > 0) {
                    Icon(Icons.Outlined.ChevronLeft, "Câu trước")
                }
                OutlinedIconButton(onClick = { go(index + 1) }, enabled = solved) {
                    Icon(Icons.Outlined.ChevronRight, "Câu sau")
                }
                OutlinedIconButton(onClick = { speak(card.word) }) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, "Đọc từ")
                }
            }
        } else {
            // Chỉ tính đúng khi bấm trúng ngay lần đầu
            val wrong = deck.filterIndexed { i, card -> answers[i] != setOf(card.meaning) }
            ResultView(
                bookName = title,
                deck = deck,
                wrong = wrong,
                onRetryWrong = { restart(wrong) },
                onRetry = { restart(cards) },
                onExit = onExit,
                masteredWords = masteredWords,
                onToggleMastered = ::toggleMastered,
                sourceLang = sourceLang
            )
        }
    }
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MultipleChoicePreview() {
    VoCatCloneTheme {
        Surface { MultipleChoiceScreen("dog", sampleCards, onExit = {}) }
    }
}
