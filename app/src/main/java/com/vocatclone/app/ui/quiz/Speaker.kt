package com.vocatclone.app.ui.quiz

import android.speech.tts.TextToSpeech
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import java.util.Locale

/** Trả về hàm đọc một từ tiếng Anh. */
@Composable
fun rememberSpeaker(): (String) -> Unit {
    if (LocalInspectionMode.current) return {} // Preview không có TTS

    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    // Từ được yêu cầu đọc khi TTS chưa sẵn sàng
    val waiting = remember { arrayOfNulls<String>(1) }
    val tts = remember {
        TextToSpeech(context.applicationContext) { status -> ready = status == TextToSpeech.SUCCESS }
    }
    LaunchedEffect(ready) {
        if (ready) {
            tts.language = Locale.US
            waiting[0]?.let { tts.speak(it, TextToSpeech.QUEUE_FLUSH, null, it) }
            waiting[0] = null
        }
    }
    DisposableEffect(tts) { onDispose { tts.shutdown() } }

    return { text ->
        if (ready) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
        else waiting[0] = text
    }
}
