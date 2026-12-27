package com.vocatclone.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vocatclone.app.data.local.AppDatabase
import com.vocatclone.app.data.repository.AuthRepository
import com.vocatclone.app.data.repository.BookshelfRepository
import com.vocatclone.app.ui.quiz.allBookcases
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** ViewModel cho màn hình thống kê tiến độ học tập. */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val auth = AuthRepository()
    private val shelfRepo = BookshelfRepository(db)
    private val wordDao = db.wordDao()

    val stats: StateFlow<StudyStatsUi> = auth.uidFlow
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(computeStudyStats(emptyList(), emptyList()))
            } else {
                combine(
                    wordDao.observeAllWithMeaningsByUser(uid),
                    shelfRepo.observeShelves(uid)
                ) { words, shelves ->
                    computeStudyStats(
                        words = words.map { it.word },
                        bookcases = shelves.allBookcases()
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = computeStudyStats(emptyList(), emptyList())
        )
}
