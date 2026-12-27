package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import java.text.Normalizer
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

/** Tách chuỗi nhiều đáp án (ngăn cách bởi dấu phẩy hoặc chấm phẩy) và lọc mục rỗng. */
internal fun splitDictationItems(text: String): List<String> =
    text.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }

/** Chuẩn hoá Unicode NFC và khoảng trắng; nếu không bật [strict] thì đưa về chữ thường. */
internal fun normalizeDictationText(text: String, strict: Boolean): String {
    val t = Normalizer.normalize(text.trim().replace(Regex("\\s+"), " "), Normalizer.Form.NFC)
    return if (strict) t else t.lowercase()
}

/** Chấm điểm câu trả lời Chính tả theo [strict] và [rule] (`AT_LEAST_ONE`, `MORE_THAN_HALF`, `ALL`). */
internal fun gradeDictationAnswer(
    input: List<String>,
    answer: String,
    strict: Boolean,
    rule: GradingRule
): Boolean {
    val expected = splitDictationItems(answer).map { normalizeDictationText(it, strict) }.toSet()
    val given = input.map { normalizeDictationText(it, strict) }.toSet()
    if (expected.isEmpty() || given.isEmpty()) return false
    val hit = given.count { it in expected }
    if (hit == 0 || (strict && hit < given.size)) return false
    return when (rule) {
        GradingRule.AT_LEAST_ONE -> true
        GradingRule.MORE_THAN_HALF -> hit * 2 > expected.size
        GradingRule.ALL -> hit == expected.size
    }
}

@Composable
fun DictationScreen(
    title: String,
    cards: List<FlashcardItem>,
    config: QuizSetupConfig = QuizSetupConfig(),
    onExit: () -> Unit,
    sourceLang: String = "English (US)",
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
    // Kết quả lần trả lời đầu (để tính điểm) và các câu đã giải đúng
    var firstTry by remember { mutableStateOf(mapOf<Int, Boolean>()) }
    var solved by remember { mutableStateOf(setOf<Int>()) }
    var pending by remember { mutableStateOf<Int?>(null) }

    fun toggleMastered(card: FlashcardItem) {
        masteredWords = if (card.word in masteredWords) masteredWords - card.word else masteredWords + card.word
        onToggleMastered?.invoke(card)
    }

    fun setMastered(card: FlashcardItem, mastered: Boolean) {
        masteredWords = if (mastered) masteredWords + card.word else masteredWords - card.word
        onSetMastered?.invoke(card, mastered)
    }

    // Mỗi câu hỏi Từ vựng hoặc Nghĩa, tuỳ mục tiêu đã chọn
    val targets = remember(deck, config.questionField, config.answerField, config.targetOrderMode) {
        val allowed = listOf(config.answerField, config.questionField)
            .filter { it == QuizWordField.WORD || it == QuizWordField.MEANING }
            .ifEmpty { listOf(QuizWordField.WORD) }
        deck.map {
            if (config.targetOrderMode == TargetOrderMode.RANDOM) allowed.random()
            else allowed.first()
        }
    }

    fun restart(newDeck: List<FlashcardItem>) {
        roundId++
        deck = newDeck; index = 0; firstTry = emptyMap(); solved = emptySet(); pending = null
    }

    LaunchedEffect(index >= deck.size, roundId) {
        if (index >= deck.size && reportedRound != roundId) {
            reportedRound = roundId
            val summary = buildMap {
                deck.forEachIndexed { i, item ->
                    if (item.id > 0L) put(item.id, firstTry[i] == true)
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
        delay((config.delaySeconds * 1000).toLong().milliseconds)
        if (index == answered) index++
        pending = null
    }

    LaunchedEffect(deck, index) {
        if (config.autoRead && index < deck.size) speak(deck[index].word)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        val card = deck.getOrNull(index)
        val target = targets.getOrNull(index) ?: QuizWordField.WORD
        val answer = if (target == QuizWordField.WORD) card?.word.orEmpty() else card?.meaning.orEmpty()
        var peek by remember(deck, index) { mutableStateOf(false) }
        var input by remember(deck, index) { mutableStateOf("") }
        var entries by remember(deck, index) { mutableStateOf(listOf<String>()) }

        // Hộp đáp án tự trượt lên sau 4 giây
        LaunchedEffect(deck, index, peek) {
            if (peek) {
                delay(4.seconds)
                peek = false
            }
        }

        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = onExit, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.Outlined.ArrowBackIosNew, "Thoát")
            }
            val heading = when {
                card == null -> "Nghe Chép Chính Tả"
                config.showVocabularyName -> title
                else -> ""
            }
            Text(heading, style = MaterialTheme.typography.titleLarge)

            // key: đổi câu thì bỏ hộp cũ ngay, không để lộ đáp án câu mới lúc đang trượt lên
            key(deck, index) {
                // Gọi đầy đủ tên để không bị nhầm với bản ColumnScope.AnimatedVisibility
                androidx.compose.animation.AnimatedVisibility(
                    visible = peek && card != null,
                    enter = slideInVertically { -it * 2 } + fadeIn(),
                    exit = slideOutVertically { -it * 2 } + fadeOut()
                ) {
                    Surface(Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.Center) {
                            OutlinedCard {
                                Text(answer, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider()

        if (card == null) {
            val wrong = deck.filterIndexed { i, _ -> firstTry[i] != true }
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
            return@Column
        }

        val isSolved = index in solved
        val tried = firstTry.containsKey(index)

        fun submit() {
            if (isSolved) return
            var given = entries
            when (config.separator) {
                InputSeparator.ENTER -> {
                    if (input.isNotBlank()) {
                        given = entries + input.trim()
                        entries = given
                        input = ""
                        // Chưa đủ số mục thì chờ nhập tiếp, Enter ở ô trống để nộp
                        if (given.size < splitDictationItems(answer).size) return
                    }
                }
                InputSeparator.COMMA -> given = splitDictationItems(input)
            }
            if (given.isEmpty()) return
            val correct = gradeDictationAnswer(given, answer, config.strictMode, config.gradingRule)
            if (!tried) {
                firstTry = firstTry + (index to correct)
                if (config.autoMarking != AutoMarkingMode.OFF) setMastered(card, correct)
            }
            entries = emptyList()
            if (correct) {
                solved = solved + index
                if (config.readOnSolved) speak(card.word)
                if (config.autoNext) pending = index
            } else {
                input = ""
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / deck.size.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}/${deck.size}", Modifier.weight(1f))
            MasteredButton(card.word in masteredWords) { toggleMastered(card) }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            if (isSolved) CardDetail(card)
            else if (target == QuizWordField.MEANING) Text(card.word, style = MaterialTheme.typography.displaySmall)
            else OutlinedCard { Text(card.meaning, Modifier.padding(16.dp), style = MaterialTheme.typography.headlineMedium) }

            if (isSolved) Text("Đúng", color = KnownColor)
            else if (tried) {
                Text(
                    if (config.showAnswer) "Sai. Đáp án: $answer" else "Sai. Hãy thử lại.",
                    color = UnknownColor, textAlign = TextAlign.Center
                )
            }
            if (entries.isNotEmpty()) Text(entries.joinToString())
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                readOnly = isSolved,
                singleLine = true,
                placeholder = { Text("Vui lòng nhập ${if (target == QuizWordField.WORD) "Từ vựng" else "Nghĩa"}.") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f)
            )
            OutlinedIconButton(
                onClick = { submit() },
                enabled = !isSolved,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(56.dp)
            ) { Icon(Icons.AutoMirrored.Outlined.KeyboardReturn, "Nộp") }
        }

        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            OutlinedIconButton(onClick = { go(index - 1) }, enabled = index > 0) {
                Icon(Icons.Outlined.ChevronLeft, "Câu trước")
            }
            OutlinedIconButton(onClick = { go(index + 1) }) { Icon(Icons.Outlined.ChevronRight, "Câu sau") }
            MasteredButton(card.word in masteredWords) { toggleMastered(card) }
            OutlinedIconButton(
                onClick = { peek = !peek },
                border = BorderStroke(1.dp, if (peek) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            ) { Icon(Icons.Outlined.Visibility, "Xem đáp án") }
            OutlinedIconButton(onClick = { speak(card.word) }) { Icon(Icons.AutoMirrored.Outlined.VolumeUp, "Đọc từ") }
        }
    }
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DictationPreview() {
    VoCatCloneTheme {
        Surface { DictationScreen("dog", sampleCards, QuizSetupConfig(), onExit = {}) }
    }
}
