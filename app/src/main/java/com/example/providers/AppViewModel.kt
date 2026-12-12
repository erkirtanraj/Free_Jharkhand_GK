package com.example.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMobManager
import com.example.ads.AdStatusState
import com.example.core.DateUtils
import com.example.data.repository.QuestionRepository
import com.example.data.repository.StudyRepository
import com.example.data.repository.UserProgressRepository
import com.example.data.sync.QuestionSyncManager
import com.example.data.sync.SyncCheckResult
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.models.AppPreferences
import com.example.models.AppThemeMode
import com.example.models.Difficulty
import com.example.models.ExamTypeCatalog
import com.example.models.Question
import com.example.models.QuestionSection
import com.example.models.QuestionSyncState
import com.example.models.QuizAttempt
import com.example.models.QuizMode
import com.example.models.StudyNote
import com.example.models.SubjectId
import com.example.models.SubjectMeta
import com.example.models.UserProgressSnapshot
import com.example.services.QuizEngine
import com.example.services.SubjectCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveQuizState(
    val mode: QuizMode = QuizMode.DAILY_10,
    val titleEn: String = "",
    val titleHi: String = "",
    val subjectKey: String? = null,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val markedForReview: Set<String> = emptySet(),
    val totalDurationSeconds: Int = 600,
    val remainingSeconds: Int = 600,
    val negativeMarkingEnabled: Boolean = true,
    val isFinished: Boolean = false
) {
    val currentQuestion: Question? get() = questions.getOrNull(currentIndex)
    val answeredCount: Int get() = selectedAnswers.size
    val elapsedSeconds: Int get() = (totalDurationSeconds - remainingSeconds).coerceAtLeast(1)
}

data class PracticeSessionState(
    val selectedSubject: SubjectId? = null,
    val selectedDifficulty: Difficulty? = null,
    val selectedSection: QuestionSection? = null,
    val selectedExamType: String? = null,
    val selectedDate: String? = null,
    val isRandomOrder: Boolean = false,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val revealedAnswers: Map<String, Int> = emptyMap()
) {
    val currentQuestion: Question? get() = questions.getOrNull(currentIndex)
}

data class MainUiState(
    val isLoading: Boolean = true,
    val allQuestions: List<Question> = emptyList(),
    val subjects: List<SubjectMeta> = emptyList(),
    val studyNotes: List<StudyNote> = emptyList(),
    val progress: UserProgressSnapshot = UserProgressSnapshot(),
    val preferences: AppPreferences = AppPreferences(),
    val adStatus: AdStatusState = AdStatusState(),
    val syncState: QuestionSyncState = QuestionSyncState(),
    val lastCompletedAttempt: QuizAttempt? = null,
    val activeReviewAttempt: QuizAttempt? = null
) {
    val totalSolved: Int
        get() = progress.correctQuestionIds.size + progress.wrongQuestionIds.size

    val overallAccuracyPercent: Int
        get() = if (totalSolved == 0) 0 else ((progress.correctQuestionIds.size * 100.0) / totalSolved).toInt()

    val isDailyQuizDoneToday: Boolean
        get() = progress.dailyQuizCompletedDateKey == DateUtils.todayKey()

    val sectionCounts: Map<QuestionSection, Int>
        get() = QuestionSection.entries.associateWith { sec ->
            allQuestions.count { it.sectionType == sec }
        }

    val examTypeCounts: Map<String, Int>
        get() = ExamTypeCatalog.supportedExamTypes.associateWith { exam ->
            allQuestions.count { q ->
                q.examType.equals(exam, ignoreCase = true) ||
                    q.examCategory.equals(exam, ignoreCase = true)
            }
        }

    fun questionById(id: String): Question? = allQuestions.firstOrNull { it.id == id }
}

class AppViewModel(
    private val questionRepository: QuestionRepository,
    private val studyRepository: StudyRepository,
    private val userProgressRepository: UserProgressRepository,
    private val questionSyncManager: QuestionSyncManager,
    val adMobManager: AdMobManager
) : ViewModel() {

    private val _questions = MutableStateFlow<List<Question>>(emptyList())
    private val _studyNotes = MutableStateFlow<List<StudyNote>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _lastCompletedAttempt = MutableStateFlow<QuizAttempt?>(null)
    private val _activeReviewAttempt = MutableStateFlow<QuizAttempt?>(null)

    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()

    private val _practiceState = MutableStateFlow(PracticeSessionState())
    val practiceState: StateFlow<PracticeSessionState> = _practiceState.asStateFlow()

    private var timerJob: Job? = null

    val uiState: StateFlow<MainUiState> = combine(
        _isLoading,
        _questions,
        _studyNotes,
        userProgressRepository.progressFlow,
        userProgressRepository.preferencesFlow
    ) { loading, questions, notes, progress, prefs ->
        val counts = questions.groupingBy { it.subjectId }.eachCount()
        val mastered = questions
            .filter { it.id in progress.correctQuestionIds }
            .groupingBy { it.subjectId }
            .eachCount()

        MainUiState(
            isLoading = loading,
            allQuestions = questions,
            subjects = SubjectCatalog.allSubjects(counts, mastered),
            studyNotes = notes,
            progress = progress,
            preferences = prefs,
            adStatus = adMobManager.status.value,
            syncState = questionSyncManager.syncState.value,
            lastCompletedAttempt = _lastCompletedAttempt.value,
            activeReviewAttempt = _activeReviewAttempt.value
        )
    }.combine(_lastCompletedAttempt) { state, lastAttempt ->
        state.copy(lastCompletedAttempt = lastAttempt)
    }.combine(_activeReviewAttempt) { state, reviewAttempt ->
        state.copy(activeReviewAttempt = reviewAttempt)
    }.combine(adMobManager.status) { state, adStatus ->
        state.copy(adStatus = adStatus)
    }.combine(questionSyncManager.syncState) { state, syncState ->
        state.copy(syncState = syncState)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        loadOfflineData()
    }

    private fun loadOfflineData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val loadedQuestions = runCatching { questionRepository.getAllQuestions() }
                    .getOrDefault(emptyList())
                val loadedNotes = runCatching { studyRepository.getAllStudyNotes() }
                    .getOrDefault(emptyList())
                _questions.value = loadedQuestions
                _studyNotes.value = loadedNotes
                _practiceState.value = PracticeSessionState(questions = loadedQuestions)
            } finally {
                _isLoading.value = false
            }

            // Background version check when internet & Firebase Hosting URL are configured
            runCatching {
                val syncResult = questionSyncManager.syncIfNeeded(force = false)
                if (syncResult is SyncCheckResult.Updated) {
                    refreshQuestionsFromRepository()
                }
            }
        }
    }

    private suspend fun refreshQuestionsFromRepository() {
        val reloaded = questionRepository.reloadQuestions()
        _questions.value = reloaded
        val currentPractice = _practiceState.value
        startPractice(
            subjectId = currentPractice.selectedSubject,
            difficulty = currentPractice.selectedDifficulty,
            section = currentPractice.selectedSection,
            examType = currentPractice.selectedExamType,
            questionDate = currentPractice.selectedDate,
            randomOrder = currentPractice.isRandomOrder
        )
    }

    fun syncQuestionBankNow(force: Boolean = true, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            when (val res = questionSyncManager.syncIfNeeded(force = force)) {
                is SyncCheckResult.Updated -> {
                    refreshQuestionsFromRepository()
                    onResult("Synced v${res.newVersion}: ${res.questionCount} active questions ready offline!")
                }
                is SyncCheckResult.UpToDate -> {
                    onResult("Already up to date (v${res.currentVersion}).")
                }
                is SyncCheckResult.SkippedOfflineOrUnconfigured -> {
                    onResult(res.reason)
                }
                is SyncCheckResult.Failed -> {
                    onResult("Sync failed: ${res.errorMessage}. Using offline cache.")
                }
            }
        }
    }

    fun updateRemoteSyncUrl(url: String): Boolean = questionSyncManager.setRemoteBaseUrl(url)

    fun importSpreadsheetCsv(
        csvText: String,
        sourceLabel: String = "Imported CSV",
        onResult: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = questionSyncManager.importCsvSpreadsheet(csvText, sourceLabel)) {
                is SyncCheckResult.Updated -> {
                    refreshQuestionsFromRepository()
                    onResult("Loaded ${res.questionCount} active questions from spreadsheet (v${res.newVersion})!")
                }
                is SyncCheckResult.Failed -> {
                    onResult("Import failed: ${res.errorMessage}")
                }
                else -> onResult("Spreadsheet processed.")
            }
        }
    }

    // --- Preferences ---

    fun completeOnboarding() {
        viewModelScope.launch { userProgressRepository.setOnboardingCompleted(true) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { userProgressRepository.setLanguage(language) }
    }

    fun setThemeMode(themeMode: AppThemeMode) {
        viewModelScope.launch { userProgressRepository.setThemeMode(themeMode) }
    }

    fun setNegativeMarkingEnabled(enabled: Boolean) {
        viewModelScope.launch { userProgressRepository.setNegativeMarkingEnabled(enabled) }
    }

    fun toggleBookmark(questionId: String) {
        viewModelScope.launch { userProgressRepository.toggleBookmark(questionId) }
    }

    fun clearHistory() {
        viewModelScope.launch { userProgressRepository.clearQuizHistory() }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            userProgressRepository.resetAllProgress()
            _lastCompletedAttempt.value = null
            _activeReviewAttempt.value = null
        }
    }

    fun unlockRevisionBonus() {
        viewModelScope.launch { userProgressRepository.setUnlockedRevisionBonus(true) }
    }

    // --- Practice Mode (supports Subject, Difficulty, Excel Section, Exam Type, Date & Random Mode) ---

    fun startPractice(
        subjectId: SubjectId? = null,
        difficulty: Difficulty? = null,
        section: QuestionSection? = null,
        examType: String? = null,
        questionDate: String? = null,
        randomOrder: Boolean = false
    ) {
        val all = _questions.value
        val filtered = all.filter { q ->
            (subjectId == null || q.subjectId == subjectId) &&
                (difficulty == null || q.difficultyLevel == difficulty) &&
                (section == null || q.sectionType == section) &&
                (examType == null || q.examType.equals(examType, ignoreCase = true) ||
                    q.examCategory.equals(examType, ignoreCase = true)) &&
                (questionDate == null || q.questionDate == questionDate)
        }
        val ordered = if (randomOrder) filtered.shuffled() else filtered
        _practiceState.value = PracticeSessionState(
            selectedSubject = subjectId,
            selectedDifficulty = difficulty,
            selectedSection = section,
            selectedExamType = examType,
            selectedDate = questionDate,
            isRandomOrder = randomOrder,
            questions = ordered,
            currentIndex = 0,
            revealedAnswers = emptyMap()
        )
    }

    fun shufflePracticeQuestions() {
        val current = _practiceState.value
        startPractice(
            subjectId = current.selectedSubject,
            difficulty = current.selectedDifficulty,
            section = current.selectedSection,
            examType = current.selectedExamType,
            questionDate = current.selectedDate,
            randomOrder = true
        )
    }

    fun selectPracticeOption(question: Question, optionIndex: Int) {
        val current = _practiceState.value
        if (current.revealedAnswers.containsKey(question.id)) return
        _practiceState.update {
            it.copy(revealedAnswers = it.revealedAnswers + (question.id to optionIndex))
        }
        val isCorrect = optionIndex == question.correctIndex
        viewModelScope.launch {
            userProgressRepository.recordPracticeAnswer(question.id, isCorrect)
        }
    }

    fun goToPracticeIndex(index: Int) {
        _practiceState.update { state ->
            val safe = index.coerceIn(0, (state.questions.size - 1).coerceAtLeast(0))
            state.copy(currentIndex = safe)
        }
    }

    // --- Timed Quiz & Mock Test Engine ---

    fun startQuiz(
        mode: QuizMode,
        subjectFilter: SubjectId? = null,
        customQuestionIds: List<String>? = null,
        customTitleEn: String? = null,
        customTitleHi: String? = null
    ): Boolean {
        val all = _questions.value
        val selectedQuestions = when {
            !customQuestionIds.isNullOrEmpty() -> {
                val idSet = customQuestionIds.toSet()
                all.filter { it.id in idSet }.shuffled()
            }
            else -> QuizEngine.selectQuestions(
                pool = all,
                mode = mode,
                subjectFilter = subjectFilter
            )
        }
        if (selectedQuestions.isEmpty()) return false

        val subjectMeta = subjectFilter?.let { sid ->
            SubjectCatalog.allSubjects().firstOrNull { it.id == sid }
        }
        val titleEn = customTitleEn
            ?: subjectMeta?.let { "${it.titleEn} Quiz" }
            ?: StringsProvider.modeTitle(mode, AppLanguage.ENGLISH)
        val titleHi = customTitleHi
            ?: subjectMeta?.let { "${it.titleHi} क्विज़" }
            ?: StringsProvider.modeTitle(mode, AppLanguage.HINDI)

        val durationSec = if (mode == QuizMode.SUBJECT_QUIZ || mode == QuizMode.BOOKMARK_QUIZ) {
            (selectedQuestions.size * 60).coerceAtLeast(300)
        } else {
            mode.durationMinutes * 60
        }

        val negEnabled = uiState.value.preferences.negativeMarkingEnabled && mode != QuizMode.BOOKMARK_QUIZ

        adMobManager.setActiveTestRunning(true)
        _activeQuiz.value = ActiveQuizState(
            mode = mode,
            titleEn = titleEn,
            titleHi = titleHi,
            subjectKey = subjectFilter?.key,
            questions = selectedQuestions,
            currentIndex = 0,
            selectedAnswers = emptyMap(),
            markedForReview = emptySet(),
            totalDurationSeconds = durationSec,
            remainingSeconds = durationSec,
            negativeMarkingEnabled = negEnabled,
            isFinished = false
        )
        startQuizTimer()
        return true
    }

    private fun startQuizTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _activeQuiz.value ?: break
                if (current.isFinished) break
                if (current.remainingSeconds <= 1) {
                    submitActiveQuiz()
                    break
                } else {
                    _activeQuiz.update { it?.copy(remainingSeconds = it.remainingSeconds - 1) }
                }
            }
        }
    }

    fun selectQuizOption(questionId: String, optionIndex: Int) {
        _activeQuiz.update { state ->
            state?.copy(selectedAnswers = state.selectedAnswers + (questionId to optionIndex))
        }
    }

    fun clearQuizOption(questionId: String) {
        _activeQuiz.update { state ->
            state?.copy(selectedAnswers = state.selectedAnswers - questionId)
        }
    }

    fun toggleMarkForReview(questionId: String) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val next = if (questionId in state.markedForReview) {
                state.markedForReview - questionId
            } else {
                state.markedForReview + questionId
            }
            state.copy(markedForReview = next)
        }
    }

    fun goToQuizIndex(index: Int) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val safe = index.coerceIn(0, (state.questions.size - 1).coerceAtLeast(0))
            state.copy(currentIndex = safe)
        }
    }

    fun abortActiveQuiz() {
        timerJob?.cancel()
        adMobManager.setActiveTestRunning(false)
        _activeQuiz.value = null
    }

    fun submitActiveQuiz(): QuizAttempt? {
        timerJob?.cancel()
        adMobManager.setActiveTestRunning(false)
        val state = _activeQuiz.value ?: return null
        if (state.isFinished) return _lastCompletedAttempt.value

        val attempt = QuizEngine.evaluateAttempt(
            mode = state.mode,
            titleEn = state.titleEn,
            titleHi = state.titleHi,
            subjectKey = state.subjectKey,
            questions = state.questions,
            selectedAnswers = state.selectedAnswers,
            markedForReview = state.markedForReview,
            negativeMarkingEnabled = state.negativeMarkingEnabled,
            timeTakenSeconds = state.elapsedSeconds
        )
        _activeQuiz.value = state.copy(isFinished = true)
        _lastCompletedAttempt.value = attempt
        _activeReviewAttempt.value = attempt

        viewModelScope.launch {
            userProgressRepository.saveQuizAttempt(
                attempt = attempt,
                isDailyQuiz = state.mode == QuizMode.DAILY_10
            )
        }
        return attempt
    }

    fun openAttemptForReview(attempt: QuizAttempt) {
        _activeReviewAttempt.value = attempt
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        adMobManager.setActiveTestRunning(false)
    }

    class Factory(
        private val questionRepository: QuestionRepository,
        private val studyRepository: StudyRepository,
        private val userProgressRepository: UserProgressRepository,
        private val questionSyncManager: QuestionSyncManager,
        private val adMobManager: AdMobManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(
                questionRepository = questionRepository,
                studyRepository = studyRepository,
                userProgressRepository = userProgressRepository,
                questionSyncManager = questionSyncManager,
                adMobManager = adMobManager
            ) as T
        }
    }
}
