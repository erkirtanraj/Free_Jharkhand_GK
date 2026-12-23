package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.ads.AdMobManager
import com.example.ads.AdPlacement
import com.example.ads.AdaptiveBannerAdSlot
import com.example.features.about.AboutAppScreen
import com.example.features.bookmarks.BookmarksScreen
import com.example.features.exams.ExamWiseScreen
import com.example.features.history.QuizHistoryScreen
import com.example.features.home.HomeDashboardScreen
import com.example.features.library.LibraryHubScreen
import com.example.features.map.JharkhandDistrictMapScreen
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
import com.example.ui.theme.appCanvasBrush
import com.example.widgets.AppBlockSurface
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
    const val DISTRICT_MAP = "district_map"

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
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val appContainer = runCatching {
            (application as? JharkhandGkApplication)?.container
        }.getOrNull() ?: AppContainer(application)

        setContent {
            val appViewModel: AppViewModel = viewModel(
                factory = AppViewModel.Factory(
                    questionRepository = appContainer.questionRepository,
                    studyRepository = appContainer.studyRepository,
                    userProgressRepository = appContainer.userProgressRepository,
                    questionSyncManager = appContainer.questionSyncManager
                )
            )
            JharkhandGkAppRoot(
                viewModel = appViewModel,
                adMobManager = appContainer.adMobManager
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun JharkhandGkAppRoot(
    viewModel: AppViewModel,
    adMobManager: AdMobManager
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adStatus by adMobManager.status.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(activeQuiz?.isFinished, activeQuiz != null) {
        adMobManager.setActiveTestRunning(activeQuiz != null && activeQuiz?.isFinished == false)
    }

    val darkTheme = when (uiState.preferences.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val strings = StringsProvider.forLanguage(uiState.preferences.language)

    JharkhandGkTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        LaunchedEffect(currentRoute) {
            adMobManager.lifecycleManager.currentRoute = currentRoute
        }

        // Defer UMP consent & off-main-thread AdMob/WebView initialization until after SplashScreen finishes
        var hasTriggeredConsent by remember { mutableStateOf(false) }
        LaunchedEffect(activity, currentRoute) {
            if (!hasTriggeredConsent &&
                activity != null &&
                currentRoute != null &&
                currentRoute != AppRoutes.SPLASH
            ) {
                hasTriggeredConsent = true
                adMobManager.gatherConsentAndInitialize(activity)
            }
        }

        // Attach centralized AdLifecycleManager (handles App Open on genuine background return + Banner pause/resume/destroy)
        DisposableEffect(lifecycleOwner, activity) {
            if (activity != null) {
                adMobManager.lifecycleManager.attach(lifecycleOwner, activity)
            }
            val timerObserver = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) {
                    viewModel.syncQuizTimerWithClock()
                }
            }
            lifecycleOwner.lifecycle.addObserver(timerObserver)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(timerObserver)
                adMobManager.lifecycleManager.detach(lifecycleOwner)
            }
        }

        val topLevelTabs = listOf(
            BottomNavTab(AppRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavTab(AppRoutes.SUBJECTS, strings.navSubjects, Icons.Filled.Category, Icons.Outlined.Category, "nav_subjects"),
            BottomNavTab(AppRoutes.MOCKS, strings.navMock, Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_mocks"),
            BottomNavTab(AppRoutes.NOTES, strings.navNotes, Icons.Filled.Description, Icons.Outlined.Description, "nav_notes"),
            BottomNavTab(AppRoutes.LIBRARY, strings.navMore, Icons.AutoMirrored.Filled.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks, "nav_library")
        )
        val topLevelRoutes = remember { topLevelTabs.map { it.route }.toSet() }
        val chromeExcludedRoutes = remember { setOf(AppRoutes.SPLASH, AppRoutes.ONBOARDING) }
        val showChromeNav = currentRoute != null && currentRoute !in chromeExcludedRoutes
        val activeTabRoute = when (currentRoute) {
            AppRoutes.HOME, AppRoutes.HISTORY_PYQ, AppRoutes.DAILY_QUESTIONS, AppRoutes.EXAM_WISE -> AppRoutes.HOME
            AppRoutes.SUBJECTS, AppRoutes.PRACTICE, AppRoutes.DISTRICT_MAP -> AppRoutes.SUBJECTS
            AppRoutes.MOCKS, AppRoutes.QUIZ, AppRoutes.RESULT, AppRoutes.REVIEW -> AppRoutes.MOCKS
            AppRoutes.NOTES, AppRoutes.NOTE_DETAIL, AppRoutes.PDF_VIEWER -> AppRoutes.NOTES
            AppRoutes.LIBRARY, AppRoutes.BOOKMARKS, AppRoutes.HISTORY, AppRoutes.SETTINGS, AppRoutes.ABOUT -> AppRoutes.LIBRARY
            else -> null
        }

        fun navigateWithInterstitial(
            routeForGate: String? = currentRoute,
            onNavigate: () -> Unit
        ) {
            adMobManager.handleInterstitialNavigationClick(
                activity = activity,
                currentRoute = routeForGate,
                onNavigate = onNavigate
            )
        }

        fun popBackWithInterstitial() {
            navigateWithInterstitial {
                navController.popBackStack()
            }
        }

        val eligibleSystemBackRoutes = remember {
            setOf(
                AppRoutes.PRACTICE,
                AppRoutes.HISTORY_PYQ,
                AppRoutes.DAILY_QUESTIONS,
                AppRoutes.EXAM_WISE,
                AppRoutes.RESULT,
                AppRoutes.REVIEW,
                AppRoutes.NOTE_DETAIL,
                AppRoutes.PDF_VIEWER,
                AppRoutes.DISTRICT_MAP,
                AppRoutes.BOOKMARKS,
                AppRoutes.HISTORY,
                AppRoutes.SETTINGS,
                AppRoutes.ABOUT
            )
        }

        // System back button / predictive back gesture on eligible secondary screens
        BackHandler(
            enabled = currentRoute in eligibleSystemBackRoutes &&
                (activeQuiz == null || activeQuiz?.isFinished == true)
        ) {
            popBackWithInterstitial()
        }

        fun navigateTab(route: String) {
            val isCurrentlyTopLevel = currentRoute in topLevelRoutes
            if (route != currentRoute) {
                adMobManager.recordEligibleNavigationClick(
                    listOf(
                        AdPlacement.REWARDED_TEST_START,
                        AdPlacement.NATIVE_FEED
                    )
                )
                navigateWithInterstitial {
                    navController.navigate(route) {
                        popUpTo(AppRoutes.HOME) {
                            saveState = isCurrentlyTopLevel
                        }
                        launchSingleTop = true
                        restoreState = isCurrentlyTopLevel && route != activeTabRoute
                    }
                }
            }
        }

        var isLoadingTestAd by remember { mutableStateOf(false) }

        fun launchQuiz(
            mode: QuizMode,
            subjectId: SubjectId? = null,
            customIds: List<String>? = null,
            customTitleEn: String? = null,
            customTitleHi: String? = null,
            popCurrentOnStart: Boolean = false
        ) {
            // Verify questions exist before loading/showing a Rewarded Ad
            if (!viewModel.hasQuestionsForQuiz(mode, subjectId, customIds)) {
                scope.launch { snackbarHostState.showSnackbar("No questions available for this selection.") }
                return
            }

            fun startQuizSessionNow() {
                val started = viewModel.startQuiz(
                    mode = mode,
                    subjectFilter = subjectId,
                    customQuestionIds = customIds,
                    customTitleEn = customTitleEn,
                    customTitleHi = customTitleHi
                )
                if (started) {
                    if (popCurrentOnStart) {
                        navController.popBackStack()
                    }
                    navController.navigate(AppRoutes.QUIZ)
                } else {
                    scope.launch { snackbarHostState.showSnackbar("No questions available for this selection.") }
                }
            }

            // Load and display Rewarded Ad first; start the test upon ad completion
            adMobManager.loadAndShowRewardedAdForTest(
                activity = activity,
                onLoadingChanged = { loading -> isLoadingTestAd = loading },
                onAdCompletedStartTest = { startQuizSessionNow() },
                onAdDismissedIncomplete = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            StringsProvider.pickInline(
                                uiState.preferences.language,
                                "टेस्ट शुरू करने के लिए कृपया पूरा विज्ञापन देखें।",
                                "Please watch the full ad to start the test."
                            )
                        )
                    }
                },
                onAdUnavailableFallback = { startQuizSessionNow() }
            )
        }

        fun launchPractice(
            subjectId: SubjectId? = null,
            section: QuestionSection? = null,
            examType: String? = null,
            questionDate: String? = null,
            randomOrder: Boolean = false
        ) {
            adMobManager.recordEligibleNavigationClick(
                listOf(AdPlacement.REWARDED_TEST_START)
            )
            navigateWithInterstitial {
                viewModel.startPractice(
                    subjectId = subjectId,
                    difficulty = null,
                    section = section,
                    examType = examType,
                    questionDate = questionDate,
                    randomOrder = randomOrder
                )
                navController.navigate(AppRoutes.PRACTICE)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(appCanvasBrush(darkTheme))
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showChromeNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = activeTabRoute == tab.route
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
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showChromeNav) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("global_bottom_chrome")
                            ) {
                                AdaptiveBannerAdSlot(
                                    adMobManager = adMobManager,
                                    adLabel = StringsProvider.pickInline(
                                        uiState.preferences.language,
                                        "विज्ञापन",
                                        "Ad"
                                    ),
                                    docked = true,
                                    modifier = if (useNavigationRail) Modifier.navigationBarsPadding() else Modifier
                                )
                                if (!useNavigationRail) {
                                    NavigationBar {
                                        topLevelTabs.forEach { tab ->
                                            val selected = activeTabRoute == tab.route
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
                        }
                    }
                ) { innerPadding ->
                    val layoutDirection = LocalLayoutDirection.current
                    val topTabContentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (showChromeNav) {
                                    Modifier
                                        .padding(bottom = innerPadding.calculateBottomPadding())
                                        .consumeWindowInsets(WindowInsets.navigationBars)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.SPLASH
                        ) {
                        // 1. Splash Screen (Launcher Icon -> Splash -> Home Page)
                        composable(AppRoutes.SPLASH) {
                            SplashScreen(
                                isLoadingData = uiState.isLoading,
                                onNavigateToHome = {
                                    navController.navigate(AppRoutes.HOME) {
                                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                        launchSingleTop = true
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
                                adMobManager = adMobManager,
                                onLanguageChange = viewModel::setLanguage,
                                onStartQuiz = { mode, subj -> launchQuiz(mode, subj) },
                                onOpenPractice = { subj -> launchPractice(subjectId = subj) },
                                onOpenJharkhandGk = {
                                    launchPractice(section = QuestionSection.JHARKHAND_GK)
                                },
                                onOpenHistoryPyq = { navigateWithInterstitial { navController.navigate(AppRoutes.HISTORY_PYQ) } },
                                onOpenDailyQuestions = { navigateWithInterstitial { navController.navigate(AppRoutes.DAILY_QUESTIONS) } },
                                onOpenExamWise = { navigateWithInterstitial { navController.navigate(AppRoutes.EXAM_WISE) } },
                                onOpenSubjects = { navigateTab(AppRoutes.SUBJECTS) },
                                onOpenMockHub = { navigateTab(AppRoutes.MOCKS) },
                                onOpenNotes = { navigateTab(AppRoutes.NOTES) },
                                onOpenSettings = { navigateWithInterstitial { navController.navigate(AppRoutes.SETTINGS) } },
                                onOpenDistrictMap = { navigateWithInterstitial { navController.navigate(AppRoutes.DISTRICT_MAP) } },
                                contentPadding = topTabContentPadding
                            )
                        }

                        // 4. Subject Selection
                        composable(AppRoutes.SUBJECTS) {
                            SubjectSelectionScreen(
                                uiState = uiState,
                                adMobManager = adMobManager,
                                onOpenDistrictMap = { navigateWithInterstitial { navController.navigate(AppRoutes.DISTRICT_MAP) } },
                                onPracticeSubject = { subj -> launchPractice(subjectId = subj) },
                                onStartSubjectQuiz = { subj -> launchQuiz(QuizMode.SUBJECT_QUIZ, subj) },
                                contentPadding = topTabContentPadding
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
                                        searchQuery = "",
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
                                onBack = { popBackWithInterstitial() }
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
                                onBack = { popBackWithInterstitial() }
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
                                onBack = { popBackWithInterstitial() }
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
                                onBack = { popBackWithInterstitial() }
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
                                    // Clear active-test suppression immediately so the Result interstitial check evaluates accurately
                                    adMobManager.setActiveTestRunning(false)
                                    adMobManager.lifecycleManager.currentRoute = AppRoutes.RESULT
                                    navigateWithInterstitial(routeForGate = AppRoutes.RESULT) {
                                        navController.navigate(AppRoutes.RESULT) {
                                            popUpTo(AppRoutes.QUIZ) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        // 7. Quiz Result Screen
                        composable(AppRoutes.RESULT) {
                            val last = uiState.lastCompletedAttempt
                            QuizResultScreen(
                                attempt = last,
                                language = uiState.preferences.language,
                                adMobManager = adMobManager,
                                onReviewAnswers = {
                                    navigateWithInterstitial {
                                        last?.let { viewModel.openAttemptForReview(it) }
                                        navController.navigate(AppRoutes.REVIEW)
                                    }
                                },
                                onRetake = {
                                    val mode = last?.let { QuizMode.fromId(it.modeId) } ?: QuizMode.DAILY_10
                                    val subj = last?.subjectKey?.let { SubjectId.fromKey(it) }
                                    launchQuiz(mode, subj, popCurrentOnStart = true)
                                },
                                onGoHome = {
                                    navigateWithInterstitial {
                                        navController.navigate(AppRoutes.HOME) {
                                            popUpTo(AppRoutes.HOME) { inclusive = false }
                                            launchSingleTop = true
                                        }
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
                                language = uiState.preferences.language,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onBack = { popBackWithInterstitial() }
                            )
                        }

                        // 9. Mock Test Hub
                        composable(AppRoutes.MOCKS) {
                            MockTestScreen(
                                uiState = uiState,
                                adMobManager = adMobManager,
                                onToggleNegativeMarking = viewModel::setNegativeMarkingEnabled,
                                onStartMode = { mode -> launchQuiz(mode) },
                                onWatchRewardedForBonus = {
                                    adMobManager.showRewardedAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            viewModel.unlockRevisionBonus()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Topper Revision Blueprint unlocked!")
                                            }
                                        },
                                        onOfflineFallback = {
                                            // Offline graceful fallback so user never hits a dead end
                                            viewModel.unlockRevisionBonus()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Offline mode: Blueprint unlocked for your study session.")
                                            }
                                        }
                                    )
                                },
                                contentPadding = topTabContentPadding
                            )
                        }

                        // 10. Study Notes + Detail + Local PDF Viewer
                        composable(AppRoutes.NOTES) {
                            StudyNotesScreen(
                                uiState = uiState,
                                onOpenNote = { noteId -> navigateWithInterstitial { navController.navigate(AppRoutes.noteDetail(noteId)) } },
                                onOpenNotePdf = { noteId -> navigateWithInterstitial { navController.navigate(AppRoutes.pdfViewer(noteId)) } },
                                contentPadding = topTabContentPadding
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
                                onOpenPdf = { id -> navigateWithInterstitial { navController.navigate(AppRoutes.pdfViewer(id)) } },
                                onPracticeSubject = { subj -> launchPractice(subj) },
                                onBack = { popBackWithInterstitial() }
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
                                language = uiState.preferences.language,
                                onBack = { popBackWithInterstitial() }
                            )
                        }

                        // Library Hub (5th Bottom Tab)
                        composable(AppRoutes.LIBRARY) {
                            LibraryHubScreen(
                                uiState = uiState,
                                onOpenDistrictMap = { navigateWithInterstitial { navController.navigate(AppRoutes.DISTRICT_MAP) } },
                                onOpenBookmarks = { navigateWithInterstitial { navController.navigate(AppRoutes.BOOKMARKS) } },
                                onOpenHistory = { navigateWithInterstitial { navController.navigate(AppRoutes.HISTORY) } },
                                onOpenSettings = { navigateWithInterstitial { navController.navigate(AppRoutes.SETTINGS) } },
                                onOpenAbout = { navigateWithInterstitial { navController.navigate(AppRoutes.ABOUT) } },
                                contentPadding = topTabContentPadding
                            )
                        }

                        // Interactive 24-District Map of Jharkhand
                        composable(AppRoutes.DISTRICT_MAP) {
                            JharkhandDistrictMapScreen(
                                language = uiState.preferences.language,
                                adMobManager = adMobManager,
                                onLanguageChange = viewModel::setLanguage,
                                onPracticeDistrictsGk = { launchPractice(subjectId = SubjectId.DISTRICTS) },
                                onBack = { popBackWithInterstitial() }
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
                                onBack = { popBackWithInterstitial() }
                            )
                        }

                        // 12. Quiz History Screen
                        composable(AppRoutes.HISTORY) {
                            QuizHistoryScreen(
                                uiState = uiState,
                                onOpenAttemptReview = { attempt ->
                                    navigateWithInterstitial {
                                        viewModel.openAttemptForReview(attempt)
                                        navController.navigate(AppRoutes.REVIEW)
                                    }
                                },
                                onClearHistory = viewModel::clearHistory,
                                onStartDailyQuiz = { launchQuiz(QuizMode.DAILY_10) },
                                onBack = { popBackWithInterstitial() }
                            )
                        }

                        // 13. Settings Screen
                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                canRequestAds = adStatus.canRequestAds,
                                isPrivacyOptionsRequired = adStatus.privacyOptionsRequired,
                                onOpenPrivacyOptions = { cb ->
                                    if (activity != null) {
                                        adMobManager.showPrivacyOptionsForm(activity, cb)
                                    } else {
                                        cb("Privacy preferences saved locally.")
                                    }
                                },
                                onOpenBookmarks = { navigateWithInterstitial { navController.navigate(AppRoutes.BOOKMARKS) } },
                                onOpenHistory = { navigateWithInterstitial { navController.navigate(AppRoutes.HISTORY) } },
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
                                onResetProgress = viewModel::resetAllProgress,
                                onOpenAbout = { navigateWithInterstitial { navController.navigate(AppRoutes.ABOUT) } },
                                onBack = { popBackWithInterstitial() }
                            )
                        }

                        // 14. About App Screen
                        composable(AppRoutes.ABOUT) {
                            AboutAppScreen(
                                language = uiState.preferences.language,
                                totalQuestions = uiState.allQuestions.size,
                                totalNotes = uiState.studyNotes.size,
                                onBack = { popBackWithInterstitial() }
                            )
                        }
                        }
                    }
                }
            }

            if (isLoadingTestAd || adStatus.isLoadingRewardedAd) {
                Dialog(
                    onDismissRequest = {},
                    properties = DialogProperties(
                        dismissOnBackPress = false,
                        dismissOnClickOutside = false
                    )
                ) {
                    AppBlockSurface(
                        modifier = Modifier.testTag("rewarded_ad_loading_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 3.5.dp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = StringsProvider.pickInline(
                                    uiState.preferences.language,
                                    "विज्ञापन लोड हो रहा है...",
                                    "Loading Rewarded Ad..."
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = StringsProvider.pickInline(
                                    uiState.preferences.language,
                                    "विज्ञापन पूरा होते ही आपका टेस्ट शुरू हो जाएगा।",
                                    "Your test will start right after the ad finishes."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
