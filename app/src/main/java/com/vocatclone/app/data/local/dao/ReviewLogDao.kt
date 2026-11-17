package com.vocatclone.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.vocatclone.app.data.local.entity.ReviewLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewLogDao {

    @Insert
    suspend fun insertAll(logs: List<ReviewLogEntity>)

    /** Lấy toàn bộ lịch sử trả lời của tập [wordIds] để tính độ khó thích ứng trước khi mở lượt Quiz. */
    @Query("SELECT * FROM review_logs WHERE wordId IN (:wordIds) ORDER BY reviewedAt DESC")
    suspend fun getByWordIds(wordIds: List<Long>): List<ReviewLogEntity>

    /** Quan sát lịch sử ôn tập của tài khoản [uid] theo thời gian mới nhất (phục vụ Thống kê / Lịch). */
    @Query(
        "SELECT rl.* FROM review_logs rl " +
            "INNER JOIN words w ON rl.wordId = w.id " +
            "INNER JOIN bookcases bc ON w.bookcaseId = bc.id " +
            "INNER JOIN bookshelves bs ON bc.bookshelfId = bs.id " +
            "WHERE bs.firebaseUid = :uid " +
            "ORDER BY rl.reviewedAt DESC"
    )
    fun observeByUser(uid: String): Flow<List<ReviewLogEntity>>
}
