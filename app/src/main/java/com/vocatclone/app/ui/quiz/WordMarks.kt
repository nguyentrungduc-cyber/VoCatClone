package com.vocatclone.app.ui.quiz

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

// Dùng chung cho mọi màn để trạng thái luôn khớp nhau
private val markCache = mutableStateMapOf<String, WordMark>()

/** Lưu tạm bằng SharedPreferences. TODO: chuyển sang Room. */
internal class WordMarks(private val prefs: SharedPreferences?) {
    operator fun get(word: String): WordMark =
        markCache[word]
            ?: prefs?.getString(word, null)?.let { WordMark.valueOf(it) }
            ?: WordMark.UNMARKED

    // Chưa đánh dấu -> đã biết -> chưa biết -> huỷ
    fun cycle(word: String) = set(word, WordMark.entries[(get(word).ordinal + 1) % WordMark.entries.size])

    fun set(word: String, next: WordMark) {
        markCache[word] = next
        prefs?.edit()?.putString(word, next.name)?.apply()
    }
}

@Composable
internal fun rememberWordMarks(): WordMarks {
    val preview = LocalInspectionMode.current
    val context = LocalContext.current
    return remember {
        WordMarks(if (preview) null else context.getSharedPreferences("word_marks", Context.MODE_PRIVATE))
    }
}

@Composable
internal fun MarkButton(mark: WordMark, onClick: () -> Unit) {
    val color = when (mark) {
        WordMark.UNMARKED -> MaterialTheme.colorScheme.outline
        WordMark.KNOWN -> KnownColor
        WordMark.UNKNOWN -> UnknownColor
    }
    OutlinedIconButton(onClick = onClick, border = BorderStroke(2.dp, color)) {
        Icon(Icons.Outlined.Pets, mark.label, tint = color)
    }
}
