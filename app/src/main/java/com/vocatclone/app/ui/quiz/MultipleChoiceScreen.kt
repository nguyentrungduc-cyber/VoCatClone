package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * Sinh danh sách lựa chọn cho một câu Trắc nghiệm gồm đáp án đúng [target] và tối đa `maxChoices - 1`
 * đáp án nhiễu từ [pool]. Khi [adaptive] = true, ưu tiên các từ nhiễu có cùng từ loại và khoảng cách
 * chỉnh sửa Levenshtein gần với [target] nhất (đồng thời loại trừ mọi từ có chung nghĩa đơn lẻ).
 */
internal fun buildMultipleChoiceOptions(
    target: FlashcardItem,
    pool: List<FlashcardItem>,
    maxChoices: Int = 4,
    adaptive: Boolean = false,
    random: Random = Random.Default
): List<FlashcardItem> {
    if (adaptive) {
        return AdaptiveQuizEngine.buildSmartMultipleChoiceOptions(target, pool, maxChoices, random)
    }
    val targetMeanings = AdaptiveQuizEngine.normalizedMeaningSet(target.meaning)
    val targetMeaningKey = target.meaning.trim().lowercase()
    val distractors = pool
        .asSequence()
        .filter { candidate ->
            candidate.meaning.isNotBlank() &&
                candidate.meaning.trim().lowercase() != targetMeaningKey &&
                AdaptiveQuizEngine.normalizedMeaningSet(candidate.meaning).none { it in targetMeanings }
        }
        .distinctBy { it.meaning.trim().lowercase() }
        .toList()
        .shuffled(random)
        .take((maxChoices - 1).coerceAtLeast(0))
    return (distractors + target).shuffled(random)
}

/** Chỉ tính đúng nếu ở câu `i` người dùng bấm trúng đáp án ngay ở lần chọn đầu tiên. */
internal fun evaluateMultipleChoiceWrong(
    deck: List<FlashcardItem>,
    answers: Map<Int, Set<String>>
): List<FlashcardItem> = deck.filterIndexed { i, card -> answers[i] != setOf(card.meaning) }

@Composable
fun MultipleChoiceScreen(
    title: String,
    cards: List<FlashcardItem>,
    onExit: () -> Unit,
    autoNext: Boolean = true,
    delaySeconds: Float = 1f,
    autoRead: Boolean = false,
    sourceLang: String = "English (US)",
    autoGrade: Boolean = true,
    distractorPool: List<FlashcardItem> = cards,
    adaptiveDistractors: Boolean = false,
    onToggleMastered: ((FlashcardItem) -> Unit)? = null,
    onSetMastered: ((FlashcardItem, Boolean) -> Unit)? = null,
    onSessionComplete: ((Map<Long, Boolean>) -> Unit)? = null
) {
    val speak = rememberSpeaker(sourceLang)
    var masteredWords by remember(cards) {
        mutableStateOf(cards.filter { it.isMastered }.map { it.word }.toSet())
    }
    var deck by remember(cards) { mutableStateOf(cards) }
    var index by remember(cards) { mutableIntStateOf(0) }
    var roundId by remember(cards) { mutableIntStateOf(0) }
    var reportedRound by remember(cards) { mutableIntStateOf(-1) }
    // Các nghĩa đã bấm ở từng câu
    var answers by remember(cards) { mutableStateOf(mapOf<Int, Set<String>>()) }
    var pending by remember(cards) { mutableStateOf<Int?>(null) }

    LaunchedEffect(deck, index, autoRead) {
        if (autoRead && index < deck.size) speak(deck[index].word)
    }

    fun toggleMastered(card: FlashcardItem) {
        masteredWords = if (card.word in masteredWords) masteredWords - card.word else masteredWords + card.word
        onToggleMastered?.invoke(card)
    }

    fun setMastered(card: FlashcardItem, mastered: Boolean) {
        masteredWords = if (mastered) masteredWords + card.word else masteredWords - card.word
        onSetMastered?.invoke(card, mastered)
    }

    // Đáp án nhiễu lấy từ kho từ của phạm vi đã chọn, chỉ trộn một lần cho mỗi lượt
    val options = remember(deck, distractorPool, adaptiveDistractors) {
        val effectivePool = distractorPool.ifEmpty { cards }
        deck.map { card -> buildMultipleChoiceOptions(card, effectivePool, adaptive = adaptiveDistractors) }
    }

    fun restart(newDeck: List<FlashcardItem>) {
        roundId++
        deck = newDeck; index = 0; answers = emptyMap(); pending = null
    }

    LaunchedEffect(index >= deck.size, roundId) {
        if (index >= deck.size && reportedRound != roundId) {
            reportedRound = roundId
            val summary = buildMap {
                deck.forEachIndexed { i, item ->
                    if (item.id > 0L) put(item.id, answers[i] == setOf(item.meaning))
                }
            }
            if (summary.isNotEmpty()) onSessionComplete?.invoke(summary)
        }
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

            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / deck.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)
            )
            Text("${index + 1}/${deck.size}")

            AnimatedContent(
                targetState = index,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(tween(240)) { if (forward) it else -it } + fadeIn(tween(180))
                    val slideOut = slideOutHorizontally(tween(240)) { if (forward) -it else it } + fadeOut(tween(160))
                    slideIn togetherWith slideOut
                },
                label = "multiple_choice_question"
            ) { qIndex ->
                val qCard = deck.getOrNull(qIndex) ?: card
                val qTried = answers[qIndex].orEmpty()
                val qSolved = qCard.meaning in qTried
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    if (!qSolved) {
                        Text(qCard.word, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    } else {
                        CardDetail(qCard)
                    }
                }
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
                            val firstAttempt = tried.isEmpty()
                            answers = answers + (index to tried + option.meaning)
                            if (firstAttempt && autoGrade) {
                                setMastered(card, correct)
                            }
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
            val wrong = evaluateMultipleChoiceWrong(deck, answers)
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
