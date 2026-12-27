package com.vocatclone.app.ui.quiz

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Nối [QuizViewModel] vào [QuizScreen] cùng hai hộp thoại [QuizInProgressDialog] và [QuizSetupDialog].
 *
 * @param onStartSession gọi khi người dùng bấm "Start N-Question Quiz" để chuyển sang màn làm bài tương ứng.
 * @param onResumeQuiz gọi khi người dùng chọn tiếp tục bài Quiz đang lưu dở.
 */
@Composable
fun QuizRoute(
    modifier: Modifier = Modifier,
    onStartSession: (ActiveQuizSession) -> Unit = {},
    onResumeQuiz: (QuizMode) -> Unit = {},
    viewModel: QuizViewModel = viewModel()
) {
    val shelves by viewModel.shelves.collectAsState()
    val config by viewModel.config.collectAsState()
    val dialog by viewModel.dialog.collectAsState()
    val inProgress by viewModel.inProgress.collectAsState()

    QuizScreen(
        modifier = modifier,
        inProgressQuiz = inProgress,
        onModeClick = viewModel::onModeSelected,
        onContinueClick = { inProgress?.let { onResumeQuiz(it.mode) } }
    )

    when (val currentDialog = dialog) {
        QuizDialogState.None -> Unit

        is QuizDialogState.AskOverwriteInProgress -> {
            val saved = inProgress
            if (saved != null) {
                QuizInProgressDialog(
                    inProgress = saved,
                    onDeleteAndStartNew = { viewModel.discardInProgressAndOpenSetup(currentDialog.requestedMode) },
                    onLoadPrevious = {
                        viewModel.dismissDialog()
                        onResumeQuiz(saved.mode)
                    },
                    onDismiss = viewModel::dismissDialog
                )
            } else {
                viewModel.dismissDialog()
            }
        }

        QuizDialogState.Setup -> QuizSetupDialog(
            config = config,
            shelves = shelves,
            onConfigChange = viewModel::updateConfig,
            onResetScope = viewModel::resetScope,
            onStartQuiz = { finalConfig ->
                viewModel.dismissDialog()
                viewModel.startQuiz(finalConfig, onStartSession)
            },
            onDismiss = viewModel::dismissDialog
        )
    }
}
