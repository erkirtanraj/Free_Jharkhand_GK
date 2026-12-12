package com.example.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
    val endTimeMillis: Long = 0L,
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
    val searchQuery: String = "",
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
    private val clockProvider: () -> Long = { System.currentTimeMillis() }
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
            syncState = questionSyncManager.syncState.value,
            lastCompletedAttempt = _lastCompletedAttempt.value,
            activeReviewAttempt = _activeReviewAttempt.value
        )
    }.combine(_lastCompletedAttempt) { state, lastAttempt ->
        state.copy(lastCompletedAttempt = lastAttempt)
    }.combine(_activeReviewAttempt) { state, reviewAttempt ->
        state.copy(activeReviewAttempt = reviewAttempt)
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
            searchQuery = currentPractice.searchQuery,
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

    fun reportQuestion(questionId: String, reason: String, note: String = "") {
        viewModelScope.launch {
            userProgressRepository.saveQuestionReport(questionId, reason, note)
        }
    }

    // --- Practice Mode (supports Subject, Difficulty, Excel Section, Exam Type, Date, Search & Random Mode) ---

    fun startPractice(
        subjectId: SubjectId? = null,
        difficulty: Difficulty? = null,
        section: QuestionSection? = null,
        examType: String? = null,
        questionDate: String? = null,
        searchQuery: String = "",
        randomOrder: Boolean = false
    ) {
        val all = _questions.value
        val normalizedQuery = searchQuery.trim().lowercase()
        val filtered = all.filter { q ->
            (subjectId == null || q.subjectId == subjectId) &&
                (difficulty == null || q.difficultyLevel == difficulty) &&
                (section == null || q.sectionType == section) &&
                (examType == null || q.examType.equals(examType, ignoreCase = true) ||
                    q.examCategory.equals(examType, ignoreCase = true)) &&
                (questionDate == null || q.questionDate == questionDate) &&
                (normalizedQuery.isEmpty() || matchesSearchQuery(q, normalizedQuery))
        }
        val ordered = if (randomOrder) filtered.shuffled() else filtered
        _practiceState.value = PracticeSessionState(
            selectedSubject = subjectId,
            selectedDifficulty = difficulty,
            selectedSection = section,
            selectedExamType = examType,
            selectedDate = questionDate,
            searchQuery = searchQuery,
            isRandomOrder = randomOrder,
            questions = ordered,
            currentIndex = 0,
            revealedAnswers = emptyMap()
        )
    }

    fun updatePracticeSearchQuery(query: String) {
        val current = _practiceState.value
        startPractice(
            subjectId = current.selectedSubject,
            difficulty = current.selectedDifficulty,
            section = current.selectedSection,
            examType = current.selectedExamType,
            questionDate = current.selectedDate,
            searchQuery = query,
            randomOrder = current.isRandomOrder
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
            searchQuery = current.searchQuery,
            randomOrder = true
        )
    }

    private fun matchesSearchQuery(q: Question, query: String): Boolean {
        return q.questionEn.lowercase().contains(query) ||
            q.questionHi.lowercase().contains(query) ||
            q.topic.lowercase().contains(query) ||
            q.subject.lowercase().contains(query) ||
            q.examCategory.lowercase().contains(query) ||
            (q.examType?.lowercase()?.contains(query) == true) ||
            (q.examName?.lowercase()?.contains(query) == true) ||
            q.id.lowercase().contains(query)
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

    fun hasQuestionsForQuiz(
        mode: QuizMode,
        subjectFilter: SubjectId? = null,
        customQuestionIds: List<String>? = null
    ): Boolean {
        val all = _questions.value
        val selected = when {
            !customQuestionIds.isNullOrEmpty() -> {
                val idSet = customQuestionIds.toSet()
                all.filter { it.id in idSet }
            }
            else -> QuizEngine.selectQuestions(
                pool = all,
                mode = mode,
                subjectFilter = subjectFilter
            )
        }
        return selected.isNotEmpty()
    }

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

        val endTimeMs = clockProvider() + (durationSec * 1_000L)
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
            endTimeMillis = endTimeMs,
            negativeMarkingEnabled = negEnabled,
            isFinished = false
        )
        startQuizTimer()
        return true
    }

    /**
     * Reconciles active quiz remaining time against real clock after backgrounding/resume
     * and auto-submits immediately if the exam deadline elapsed while backgrounded.
     */
    fun syncQuizTimerWithClock() {
        val current = _activeQuiz.value ?: return
        if (current.isFinished || current.endTimeMillis <= 0L) return
        val remainingMs = current.endTimeMillis - clockProvider()
        val remainingSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
        if (remainingSec <= 0) {
            _activeQuiz.update { it?.copy(remainingSeconds = 0) }
            submitActiveQuiz()
        } else if (remainingSec != current.remainingSeconds) {
            _activeQuiz.update { it?.copy(remainingSeconds = remainingSec) }
        }
    }

    private fun startQuizTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val current = _activeQuiz.value ?: break
                if (current.isFinished) break
                val remainingMs = current.endTimeMillis - clockProvider()
                val remainingSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                if (remainingSec <= 0) {
                    _activeQuiz.update { it?.copy(remainingSeconds = 0) }
                    submitActiveQuiz()
                    break
                } else if (remainingSec != current.remainingSeconds) {
                    _activeQuiz.update { it?.copy(remainingSeconds = remainingSec) }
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
        _activeQuiz.value = null
    }

    fun submitActiveQuiz(): QuizAttempt? {
        timerJob?.cancel()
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
    }

    class Factory(
        private val questionRepository: QuestionRepository,
        private val studyRepository: StudyRepository,
        private val userProgressRepository: UserProgressRepository,
        private val questionSyncManager: QuestionSyncManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(
                questionRepository = questionRepository,
                studyRepository = studyRepository,
                userProgressRepository = userProgressRepository,
                questionSyncManager = questionSyncManager
            ) as T
        }
    }
}
