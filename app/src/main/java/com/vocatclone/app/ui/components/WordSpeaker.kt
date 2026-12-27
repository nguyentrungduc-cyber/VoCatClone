package com.vocatclone.app.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import java.util.Locale

/** Đổi tên ngôn ngữ lưu trong `BookcaseEntity.sourceLang` sang [Locale] tương ứng cho TTS. */
fun localeForLanguageName(languageName: String): Locale = when (languageName.trim()) {
    "English (UK)" -> Locale.UK
    "Vietnamese" -> Locale.forLanguageTag("vi-VN")
    "Korean" -> Locale.KOREAN
    "Japanese" -> Locale.JAPANESE
    "Chinese (Simplified)" -> Locale.SIMPLIFIED_CHINESE
    "French" -> Locale.FRENCH
    "German" -> Locale.GERMAN
    "Spanish" -> Locale.forLanguageTag("es-ES")
    else -> Locale.US
}

private fun TextToSpeech.applyLanguageSafe(preferred: Locale) {
    val chosen = when {
        isLanguageAvailable(preferred) >= TextToSpeech.LANG_AVAILABLE -> preferred
        preferred != Locale.US && isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE -> Locale.US
        else -> null
    }
    if (chosen != null) language = chosen
}

/**
 * Tạo hàm đọc phát âm bằng Android [TextToSpeech] theo [languageName] (mặc định `English (US)`).
 * An toàn với `@Preview` (`LocalInspectionMode`) và tự giải phóng TTS khi rời màn hình.
 */
@Composable
fun rememberWordSpeaker(languageName: String = "English (US)"): (String) -> Unit {
    if (LocalInspectionMode.current) return {}

    val context = LocalContext.current
    val targetLocale = remember(languageName) { localeForLanguageName(languageName) }
    var ready by remember { mutableStateOf(false) }
    val pendingText = remember { arrayOfNulls<String>(1) }
    val utteranceCounter = remember { intArrayOf(0) }

    val tts = remember {
        TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
        }
    }

    LaunchedEffect(ready, targetLocale) {
        if (ready) {
            tts.applyLanguageSafe(targetLocale)
            val queued = pendingText[0]
            pendingText[0] = null
            if (!queued.isNullOrBlank()) {
                val id = "vocat_tts_${++utteranceCounter[0]}"
                tts.speak(queued, TextToSpeech.QUEUE_FLUSH, null, id)
            }
        }
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    return { text ->
        val clean = text.trim()
        if (clean.isNotEmpty()) {
            if (ready) {
                val id = "vocat_tts_${++utteranceCounter[0]}"
                tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            } else {
                pendingText[0] = clean
            }
        }
    }
}
