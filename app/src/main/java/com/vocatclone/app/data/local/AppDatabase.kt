package com.vocatclone.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vocatclone.app.data.local.dao.BookcaseDao
import com.vocatclone.app.data.local.dao.BookshelfDao
import com.vocatclone.app.data.local.dao.ReviewLogDao
import com.vocatclone.app.data.local.dao.WordDao
import com.vocatclone.app.data.local.entity.BookcaseEntity
import com.vocatclone.app.data.local.entity.BookshelfEntity
import com.vocatclone.app.data.local.entity.ReviewLogEntity
import com.vocatclone.app.data.local.entity.WordEntity
import com.vocatclone.app.data.local.entity.WordMeaningEntity

/**
 * Database cục bộ (local-first).
 * Xác thực người dùng do Firebase Auth đảm nhận — không có bảng Users ở đây.
 * Lọc dữ liệu theo người dùng qua cột firebaseUid trong bảng bookshelves.
 *
 * Quan hệ (toàn bộ 1-n):
 * - bookshelves 1-n bookcases 1-n words 1-n word_meanings
 * - words 1-n review_logs (lịch sử trả lời từng câu phục vụ Trắc nghiệm thích ứng)
 */
@Database(
    entities = [
        BookshelfEntity::class,
        BookcaseEntity::class,
        WordEntity::class,
        WordMeaningEntity::class,
        ReviewLogEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun bookshelfDao(): BookshelfDao
    abstract fun bookcaseDao(): BookcaseDao
    abstract fun wordDao(): WordDao
    abstract fun reviewLogDao(): ReviewLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Migration chuẩn từ v3 lên v4: bổ sung bảng review_logs mà không làm mất từ vựng hiện có. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `review_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`wordId` INTEGER NOT NULL, " +
                        "`quizMode` TEXT NOT NULL, " +
                        "`isCorrect` INTEGER NOT NULL, " +
                        "`responseTimeMs` INTEGER, " +
                        "`reviewedAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`wordId`) REFERENCES `words`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_wordId` ON `review_logs` (`wordId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_reviewedAt` ON `review_logs` (`reviewedAt`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vocatclone.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
