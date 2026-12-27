package com.vocatclone.app.ui.quiz

import androidx.compose.runtime.Composable
import com.vocatclone.app.ui.components.rememberWordSpeaker

/** Trả về hàm đọc phát âm một từ bằng TTS theo ngôn ngữ của bộ từ (mặc định `English (US)`). */
@Composable
fun rememberSpeaker(languageName: String = "English (US)"): (String) -> Unit =
    rememberWordSpeaker(languageName)
