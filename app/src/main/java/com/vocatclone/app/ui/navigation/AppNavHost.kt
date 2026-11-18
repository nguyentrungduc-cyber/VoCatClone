package com.vocatclone.app.ui.navigation

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.vocatclone.app.MainApp
import com.vocatclone.app.ui.auth.AuthViewModel
import com.vocatclone.app.ui.auth.LoginScreen
import com.vocatclone.app.ui.auth.RegisterScreen
import com.vocatclone.app.ui.bookcase.BookcaseDetailRoute
import com.vocatclone.app.ui.bookcase.BookcaseFormRoute
import com.vocatclone.app.ui.home.HomeRoute
import com.vocatclone.app.ui.quiz.ActiveQuizSession
import com.vocatclone.app.ui.quiz.AutoMarkingMode
import com.vocatclone.app.ui.quiz.DictationScreen
import com.vocatclone.app.ui.quiz.FlashcardSessionScreen
import com.vocatclone.app.ui.quiz.MultipleChoiceScreen
import com.vocatclone.app.ui.quiz.QuizMode
import com.vocatclone.app.ui.quiz.QuizRoute
import com.vocatclone.app.ui.quiz.QuizStudyMethod
import com.vocatclone.app.ui.quiz.QuizViewModel
import com.vocatclone.app.ui.settings.SettingsRoute
import com.vocatclone.app.ui.settings.SettingsStore
import com.vocatclone.app.ui.splash.SplashScreen
import com.vocatclone.app.ui.stats.StatsRoute
import com.vocatclone.app.ui.welcome.WelcomeScreen
import com.vocatclone.app.ui.word.WordDetailRoute
import com.vocatclone.app.ui.word.WordFormRoute
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Thời gian hiện màn Splash (mili giây). */
private const val SPLASH_DURATION_MS = 1200L
private const val PREFS_NAME = "vocat_prefs"
private const val KEY_SEEN_WELCOME = "seen_welcome"

/**
 * Khung điều hướng của cả app (thay cho việc MainActivity tự chọn màn bằng `when`).
 *
 * - Chưa đăng nhập thì sau Splash/Welcome vào LOGIN; đăng nhập hoặc đăng ký xong vào MAIN (Home)
 *   và xóa các màn đăng nhập khỏi back stack, nên bấm Back ở Home không quay lại màn Login.
 * - Đăng xuất thì về LOGIN và xóa toàn bộ back stack.
 * - Các route có tham số xem ở [Routes]; mỗi route nối ViewModel vào màn tương ứng qua một `...Route`.
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }

    // Email lấy từ AuthStateListener để UI tự cập nhật khi đăng nhập/đăng xuất.
    var userEmail by remember { mutableStateOf(auth.currentUser?.email) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { userEmail = it.currentUser?.email }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val quizViewModel: QuizViewModel = viewModel()
    var activeQuizSession by remember { mutableStateOf<ActiveQuizSession?>(null) }

    /** Màn đầu tiên sau phần giới thiệu (Splash/Welcome). */
    fun routeAfterIntro() = if (auth.currentUser == null) Routes.LOGIN else Routes.MAIN

    NavHost(navController = navController, startDestination = Routes.SPLASH, modifier = modifier) {

        composable(Routes.SPLASH) {
            SplashScreen()
            LaunchedEffect(Unit) {
                delay(SPLASH_DURATION_MS.milliseconds)
                val next = if (prefs.getBoolean(KEY_SEEN_WELCOME, false)) routeAfterIntro() else Routes.WELCOME
                navController.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
            }
        }

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onStartClick = {
                    prefs.edit { putBoolean(KEY_SEEN_WELCOME, true) }
                    navController.navigate(routeAfterIntro()) { popUpTo(Routes.WELCOME) { inclusive = true } }
                }
            )
        }

        composable(Routes.LOGIN) {
            val viewModel: AuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            LaunchedEffect(uiState.isSuccess) { if (uiState.isSuccess) navController.goHome() }
            LoginScreen(
                uiState = uiState,
                onBack = { navController.backOrFinish(context) },
                onLogin = viewModel::signIn,
                onRegisterClick = {
                    viewModel.clearMessages()
                    navController.navigate(Routes.REGISTER) { launchSingleTop = true }
                },
                onSendPasswordReset = viewModel::sendPasswordReset,
                onDismissMessage = viewModel::clearMessages
            )
        }

        composable(Routes.REGISTER) {
            val viewModel: AuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            LaunchedEffect(uiState.isSuccess) { if (uiState.isSuccess) navController.goHome() }
            RegisterScreen(
                uiState = uiState,
                onBack = { navController.backOrFinish(context) },
                onRegister = viewModel::register,
                onLoginClick = {
                    // Đến từ LOGIN thì chỉ cần quay lại; mở thẳng REGISTER thì thay nó bằng LOGIN.
                    if (!navController.popBackStack(Routes.LOGIN, inclusive = false)) {
                        navController.navigate(Routes.LOGIN) { popUpTo(Routes.REGISTER) { inclusive = true } }
                    }
                },
                onDismissMessage = viewModel::clearMessages
            )
        }

        composable(Routes.MAIN) {
            val settingsStore = remember(context) { SettingsStore(context) }
            val reminderEnabled = settingsStore.load().reminderEnabled
            MainApp(
                userEmail = userEmail,
                vocabNotificationOn = reminderEnabled,
                onSignOut = {
                    auth.signOut()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onAccountClick = {
                    if (userEmail == null) navController.navigate(Routes.LOGIN) { launchSingleTop = true }
                },
                onRegisterClick = { navController.navigate(Routes.REGISTER) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                onOpenStats = { navController.navigate(Routes.STATS) { launchSingleTop = true } },
                vocabulary = { m ->
                    HomeRoute(
                        modifier = m,
                        onAddBookcase = { navController.navigate(Routes.bookcaseForm()) },
                        onOpenBookcase = { id -> navController.navigate(Routes.bookcaseDetail(id)) },
                        onEditBookcase = { id -> navController.navigate(Routes.bookcaseForm(id)) },
                        onOpenWord = { wordId -> navController.navigate(Routes.wordDetail(wordId)) }
                    )
                },
                quiz = { m ->
                    QuizRoute(
                        modifier = m,
                        viewModel = quizViewModel,
                        onStartSession = { session ->
                            if (session.config.mode == QuizMode.BLINKER) {
                                Toast.makeText(
                                    context,
                                    "${session.config.mode.displayName} — đang phát triển màn làm bài",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                activeQuizSession = session
                                navController.navigate(Routes.QUIZ_SESSION) { launchSingleTop = true }
                            }
                        }
                    )
                }
            )
        }

        // ---- Các route có tham số ----

        composable(
            route = Routes.BOOKCASE_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_BOOKCASE_ID) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.ARG_BOOKCASE_ID) ?: NO_ID
            BookcaseDetailRoute(
                bookcaseId = id,
                onBack = { navController.popBackStack() },
                onAddWord = { bookcaseId -> navController.navigate(Routes.wordForm(bookcaseId)) },
                onOpenWord = { wordId -> navController.navigate(Routes.wordDetail(wordId)) },
                onEditWord = { wordId -> navController.navigate(Routes.wordForm(id, wordId)) }
            )
        }

        composable(
            route = Routes.BOOKCASE_FORM,
            arguments = listOf(
                navArgument(Routes.ARG_BOOKCASE_ID) { type = NavType.LongType; defaultValue = NO_ID }
            )
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.ARG_BOOKCASE_ID) ?: NO_ID
            BookcaseFormRoute(
                bookcaseId = id.takeIf { it != NO_ID },
                onDone = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.WORD_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_WORD_ID) { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong(Routes.ARG_WORD_ID) ?: NO_ID
            WordDetailRoute(
                wordId = id,
                onBack = { navController.popBackStack() },
                onEdit = { bookcaseId -> navController.navigate(Routes.wordForm(bookcaseId, id)) }
            )
        }

        composable(
            route = Routes.WORD_FORM,
            arguments = listOf(
                navArgument(Routes.ARG_BOOKCASE_ID) { type = NavType.LongType },
                navArgument(Routes.ARG_WORD_ID) { type = NavType.LongType; defaultValue = NO_ID }
            )
        ) { entry ->
            val bookcaseId = entry.arguments?.getLong(Routes.ARG_BOOKCASE_ID) ?: NO_ID
            val wordId = entry.arguments?.getLong(Routes.ARG_WORD_ID) ?: NO_ID
            WordFormRoute(
                bookcaseId = bookcaseId,
                wordId = wordId.takeIf { it != NO_ID },
                onDone = { navController.popBackStack() }
            )
        }

        composable(Routes.QUIZ_SESSION) {
            val session = activeQuizSession
            if (session == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                val exit: () -> Unit = { navController.popBackStack() }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val updateMastered = session.config.autoMarking != AutoMarkingMode.OFF
                    when (session.config.mode) {
                        QuizMode.FLASH_CARD -> FlashcardSessionScreen(
                            title = session.title,
                            cards = session.cards,
                            onExit = exit,
                            autoRead = session.config.autoRead,
                            sourceLang = session.sourceLang,
                            config = session.config,
                            onToggleMastered = { card -> quizViewModel.toggleMastered(card.id) },
                            onSetMastered = { card, mastered -> quizViewModel.setMastered(card.id, mastered) },
                            onSessionComplete = { results ->
                                quizViewModel.recordSessionReviews(results, updateMastered, QuizMode.FLASH_CARD)
                            }
                        )
                        QuizMode.MULTIPLE_CHOICE -> MultipleChoiceScreen(
                            title = session.title,
                            cards = session.cards,
                            onExit = exit,
                            autoNext = session.config.autoNext,
                            delaySeconds = session.config.delaySeconds,
                            autoRead = session.config.autoRead,
                            sourceLang = session.sourceLang,
                            autoGrade = updateMastered,
                            distractorPool = session.distractorPool,
                            adaptiveDistractors = session.config.studyMethod == QuizStudyMethod.FSRS,
                            onToggleMastered = { card -> quizViewModel.toggleMastered(card.id) },
                            onSetMastered = { card, mastered -> quizViewModel.setMastered(card.id, mastered) },
                            onSessionComplete = { results ->
                                quizViewModel.recordSessionReviews(results, updateMastered, QuizMode.MULTIPLE_CHOICE)
                            }
                        )
                        QuizMode.DICTATION -> DictationScreen(
                            title = session.title,
                            cards = session.cards,
                            config = session.config,
                            onExit = exit,
                            sourceLang = session.sourceLang,
                            onToggleMastered = { card -> quizViewModel.toggleMastered(card.id) },
                            onSetMastered = { card, mastered -> quizViewModel.setMastered(card.id, mastered) },
                            onSessionComplete = { results ->
                                quizViewModel.recordSessionReviews(results, updateMastered, QuizMode.DICTATION)
                            }
                        )
                        QuizMode.BLINKER -> LaunchedEffect(Unit) { exit() }
                    }
                }
            }
        }

        composable(Routes.SETTINGS) {
            SettingsRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.STATS) {
            StatsRoute(onBack = { navController.popBackStack() })
        }
    }
}

/** Vào Home (MAIN) và xóa toàn bộ back stack cũ (Splash/Login/Register) để Back không quay lại màn đăng nhập. */
private fun NavHostController.goHome() {
    navigate(Routes.MAIN) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Back: quay về màn trước; nếu đây là màn duy nhất trong back stack thì thoát app. */
private fun NavHostController.backOrFinish(context: Context) {
    if (!popBackStack()) (context as? Activity)?.finish()
}
