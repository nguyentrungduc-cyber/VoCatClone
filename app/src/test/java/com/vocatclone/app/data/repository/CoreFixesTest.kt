package com.vocatclone.app.data.repository

import com.vocatclone.app.data.image.WordImageStore
import com.vocatclone.app.data.local.entity.BookcaseEntity
import com.vocatclone.app.ui.bookcase.BookcaseFormValues
import com.vocatclone.app.ui.bookcase.DEFAULT_LANGUAGES
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kiểm thử đồng bộ ngôn ngữ mặc định và an toàn khi dọn file ảnh minh họa. */
class CoreFixesTest {

    private val repo = TranslationRepository()

    @Test
    fun ngon_ngu_mac_dinh_cua_BookcaseEntity_khop_voi_BookcaseFormValues_va_ho_tro_dich() {
        val entity = BookcaseEntity(bookshelfId = 1L, name = "Test")
        val form = BookcaseFormValues()
        assertEquals(form.sourceLang, entity.sourceLang)
        assertEquals(form.targetLang, entity.targetLang)
        assertEquals("en", repo.languageCode(entity.sourceLang))
        assertEquals("vi", repo.languageCode(entity.targetLang))
    }

    @Test
    fun moi_ngon_ngu_trong_DEFAULT_LANGUAGES_va_nhan_tieng_Viet_cu_deu_anh_xa_duoc_ma_ISO() {
        for (lang in DEFAULT_LANGUAGES) {
            assertNotNull("Thiếu mã ngôn ngữ cho: $lang", repo.languageCode(lang))
        }
        assertEquals("en", repo.languageCode("Tiếng Anh (Mỹ)"))
        assertEquals("vi", repo.languageCode("Tiếng Việt"))
    }

    @Test
    fun WordImageStore_chi_xoa_file_nam_trong_thu_muc_word_images() {
        val root = Files.createTempDirectory("vocat_img_test").toFile()
        try {
            val wordImagesDir = File(root, "word_images").apply { mkdirs() }
            val insideFile = File(wordImagesDir, "img_1.jpg").apply { writeText("img") }
            val outsideFile = File(root, "keep_me.jpg").apply { writeText("keep") }

            WordImageStore.delete(insideFile.absolutePath)
            WordImageStore.delete(outsideFile.absolutePath)

            assertFalse(insideFile.exists())
            assertTrue(outsideFile.exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
