package com.vocatclone.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class WordSpeakerTest {

    @Test
    fun anh_xa_ten_ngon_ngu_sang_locale_cho_tts() {
        assertEquals(Locale.US, localeForLanguageName("English (US)"))
        assertEquals(Locale.UK, localeForLanguageName("English (UK)"))
        assertEquals("vi", localeForLanguageName("Vietnamese").language)
        assertEquals(Locale.KOREAN, localeForLanguageName("Korean"))
        assertEquals(Locale.JAPANESE, localeForLanguageName("Japanese"))
        assertEquals(Locale.SIMPLIFIED_CHINESE, localeForLanguageName("Chinese (Simplified)"))
        assertEquals(Locale.FRENCH, localeForLanguageName("French"))
        assertEquals(Locale.GERMAN, localeForLanguageName("German"))
        assertEquals("es", localeForLanguageName("Spanish").language)
        // Ngôn ngữ lạ hoặc để trống -> fallback về English (US)
        assertEquals(Locale.US, localeForLanguageName(""))
        assertEquals(Locale.US, localeForLanguageName("Unknown"))
    }
}
