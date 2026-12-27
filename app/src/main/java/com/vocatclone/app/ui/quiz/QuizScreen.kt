package com.vocatclone.app.ui.quiz

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview
import com.vocatclone.app.ui.components.MainTab
import com.vocatclone.app.ui.components.VoCatBottomBar
import com.vocatclone.app.ui.theme.VoCatCloneTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties


@Composable
fun QuizScreen(modifier: Modifier = Modifier) {
    var showQuiz by remember { mutableStateOf(false) }
    var quizSettings by remember { mutableStateOf<FlashcardSettings?>(null) }
    if (showQuiz) {
        FlashcardSettingsSheet(
            wordCount = sampleCards.size,
            onDismiss = { showQuiz = false },
            onStart = { showQuiz = false; quizSettings = it },
            mode = StudyMode.QUIZ
        )
    }
    quizSettings?.let { settings ->
        Dialog(
            onDismissRequest = { quizSettings = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                MultipleChoiceScreen(
                    "dog", sampleCards, onExit = { quizSettings = null },
                    autoNext = settings.autoNext, delaySeconds = settings.delaySeconds
                )
            }
        }
    }
    var inSession by remember { mutableStateOf(false) }
    if (inSession) {
        Dialog(
            onDismissRequest = { inSession = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                FlashcardSessionScreen("dog", sampleCards, onExit = { inSession = false })
            }
        }
    }
    var showFlashcards by remember { mutableStateOf(false) }
    if (showFlashcards) {
        FlashcardSettingsSheet(
            wordCount = sampleCards.size, // TODO: lấy số từ thật từ Room
            onDismiss = { showFlashcards = false },
            onStart = { showFlashcards = false; inSession = true }
        )
    }
    var showDictation by remember { mutableStateOf(false) }
    var dictation by remember { mutableStateOf<FlashcardSettings?>(null) }
    dictation?.let { settings ->
        Dialog(
            onDismissRequest = { dictation = null },
            // false để màn hình tự né bàn phím
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                DictationScreen("dog", sampleCards, settings, onExit = { dictation = null })
            }
        }
    }
    if (showDictation) {
        FlashcardSettingsSheet(
            wordCount = sampleCards.size,
            onDismiss = { showDictation = false },
            onStart = { showDictation = false; dictation = it },
            mode = StudyMode.DICTATION
        )
    }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 24.dp)
    ) {
        SectionTitle("Học")
        LearnCard(onClick = { /* TODO: mở màn Xem và Nghe */ })

        Spacer(Modifier.height(32.dp))
        SectionTitle("Trắc nghiệm")

        AppCard {
            Column(Modifier.padding(vertical = 14.dp)) {
                QuizRow(Icons.Outlined.Style, "Thẻ Ghi Nhớ",
                    "Ghi nhớ từ vựng bằng cách lật thẻ!") { showFlashcards = true }
                RowDivider()
                QuizRow(Icons.Outlined.GridView, "Trắc Nghiệm",
                    "Hãy chọn đáp án đúng!") { showQuiz = true }
                RowDivider()
                QuizRow(Icons.Outlined.EditNote, "Nghe Chép Chính Tả",
                    "Ghi nhớ các từ trong khi nghe chép chính tả!") { showDictation = true }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun AppCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

@Composable
private fun LearnCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(260.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(20.dp))
            Text("Xem và Nghe", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text("Xem và nghe đi nghe lại!", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuizRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        Modifier.padding(start = 68.dp, end = 46.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Preview(name = "Light", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", widthDp = 400, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuizScreenPreview() {
    VoCatCloneTheme {
        Scaffold(bottomBar = { VoCatBottomBar(selected = MainTab.QUIZ, onSelect = {}) }) { padding ->
            QuizScreen(modifier = Modifier.padding(padding))
        }
    }
}
