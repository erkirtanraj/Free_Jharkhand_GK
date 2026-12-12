package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ads.LocalAdMobManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.features.about.AboutAppScreen
import com.example.features.bookmarks.BookmarksScreen
import com.example.features.exams.ExamWiseScreen
import com.example.features.history.QuizHistoryScreen
import com.example.features.home.HomeDashboardScreen
import com.example.features.library.LibraryHubScreen
import com.example.features.mock.MockTestScreen
import com.example.features.notes.LocalPdfViewerScreen
import com.example.features.notes.StudyNoteDetailScreen
import com.example.features.notes.StudyNotesScreen
import com.example.features.onboarding.OnboardingScreen
import com.example.features.practice.QuestionPracticeScreen
import com.example.features.quiz.QuizScreen
import com.example.features.result.QuizResultScreen
import com.example.features.review.AnswerReviewScreen
import com.example.features.sections.QuestionSectionScreen
import com.example.features.settings.SettingsScreen
import com.example.features.splash.SplashScreen
import com.example.features.subjects.SubjectSelectionScreen
import com.example.localization.StringsProvider
import com.example.models.AppThemeMode
import com.example.models.QuestionSection
import com.example.models.QuizMode
import com.example.models.SubjectId
import com.example.providers.AppViewModel
import com.example.ui.theme.JharkhandGkTheme
import kotlinx.coroutines.launch

object AppRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SUBJECTS = "subjects"
    const val MOCKS = "mocks"
    const val NOTES = "notes"
    const val LIBRARY = "library"
    const val PRACTICE = "practice"
    const val QUIZ = "quiz"
    const val RESULT = "result"
    const val REVIEW = "review"
    const val NOTE_DETAIL = "note_detail/{noteId}"
    const val PDF_VIEWER = "pdf_viewer/{noteId}"
    const val BOOKMARKS = "bookmarks"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val EXAM_WISE = "exam_wise"
    const val HISTORY_PYQ = "history_pyq"
    const val DAILY_QUESTIONS = "daily_questions"

    fun noteDetail(noteId: String) = "note_detail/$noteId"
    fun pdfViewer(noteId: String) = "pdf_viewer/$noteId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        val appContainer = (application as JharkhandGkApplication).container
        runCatching {
            appContainer.adMobManager.gatherConsentAndInitialize(this)
        }

        setContent {
            val appViewModel: AppViewModel = viewModel(
                factory = AppViewModel.Factory(
                    questionRepository = appContainer.questionRepository,
                    studyRepository = appContainer.studyRepository,
                    userProgressRepository = appContainer.userProgressRepository,
                    questionSyncManager = appContainer.questionSyncManager,
                    adMobManager = appContainer.adMobManager
                )
            )
            JharkhandGkAppRoot(viewModel = appViewModel)
        }
    }
}

@Composable
fun JharkhandGkAppRoot(viewModel: AppViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val darkTheme = when (uiState.preferences.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val componentActivity = activity as? ComponentActivity
    DisposableEffect(componentActivity, darkTheme) {
        componentActivity?.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        onDispose { }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncQuizTimerWithClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val strings = StringsProvider.forLanguage(uiState.preferences.language)

    CompositionLocalProvider(LocalAdMobManager provides viewModel.adMobManager) {
    JharkhandGkTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val topLevelTabs = listOf(
            BottomNavTab(AppRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavTab(AppRoutes.SUBJECTS, strings.navSubjects, Icons.Filled.Category, Icons.Outlined.Category, "nav_subjects"),
            BottomNavTab(AppRoutes.MOCKS, strings.navMock, Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_mocks"),
            BottomNavTab(AppRoutes.NOTES, strings.navNotes, Icons.Filled.Description, Icons.Outlined.Description, "nav_notes"),
            BottomNavTab(AppRoutes.LIBRARY, strings.navMore, Icons.AutoMirrored.Filled.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks, "nav_library")
        )
        val topLevelRoutes = remember { topLevelTabs.map { it.route }.toSet() }
        val showChromeNav = currentRoute in topLevelRoutes

        // Essential learning navigation is never blocked by full-screen ads.
        fun navigateNextPage(route: String) {
            navController.navigate(route)
        }

        fun navigateTab(route: String) {
            if (route == currentRoute) return
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun launchQuiz(
            mode: QuizMode,
            subjectId: SubjectId? = null,
            customIds: List<String>? = null,
            customTitleEn: String? = null,
            customTitleHi: String? = null
        ) {
            val started = viewModel.startQuiz(
                mode = mode,
                subjectFilter = subjectId,
                customQuestionIds = customIds,
                customTitleEn = customTitleEn,
                customTitleHi = customTitleHi
            )
            if (started) {
                navController.navigate(AppRoutes.QUIZ)
            } else {
                scope.launch { snackbarHostState.showSnackbar("No questions available for this selection.") }
            }
        }

        fun launchPractice(
            subjectId: SubjectId? = null,
            section: QuestionSection? = null,
            examType: String? = null,
            questionDate: String? = null,
            searchQuery: String = "",
            randomOrder: Boolean = false
        ) {
            viewModel.startPractice(
                subjectId = subjectId,
                difficulty = null,
                section = section,
                examType = examType,
                questionDate = questionDate,
                searchQuery = searchQuery,
                randomOrder = randomOrder
            )
            navController.navigate(AppRoutes.PRACTICE)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showChromeNav && useNavigationRail) {
                    NavigationRail(
                        windowInsets = WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Vertical + WindowInsetsSides.Start
                        )
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showChromeNav && !useNavigationRail) {
                            NavigationBar {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.SPLASH
                    ) {
                        // 1. Splash Screen (Ad-Free, fast transition to Onboarding/Home)
                        composable(AppRoutes.SPLASH) {
                            SplashScreen(
                                isLoadingData = uiState.isLoading,
                                onboardingCompleted = uiState.preferences.onboardingCompleted,
                                onNavigateToOnboarding = {
                                    navController.navigate(AppRoutes.ONBOARDING) {
                                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                    }
                                },
                                onNavigateToHome = {
                                    navController.navigate(AppRoutes.HOME) {
                                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 2. Onboarding Screen
                        composable(AppRoutes.ONBOARDING) {
                            OnboardingScreen(
                                language = uiState.preferences.language,
                                onLanguageChange = viewModel::setLanguage,
                                onFinish = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(AppRoutes.HOME) {
                                        popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 3. Home Dashboard
                        composable(AppRoutes.HOME) {
                            HomeDashboardScreen(
                                uiState = uiState,
                                onLanguageChange = viewModel::setLanguage,
                                onStartQuiz = { mode, subj -> launchQuiz(mode, subj) },
                                onOpenPractice = { subj -> launchPractice(subjectId = subj) },
                                onSearchQuestions = { query -> launchPractice(searchQuery = query) },
                                onOpenJharkhandGk = {
                                    launchPractice(section = QuestionSection.JHARKHAND_GK)
                                },
                                onOpenHistoryPyq = { navigateNextPage(AppRoutes.HISTORY_PYQ) },
                                onOpenDailyQuestions = { navigateNextPage(AppRoutes.DAILY_QUESTIONS) },
                                onOpenExamWise = { navigateNextPage(AppRoutes.EXAM_WISE) },
                                onSyncNow = {
                                    viewModel.syncQuestionBankNow(force = true) { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onOpenSubjects = { navigateTab(AppRoutes.SUBJECTS) },
                                onOpenMockHub = { navigateTab(AppRoutes.MOCKS) },
                                onOpenNotes = { navigateTab(AppRoutes.NOTES) },
                                onOpenBookmarks = { navigateNextPage(AppRoutes.BOOKMARKS) },
                                onOpenHistory = { navigateNextPage(AppRoutes.HISTORY) },
                                onOpenAttemptReview = { attempt ->
                                    viewModel.openAttemptForReview(attempt)
                                    navigateNextPage(AppRoutes.REVIEW)
                                },
                                onOpenSettings = { navigateNextPage(AppRoutes.SETTINGS) },
                                contentPadding = innerPadding
                            )
                        }

                        // 4. Subject Selection
                        composable(AppRoutes.SUBJECTS) {
                            SubjectSelectionScreen(
                                uiState = uiState,
                                onPracticeSubject = { subj -> launchPractice(subjectId = subj) },
                                onStartSubjectQuiz = { subj -> launchQuiz(QuizMode.SUBJECT_QUIZ, subj) },
                                contentPadding = innerPadding
                            )
                        }

                        // 5. Question Practice
                        composable(AppRoutes.PRACTICE) {
                            QuestionPracticeScreen(
                                uiState = uiState,
                                practiceState = practiceState,
                                onLanguageChange = viewModel::setLanguage,
                                onFilterChange = { subj, diff ->
                                    viewModel.startPractice(
                                        subjectId = subj,
                                        difficulty = diff,
                                        section = practiceState.selectedSection,
                                        examType = practiceState.selectedExamType,
                                        questionDate = practiceState.selectedDate,
                                        searchQuery = practiceState.searchQuery,
                                        randomOrder = practiceState.isRandomOrder
                                    )
                                },
                                onSearchQueryChange = viewModel::updatePracticeSearchQuery,
                                onShuffleRandom = viewModel::shufflePracticeQuestions,
                                onClearScope = {
                                    viewModel.startPractice(
                                        subjectId = practiceState.selectedSubject,
                                        difficulty = practiceState.selectedDifficulty,
                                        section = null,
                                        examType = null,
                                        questionDate = null,
                                        searchQuery = practiceState.searchQuery,
                                        randomOrder = false
                                    )
                                },
                                onSelectOption = { idx ->
                                    practiceState.currentQuestion?.let { q ->
                                        viewModel.selectPracticeOption(q, idx)
                                    }
                                },
                                onToggleBookmark = viewModel::toggleBookmark,
                                onReportQuestion = viewModel::reportQuestion,
                                onNavigateIndex = viewModel::goToPracticeIndex,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Excel Sheet 2: History PYQ
                        composable(AppRoutes.HISTORY_PYQ) {
                            QuestionSectionScreen(
                                section = QuestionSection.HISTORY_PYQ,
                                uiState = uiState,
                                onStartPractice = { subj, date, random ->
                                    launchPractice(
                                        subjectId = subj,
                                        section = QuestionSection.HISTORY_PYQ,
                                        questionDate = date,
                                        randomOrder = random
                                    )
                                },
                                onStartQuiz = { titleEn, titleHi, ids ->
                                    launchQuiz(
                                        mode = QuizMode.SUBJECT_QUIZ,
                                        customIds = ids,
                                        customTitleEn = titleEn,
                                        customTitleHi = titleHi
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Excel Sheet 3: Daily Question
                        composable(AppRoutes.DAILY_QUESTIONS) {
                            QuestionSectionScreen(
                                section = QuestionSection.DAILY_QUESTION,
                                uiState = uiState,
                                onStartPractice = { subj, date, random ->
                                    launchPractice(
                                        subjectId = subj,
                                        section = QuestionSection.DAILY_QUESTION,
                                        questionDate = date,
                                        randomOrder = random
                                    )
                                },
                                onStartQuiz = { titleEn, titleHi, ids ->
                                    launchQuiz(
                                        mode = QuizMode.DAILY_10,
                                        customIds = ids,
                                        customTitleEn = titleEn,
                                        customTitleHi = titleHi
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Excel Sheet 4: Exam Wise Questions (11 Competitive Exams)
                        composable(AppRoutes.EXAM_WISE) {
                            ExamWiseScreen(
                                uiState = uiState,
                                onPracticeExam = { examType, random ->
                                    launchPractice(
                                        examType = examType,
                                        randomOrder = random
                                    )
                                },
                                onStartExamQuiz = { examName, ids ->
                                    launchQuiz(
                                        mode = QuizMode.SUBJECT_QUIZ,
                                        customIds = ids,
                                        customTitleEn = "$examName Quiz",
                                        customTitleHi = "$examName क्विज़"
                                    )
                                },
                                onPracticeAllExamsRandom = {
                                    launchPractice(
                                        section = QuestionSection.EXAM_TYPE,
                                        randomOrder = true
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 6. Active Quiz Screen (Strictly Ad-Free)
                        composable(AppRoutes.QUIZ) {
                            QuizScreen(
                                quizState = activeQuiz,
                                language = uiState.preferences.language,
                                bookmarkedIds = uiState.progress.bookmarkedQuestionIds,
                                onLanguageChange = viewModel::setLanguage,
                                onSelectOption = viewModel::selectQuizOption,
                                onClearOption = viewModel::clearQuizOption,
                                onToggleReviewMark = viewModel::toggleMarkForReview,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onJumpToIndex = viewModel::goToQuizIndex,
                                onSubmit = { viewModel.submitActiveQuiz() },
                                onAbort = {
                                    viewModel.abortActiveQuiz()
                                    navController.popBackStack()
                                },
                                onQuizFinishedNavigate = {
                                    // Transition cleanly to Result screen, then optionally show frequency-capped Interstitial
                                    navController.navigate(AppRoutes.RESULT) {
                                        popUpTo(AppRoutes.QUIZ) { inclusive = true }
                                    }
                                    viewModel.adMobManager.maybeShowInterstitial(activity)
                                }
                            )
                        }

                        // 7. Quiz Result Screen
                        composable(AppRoutes.RESULT) {
                            val last = uiState.lastCompletedAttempt
                            QuizResultScreen(
                                attempt = last,
                                language = uiState.preferences.language,
                                canShowAds = uiState.adStatus.canRequestAds,
                                onReviewAnswers = {
                                    last?.let { viewModel.openAttemptForReview(it) }
                                    navigateNextPage(AppRoutes.REVIEW)
                                },
                                onRetake = {
                                    val mode = last?.let { QuizMode.fromId(it.modeId) } ?: QuizMode.DAILY_10
                                    val subj = last?.subjectKey?.let { SubjectId.fromKey(it) }
                                    navController.popBackStack()
                                    launchQuiz(mode, subj)
                                },
                                onGoHome = {
                                    navController.navigate(AppRoutes.HOME) {
                                        popUpTo(AppRoutes.HOME) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        // 8. Answer Review Screen
                        composable(AppRoutes.REVIEW) {
                            AnswerReviewScreen(
                                attempt = uiState.activeReviewAttempt,
                                allQuestions = uiState.allQuestions,
                                bookmarkedIds = uiState.progress.bookmarkedQuestionIds,
                                reportedIds = uiState.progress.reportedQuestionIds,
                                language = uiState.preferences.language,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onReportQuestion = viewModel::reportQuestion,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 9. Mock Test Hub
                        composable(AppRoutes.MOCKS) {
                            MockTestScreen(
                                uiState = uiState,
                                onToggleNegativeMarking = viewModel::setNegativeMarkingEnabled,
                                onStartMode = { mode -> launchQuiz(mode) },
                                onWatchRewardedForBonus = {
                                    viewModel.adMobManager.showRewardedAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            // Reward granted strictly after verified AdMob reward callback
                                            viewModel.unlockRevisionBonus()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Topper Revision Blueprint unlocked!")
                                            }
                                        },
                                        onOfflineFallback = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Rewarded ad unavailable right now. Connect to the internet and try again."
                                                )
                                            }
                                        }
                                    )
                                },
                                onWatchRewardedInterstitialForSprint = {
                                    viewModel.adMobManager.showRewardedInterstitialAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            // Bonus revision sprint launches strictly after verified reward callback
                                            val sprintIds = uiState.allQuestions
                                                .shuffled()
                                                .take(10)
                                                .map { it.id }
                                            launchQuiz(
                                                mode = QuizMode.DAILY_10,
                                                customIds = sprintIds,
                                                customTitleEn = "Bonus High-Yield Revision Sprint",
                                                customTitleHi = "बोनस हाई-यील्ड रिवीजन स्प्रिंट"
                                            )
                                        },
                                        onOfflineFallback = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Rewarded Interstitial ad unavailable right now. Try again when online."
                                                )
                                            }
                                        }
                                    )
                                },
                                contentPadding = innerPadding
                            )
                        }

                        // 10. Study Notes + Detail + Local PDF Viewer
                        composable(AppRoutes.NOTES) {
                            StudyNotesScreen(
                                uiState = uiState,
                                onOpenNote = { noteId -> navigateNextPage(AppRoutes.noteDetail(noteId)) },
                                onOpenNotePdf = { noteId -> navigateNextPage(AppRoutes.pdfViewer(noteId)) },
                                contentPadding = innerPadding
                            )
                        }

                        composable(
                            route = AppRoutes.NOTE_DETAIL,
                            arguments = listOf(navArgument("noteId") { type = NavType.StringType })
                        ) { entry ->
                            val noteId = entry.arguments?.getString("noteId").orEmpty()
                            val note = uiState.studyNotes.firstOrNull { it.id == noteId }
                            StudyNoteDetailScreen(
                                note = note,
                                language = uiState.preferences.language,
                                onOpenPdf = { id -> navigateNextPage(AppRoutes.pdfViewer(id)) },
                                onPracticeSubject = { subj -> launchPractice(subj) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = AppRoutes.PDF_VIEWER,
                            arguments = listOf(navArgument("noteId") { type = NavType.StringType })
                        ) { entry ->
                            val noteId = entry.arguments?.getString("noteId").orEmpty()
                            val note = uiState.studyNotes.firstOrNull { it.id == noteId }
                            LocalPdfViewerScreen(
                                note = note,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Library Hub (5th Bottom Tab)
                        composable(AppRoutes.LIBRARY) {
                            LibraryHubScreen(
                                uiState = uiState,
                                onOpenBookmarks = { navigateNextPage(AppRoutes.BOOKMARKS) },
                                onOpenHistory = { navigateNextPage(AppRoutes.HISTORY) },
                                onOpenSettings = { navigateNextPage(AppRoutes.SETTINGS) },
                                onOpenAbout = { navigateNextPage(AppRoutes.ABOUT) },
                                contentPadding = innerPadding
                            )
                        }

                        // 11. Bookmarks Screen
                        composable(AppRoutes.BOOKMARKS) {
                            BookmarksScreen(
                                uiState = uiState,
                                onRemoveBookmark = viewModel::toggleBookmark,
                                onStartBookmarkedQuiz = { ids ->
                                    launchQuiz(QuizMode.BOOKMARK_QUIZ, customIds = ids)
                                },
                                onOpenPractice = { launchPractice(null) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 12. Quiz History Screen
                        composable(AppRoutes.HISTORY) {
                            QuizHistoryScreen(
                                uiState = uiState,
                                onOpenAttemptReview = { attempt ->
                                    viewModel.openAttemptForReview(attempt)
                                    navigateNextPage(AppRoutes.REVIEW)
                                },
                                onClearHistory = viewModel::clearHistory,
                                onStartDailyQuiz = { launchQuiz(QuizMode.DAILY_10) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 13. Settings Screen
                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onLanguageChange = viewModel::setLanguage,
                                onThemeChange = viewModel::setThemeMode,
                                onNegativeMarkingChange = viewModel::setNegativeMarkingEnabled,
                                onSaveSyncUrl = viewModel::updateRemoteSyncUrl,
                                onSyncNow = { cb ->
                                    viewModel.syncQuestionBankNow(force = true, onResult = cb)
                                },
                                onImportCsv = { csvText, cb ->
                                    viewModel.importSpreadsheetCsv(
                                        csvText = csvText,
                                        sourceLabel = "Imported CSV",
                                        onResult = cb
                                    )
                                },
                                onOpenPrivacyConsent = { cb ->
                                    if (activity != null) {
                                        viewModel.adMobManager.showPrivacyOptionsForm(activity, cb)
                                    } else {
                                        cb("Privacy preferences saved locally.")
                                    }
                                },
                                onResetProgress = viewModel::resetAllProgress,
                                onOpenAbout = { navigateNextPage(AppRoutes.ABOUT) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 14. About App Screen
                        composable(AppRoutes.ABOUT) {
                            AboutAppScreen(
                                language = uiState.preferences.language,
                                totalQuestions = uiState.allQuestions.size,
                                totalNotes = uiState.studyNotes.size,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
