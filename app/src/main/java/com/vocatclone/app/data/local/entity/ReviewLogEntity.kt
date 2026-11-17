package com.vocatclone.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Lịch sử từng lần trả lời một từ vựng trong các lượt ôn tập (Flashcard, Trắc nghiệm, Chính tả).
 *
 * Bảng này phục vụ hai mục đích:
 * 1. Cung cấp chuỗi kết quả đúng/sai theo thời gian thực để `AdaptiveQuizEngine` tính độ khó cá nhân `d`
 *    (có làm mịn Laplace và suy giảm trọng số theo thời gian — Time Decay).
 * 2. Lưu vết lịch sử ôn tập chi tiết theo ngày cho thống kê tiến độ và lịch học.
 */
@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("wordId"),
        Index("reviewedAt")
    ]
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val wordId: Long,
    /** Chế độ ôn tập: FLASH_CARD, MULTIPLE_CHOICE hoặc DICTATION. */
    val quizMode: String,
    /** true nếu người dùng trả lời đúng ngay ở lần thử đầu tiên của câu hỏi. */
    val isCorrect: Boolean,
    /** Thời gian phản hồi (mili-giây), tùy chọn mở rộng. */
    val responseTimeMs: Long? = null,
    val reviewedAt: Long = System.currentTimeMillis()
)
