package com.vocatclone.app.data.backup

import androidx.room.withTransaction
import com.vocatclone.app.data.local.AppDatabase
import com.vocatclone.app.data.local.entity.BookcaseEntity
import com.vocatclone.app.data.local.entity.BookshelfEntity
import com.vocatclone.app.data.local.entity.WordEntity
import com.vocatclone.app.data.local.entity.WordMeaningEntity
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class BackupStats(
    val shelfCount: Int,
    val bookcaseCount: Int,
    val wordCount: Int
)

data class BackupResult(
    val json: String,
    val stats: BackupStats
)

/** Xuất / khôi phục toàn bộ tủ sách, bộ từ vựng, từ và tiến độ ôn của user sang JSON. */
object BackupManager {

    private const val FORMAT_VERSION = 1

    suspend fun exportToJson(db: AppDatabase, uid: String): BackupResult {
        val shelves = db.bookshelfDao().getByUser(uid).first()
        var bookcaseCount = 0
        var wordCount = 0

        val shelvesArray = JSONArray()
        for (shelf in shelves) {
            val bookcases = db.bookcaseDao().getByBookshelf(shelf.id).first()
            bookcaseCount += bookcases.size
            val bookcasesArray = JSONArray()

            for (bc in bookcases) {
                val words = db.wordDao().getByBookcase(bc.id).first()
                wordCount += words.size
                val wordsArray = JSONArray()

                for (item in words) {
                    val w = item.word
                    val meaningsArray = JSONArray()
                    item.sortedMeanings.forEach { meaningsArray.put(it.meaning) }

                    wordsArray.put(
                        JSONObject().apply {
                            put("term", w.term)
                            put("pronunciation", w.pronunciation ?: JSONObject.NULL)
                            put("partOfSpeech", w.partOfSpeech ?: JSONObject.NULL)
                            put("exampleEn", w.exampleEn ?: JSONObject.NULL)
                            put("exampleVi", w.exampleVi ?: JSONObject.NULL)
                            put("synonym", w.synonym ?: JSONObject.NULL)
                            put("description", w.description ?: JSONObject.NULL)
                            put("isMastered", w.isMastered)
                            put("reviewCount", w.reviewCount)
                            put("lastReviewedAt", w.lastReviewedAt ?: JSONObject.NULL)
                            put("createdAt", w.createdAt)
                            put("meanings", meaningsArray)
                        }
                    )
                }

                bookcasesArray.put(
                    JSONObject().apply {
                        put("name", bc.name)
                        put("sourceLang", bc.sourceLang)
                        put("targetLang", bc.targetLang)
                        put("createdAt", bc.createdAt)
                        put("words", wordsArray)
                    }
                )
            }

            shelvesArray.put(
                JSONObject().apply {
                    put("name", shelf.name)
                    put("createdAt", shelf.createdAt)
                    put("bookcases", bookcasesArray)
                }
            )
        }

        val root = JSONObject().apply {
            put("version", FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("shelves", shelvesArray)
        }
        return BackupResult(
            json = root.toString(2),
            stats = BackupStats(shelves.size, bookcaseCount, wordCount)
        )
    }

    suspend fun restoreFromJson(db: AppDatabase, uid: String, rawJson: String): BackupStats {
        val root = JSONObject(rawJson)
        val shelvesArray = root.optJSONArray("shelves") ?: JSONArray()
        var importedShelves = 0
        var importedBookcases = 0
        var importedWords = 0

        db.withTransaction {
            val existingShelves = db.bookshelfDao().getByUser(uid).first().associateBy { it.name }.toMutableMap()

            for (i in 0 until shelvesArray.length()) {
                val shelfObj = shelvesArray.getJSONObject(i)
                val shelfName = shelfObj.getString("name")
                val shelfId = existingShelves[shelfName]?.id ?: run {
                    importedShelves++
                    val newId = db.bookshelfDao().insert(
                        BookshelfEntity(
                            firebaseUid = uid,
                            name = shelfName,
                            createdAt = shelfObj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    existingShelves[shelfName] = BookshelfEntity(id = newId, firebaseUid = uid, name = shelfName)
                    newId
                }

                val existingBookcases = db.bookcaseDao().getByBookshelf(shelfId).first().associateBy { it.name }
                val bookcasesArray = shelfObj.optJSONArray("bookcases") ?: JSONArray()

                for (j in 0 until bookcasesArray.length()) {
                    val bcObj = bookcasesArray.getJSONObject(j)
                    val bcName = bcObj.getString("name")
                    val bookcaseId = existingBookcases[bcName]?.id ?: run {
                        importedBookcases++
                        db.bookcaseDao().insert(
                            BookcaseEntity(
                                bookshelfId = shelfId,
                                name = bcName,
                                sourceLang = bcObj.optString("sourceLang", "English (US)"),
                                targetLang = bcObj.optString("targetLang", "Vietnamese"),
                                createdAt = bcObj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }

                    val existingTerms = db.wordDao().getByBookcase(bookcaseId).first()
                        .map { it.word.term.trim().lowercase() }
                        .toMutableSet()

                    val wordsArray = bcObj.optJSONArray("words") ?: JSONArray()
                    for (k in 0 until wordsArray.length()) {
                        val wObj = wordsArray.getJSONObject(k)
                        val term = wObj.getString("term").trim()
                        if (term.isEmpty() || !existingTerms.add(term.lowercase())) continue

                        val wordId = db.wordDao().insertWord(
                            WordEntity(
                                bookcaseId = bookcaseId,
                                term = term,
                                pronunciation = wObj.optNullableString("pronunciation"),
                                partOfSpeech = wObj.optNullableString("partOfSpeech"),
                                exampleEn = wObj.optNullableString("exampleEn"),
                                exampleVi = wObj.optNullableString("exampleVi"),
                                synonym = wObj.optNullableString("synonym"),
                                description = wObj.optNullableString("description"),
                                isMastered = wObj.optBoolean("isMastered", false),
                                reviewCount = wObj.optInt("reviewCount", 0),
                                lastReviewedAt = if (wObj.isNull("lastReviewedAt")) null else wObj.optLong("lastReviewedAt"),
                                createdAt = wObj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )

                        val meaningsArray = wObj.optJSONArray("meanings") ?: JSONArray()
                        val meaningEntities = buildList {
                            for (m in 0 until meaningsArray.length()) {
                                val text = meaningsArray.optString(m).trim()
                                if (text.isNotEmpty()) {
                                    add(WordMeaningEntity(wordId = wordId, meaning = text, orderIndex = m))
                                }
                            }
                        }
                        if (meaningEntities.isNotEmpty()) {
                            db.wordDao().insertMeanings(meaningEntities)
                        }
                        importedWords++
                    }
                }
            }
        }
        return BackupStats(importedShelves, importedBookcases, importedWords)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
