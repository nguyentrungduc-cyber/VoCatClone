package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.ui.theme.VoCatCloneTheme

/** Dữ liệu một thẻ học, map từ `WordEntity` + `WordMeaningEntity` của Room sang. */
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

/**
 * Trạng thái điều hướng và chấm kết quả của bộ thẻ Flashcard:
 * - [flip] lật giữa mặt trước / mặt sau
 * - [mark] ghi nhận đã thuộc (`true`) hoặc chưa thuộc (`false`) theo chỉ số thẻ và tiến tới thẻ kế
 * - [goTo] di chuyển tới thẻ bất kỳ trong phạm vi `0..deck.size` để xem/sửa lại lựa chọn
 */
internal data class FlashcardDeckState(
    val deck: List<FlashcardItem>,
    val index: Int = 0,
    val revealed: Boolean = false,
    val results: Map<Int, Boolean> = emptyMap()
) {
    val currentCard: FlashcardItem? get() = deck.getOrNull(index)
    val isFinished: Boolean get() = index >= deck.size

    fun flip(): FlashcardDeckState = copy(revealed = !revealed)

    fun goTo(targetIndex: Int): FlashcardDeckState {
        val clamped = targetIndex.coerceIn(0, deck.size)
        return copy(index = clamped, revealed = false)
    }

    fun mark(known: Boolean): FlashcardDeckState {
        if (isFinished) return this
        return copy(
            index = index + 1,
            revealed = false,
            results = results + (index to known)
        )
    }

    fun wrongCards(): List<FlashcardItem> =
        deck.filterIndexed { i, _ -> results[i] == false }
}

@Composable
fun FlashcardSessionScreen(
    title: String,
    cards: List<FlashcardItem>,
    onExit: () -> Unit,
    autoRead: Boolean = false,
    sourceLang: String = "English (US)",
    config: QuizSetupConfig = QuizSetupConfig(autoRead = autoRead),
    onToggleMastered: ((FlashcardItem) -> Unit)? = null,
    onSetMastered: ((FlashcardItem, Boolean) -> Unit)? = null,
    onSessionComplete: ((Map<Long, Boolean>) -> Unit)? = null
) {
    val speak = rememberSpeaker(sourceLang)
    var state by remember(cards) { mutableStateOf(FlashcardDeckState(cards)) }
    var roundId by remember(cards) { mutableIntStateOf(0) }
    var reportedRound by remember(cards) { mutableIntStateOf(-1) }
    var masteredWords by remember(cards) {
        mutableStateOf(cards.filter { it.isMastered }.map { it.word }.toSet())
    }

    fun toggleMastered(card: FlashcardItem) {
        masteredWords = if (card.word in masteredWords) masteredWords - card.word else masteredWords + card.word
        onToggleMastered?.invoke(card)
    }

    fun setMastered(card: FlashcardItem, mastered: Boolean) {
        masteredWords = if (mastered) masteredWords + card.word else masteredWords - card.word
        onSetMastered?.invoke(card, mastered)
    }

    LaunchedEffect(state.deck, state.index, config.autoRead) {
        if (config.autoRead && !state.isFinished) {
            state.currentCard?.let { speak(it.word) }
        }
    }

    LaunchedEffect(state.isFinished, roundId) {
        if (state.isFinished && reportedRound != roundId) {
            reportedRound = roundId
            val summary = buildMap {
                state.deck.forEachIndexed { i, item ->
                    if (item.id > 0L) put(item.id, state.results[i] == true)
                }
            }
            if (summary.isNotEmpty()) onSessionComplete?.invoke(summary)
        }
    }

    fun restart(newDeck: List<FlashcardItem>) {
        roundId++
        state = FlashcardDeckState(newDeck)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBackIosNew, "Thoát") }
            val heading = when {
                state.isFinished -> "Thẻ Ghi Nhớ"
                config.showVocabularyName -> title
                else -> ""
            }
            Text(
                heading,
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.width(48.dp))
        }

        val card = state.currentCard
        if (card != null) {
            LinearProgressIndicator(
                progress = { (state.index + 1).toFloat() / state.deck.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )

            AnimatedContent(
                targetState = state.index,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(tween(260)) { if (forward) it else -it } + fadeIn(tween(200))
                    val slideOut = slideOutHorizontally(tween(260)) { if (forward) -it else it } + fadeOut(tween(180))
                    slideIn togetherWith slideOut
                },
                label = "flashcard_slide"
            ) { pageIndex ->
                val pageCard = state.deck.getOrNull(pageIndex) ?: card
                val isCurrentPage = pageIndex == state.index
                val isRevealed = isCurrentPage && state.revealed
                val rotation by animateFloatAsState(
                    targetValue = if (isRevealed) 180f else 0f,
                    animationSpec = tween(durationMillis = 360),
                    label = "flashcard_flip"
                )
                val showBack = rotation > 90f

                OutlinedCard(
                    onClick = { if (isCurrentPage) state = state.flip() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .graphicsLayer {
                                // Lật ngược lại nội dung ở nửa sau vòng quay để chữ không bị đảo gương
                                if (showBack) rotationY = 180f
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${pageIndex + 1}/${state.deck.size}", Modifier.weight(1f))
                            MasteredButton(pageCard.word in masteredWords) { toggleMastered(pageCard) }
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            if (showBack) {
                                CardDetail(pageCard)
                            } else {
                                val frontText = if (config.questionField == QuizWordField.WORD) {
                                    pageCard.word
                                } else {
                                    pageCard.meaning
                                }
                                Text(
                                    frontText,
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Text(
                            if (isRevealed) "Chạm để lật lại" else "Chạm để xem chi tiết",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                OutlinedIconButton(
                    onClick = { state = state.goTo(state.index - 1) },
                    enabled = state.index > 0
                ) {
                    Icon(Icons.Outlined.ChevronLeft, "Thẻ trước")
                }
                AnswerButton(
                    color = UnknownColor,
                    label = "Chưa thuộc",
                    onClick = {
                        if (config.autoMarking != AutoMarkingMode.OFF) setMastered(card, false)
                        state = state.mark(known = false)
                    }
                ) { Icon(Icons.Outlined.Close, it) }
                AnswerButton(
                    color = KnownColor,
                    label = "Đã thuộc",
                    onClick = {
                        if (config.autoMarking != AutoMarkingMode.OFF) setMastered(card, true)
                        state = state.mark(known = true)
                    }
                ) { Icon(Icons.Outlined.RadioButtonUnchecked, it) }
                AnswerButton(
                    color = MaterialTheme.colorScheme.outline,
                    label = "Phát âm",
                    onClick = { speak(card.word) }
                ) { Icon(Icons.AutoMirrored.Outlined.VolumeUp, it) }
            }
        } else {
            val wrong = state.wrongCards()
            ResultView(
                bookName = title,
                deck = state.deck,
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

@Composable
internal fun CardDetail(card: FlashcardItem) {
    Text(card.word, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
    if (card.phonetic.isNotBlank()) {
        Text(card.phonetic, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val typePrefix = if (card.type.isNotBlank()) "${card.type} · " else ""
    Text("$typePrefix${card.meaning}", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    if (card.synonyms.isNotEmpty()) {
        HorizontalDivider()
        Text("Từ đồng nghĩa: ${card.synonyms.joinToString()}", textAlign = TextAlign.Center)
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
