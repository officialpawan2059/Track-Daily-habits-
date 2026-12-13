package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateLogic
import com.example.data.AiCoachRepository
import com.example.data.AiHabitSuggestion
import com.example.data.AppLanguage
import com.example.data.DailyBarPoint
import com.example.data.Habit
import com.example.data.HabitLog
import com.example.data.HabitRepository
import com.example.data.HabitType
import com.example.data.HabitWeeklyComparison
import com.example.data.UserSettings
import com.example.data.WeekStatus
import com.example.data.WeeklyReport
import com.example.data.WeeklyReview
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(
        val settings: UserSettings,
        val logicalToday: String,
        val resetCountdown: String,
        val habits: List<Habit>,
        val todayLogsByHabit: Map<String, Int>,
        val selectedWeekOffset: Int,
        val weeklyReport: WeeklyReport,
        val savedWeeklyReview: WeeklyReview?
    ) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}

sealed interface AiSuggestionsUiState {
    data object Idle : AiSuggestionsUiState
    data object Loading : AiSuggestionsUiState
    data class Success(val suggestions: List<AiHabitSuggestion>) : AiSuggestionsUiState
    data class Error(val message: String) : AiSuggestionsUiState
}

sealed interface WeeklyAiUiState {
    data object Idle : WeeklyAiUiState
    data object Loading : WeeklyAiUiState
    data class Error(val message: String) : WeeklyAiUiState
}

class HabitPulseViewModel(
    private val repository: HabitRepository,
    private val aiRepository: AiCoachRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _selectedWeekOffset = MutableStateFlow(0)
    private val _aiSuggestionsState = MutableStateFlow<AiSuggestionsUiState>(AiSuggestionsUiState.Idle)
    val aiSuggestionsState: StateFlow<AiSuggestionsUiState> = _aiSuggestionsState.asStateFlow()

    private val _weeklyAiState = MutableStateFlow<WeeklyAiUiState>(WeeklyAiUiState.Idle)
    val weeklyAiState: StateFlow<WeeklyAiUiState> = _weeklyAiState.asStateFlow()

    private val _addedSuggestionTitles = MutableStateFlow<Set<String>>(emptySet())
    val addedSuggestionTitles: StateFlow<Set<String>> = _addedSuggestionTitles.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private sealed interface StreamState<out T> {
        data object Loading : StreamState<Nothing>
        data class Ready<T>(val data: T) : StreamState<T>
        data class Failed(val message: String) : StreamState<Nothing>
    }

    private fun <T> Flow<T>.asStreamState(label: String): Flow<StreamState<T>> =
        this.map<T, StreamState<T>> { StreamState.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(StreamState.Failed(rootError.localizedMessage ?: "Failed to load $label"))
            }

    private val queryStartDate: String = DateLogic.dateDaysAgo(
        DateLogic.currentLogicalDate(resetHour = 0),
        daysAgo = 35
    )

    private val settingsFlow = repository.observeSettings(currentUserId).asStreamState("settings")
    private val habitsFlow = repository.observeHabits(currentUserId).asStreamState("habits")
    private val logsFlow = repository.observeLogsFrom(currentUserId, queryStartDate).asStreamState("habit logs")
    private val reviewsFlow = repository.observeWeeklyReviews(currentUserId).asStreamState("weekly reviews")

    val uiState: StateFlow<DashboardUiState> = combine(
        settingsFlow,
        habitsFlow,
        logsFlow,
        reviewsFlow,
        combine(_nowMillis, _selectedWeekOffset) { now, offset -> now to offset }
    ) { settingsState, habitsState, logsState, reviewsState, timeAndOffset ->
        val firstError = listOf(settingsState, habitsState, logsState, reviewsState)
            .filterIsInstance<StreamState.Failed>()
            .firstOrNull()
        if (firstError != null) {
            return@combine DashboardUiState.Error(firstError.message)
        }
        if (settingsState !is StreamState.Ready ||
            habitsState !is StreamState.Ready ||
            logsState !is StreamState.Ready ||
            reviewsState !is StreamState.Ready
        ) {
            return@combine DashboardUiState.Loading
        }

        val (now, weekOffset) = timeAndOffset
        val settings = settingsState.data
        val resetHour = settings.resetHour.toInt().coerceIn(0, 4)
        val logicalToday = DateLogic.currentLogicalDate(resetHour, now)
        val resetCountdown = DateLogic.countdownToNextReset(resetHour, now)

        val habits = habitsState.data.filter { it.active }
        val logs = logsState.data
        val reviews = reviewsState.data

        val todayLogsByHabit = logs
            .filter { it.logicalDate == logicalToday }
            .associate { it.habitId to it.count.toInt() }

        val weeklyReport = computeWeeklyReport(
            habits = habits,
            logs = logs,
            logicalToday = logicalToday,
            weekOffset = weekOffset
        )

        val savedReview = reviews.firstOrNull { it.weekStart == weeklyReport.weekStart }

        DashboardUiState.Success(
            settings = settings,
            logicalToday = logicalToday,
            resetCountdown = resetCountdown,
            habits = habits,
            todayLogsByHabit = todayLogsByHabit,
            selectedWeekOffset = weekOffset,
            weeklyReport = weeklyReport,
            savedWeeklyReview = savedReview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState.Loading
    )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserInitialized(currentUserId)
            if (result.isFailure) {
                _bannerMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not initialize user habits."
            }
        }
        // Keep logical day & countdown fresh so midnight / 1 AM reset triggers automatically while open
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshClock() {
        _nowMillis.value = System.currentTimeMillis()
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun selectWeekOffset(offset: Int) {
        _selectedWeekOffset.value = offset.coerceIn(-4, 0)
        _weeklyAiState.value = WeeklyAiUiState.Idle
    }

    fun adjustHabitCount(habitId: String, logicalDate: String, delta: Int) {
        viewModelScope.launch {
            val res = repository.adjustLogCount(currentUserId, habitId, logicalDate, delta)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update log"
            }
        }
    }

    fun addHabit(
        title: String,
        type: HabitType,
        unit: String,
        dailyTarget: Int,
        category: String,
        nextSortOrder: Int
    ) {
        viewModelScope.launch {
            val res = repository.addHabit(
                userId = currentUserId,
                title = title,
                habitType = type,
                unit = unit,
                dailyTarget = dailyTarget,
                category = category,
                sortOrder = nextSortOrder
            )
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add habit"
            }
        }
    }

    fun updateHabit(
        habitId: String,
        title: String,
        type: HabitType,
        unit: String,
        dailyTarget: Int,
        category: String
    ) {
        viewModelScope.launch {
            val res = repository.updateHabit(
                userId = currentUserId,
                habitId = habitId,
                title = title,
                habitType = type,
                unit = unit,
                dailyTarget = dailyTarget,
                category = category
            )
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update habit"
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            val res = repository.deleteHabit(currentUserId, habitId)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete habit"
            }
        }
    }

    fun updateSettings(resetHour: Int, language: AppLanguage) {
        viewModelScope.launch {
            val res = repository.updateSettings(currentUserId, resetHour, language)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings"
            } else {
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun requestHabitSuggestions(
        userPrompt: String,
        existingHabits: List<Habit>,
        language: AppLanguage
    ) {
        if (userPrompt.isBlank()) return
        viewModelScope.launch {
            _aiSuggestionsState.value = AiSuggestionsUiState.Loading
            try {
                val suggestions = aiRepository.suggestHabits(
                    userPrompt = userPrompt,
                    existingHabitTitles = existingHabits.map { it.title },
                    language = language
                )
                if (suggestions.isEmpty()) {
                    _aiSuggestionsState.value = AiSuggestionsUiState.Error("Gemini returned no habit suggestions. Try describing your routine in more detail.")
                } else {
                    _aiSuggestionsState.value = AiSuggestionsUiState.Success(suggestions)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI suggestion request timed out", e)
                _aiSuggestionsState.value = AiSuggestionsUiState.Error("Gemini request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI suggestion request failed", e)
                _aiSuggestionsState.value = AiSuggestionsUiState.Error(
                    e.localizedMessage ?: "Unable to fetch Gemini suggestions."
                )
            }
        }
    }

    fun acceptSuggestion(suggestion: AiHabitSuggestion, nextSortOrder: Int) {
        viewModelScope.launch {
            val res = repository.addHabit(
                userId = currentUserId,
                title = suggestion.title,
                habitType = suggestion.habitType,
                unit = suggestion.unit,
                dailyTarget = suggestion.dailyTarget,
                category = suggestion.category,
                sortOrder = nextSortOrder
            )
            if (res.isSuccess) {
                _addedSuggestionTitles.value = _addedSuggestionTitles.value + suggestion.title
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add suggested habit"
            }
        }
    }

    fun generateWeeklyAiSummary(report: WeeklyReport, language: AppLanguage) {
        viewModelScope.launch {
            _weeklyAiState.value = WeeklyAiUiState.Loading
            try {
                val insight = aiRepository.generateWeeklySummary(report, language)
                val saveResult = repository.saveWeeklyReview(
                    userId = currentUserId,
                    weekStart = report.weekStart,
                    weekEnd = report.weekEnd,
                    status = report.overallStatus,
                    insight = insight
                )
                if (saveResult.isSuccess) {
                    _weeklyAiState.value = WeeklyAiUiState.Idle
                } else {
                    _weeklyAiState.value = WeeklyAiUiState.Error(
                        saveResult.exceptionOrNull()?.localizedMessage ?: "Could not save weekly review."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Weekly AI summary timed out", e)
                _weeklyAiState.value = WeeklyAiUiState.Error("Gemini weekly summary timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly AI summary failed", e)
                _weeklyAiState.value = WeeklyAiUiState.Error(
                    e.localizedMessage ?: "Failed to generate weekly summary."
                )
            }
        }
    }

    private fun computeWeeklyReport(
        habits: List<Habit>,
        logs: List<HabitLog>,
        logicalToday: String,
        weekOffset: Int
    ): WeeklyReport {
        val currentWindow = DateLogic.weekWindowForOffset(logicalToday, weekOffset)
        val prevWindow = DateLogic.weekWindowForOffset(logicalToday, weekOffset - 1)

        // Map (habitId, logicalDate) -> count
        val logMap = logs.associate { (it.habitId to it.logicalDate) to it.count.toInt() }

        val goodHabits = habits.filter { it.typeEnum() == HabitType.GOOD }
        val badHabits = habits.filter { it.typeEnum() == HabitType.BAD }

        // Only evaluate elapsed days up to logicalToday when viewing current week
        val activeDaysInWeek = currentWindow.days.filter { it <= logicalToday }.ifEmpty { currentWindow.days }
        val activeDayCount = activeDaysInWeek.size.coerceAtLeast(1)

        val dailyBars = currentWindow.days.map { day ->
            val goodMet = goodHabits.count { habit ->
                val count = logMap[habit.id to day] ?: 0
                count >= habit.dailyTarget.toInt().coerceAtLeast(1)
            }
            val badLogged = badHabits.sumOf { habit ->
                logMap[habit.id to day] ?: 0
            }
            val badOverLimit = badHabits.count { habit ->
                val count = logMap[habit.id to day] ?: 0
                count > habit.dailyTarget.toInt()
            }
            DailyBarPoint(
                logicalDate = day,
                dayLabel = DateLogic.dayShortLabel(day),
                goodMetCount = goodMet,
                goodTotalCount = goodHabits.size,
                badLoggedTotal = badLogged,
                badOverLimitCount = badOverLimit
            )
        }

        val comparisons = habits.map { habit ->
            val thisTotal = currentWindow.days.sumOf { day -> logMap[habit.id to day] ?: 0 }
            val prevTotal = prevWindow.days.sumOf { day -> logMap[habit.id to day] ?: 0 }
            val target = habit.dailyTarget.toInt()
            val daysOnTrack = if (habit.typeEnum() == HabitType.GOOD) {
                activeDaysInWeek.count { day -> (logMap[habit.id to day] ?: 0) >= target.coerceAtLeast(1) }
            } else {
                activeDaysInWeek.count { day -> (logMap[habit.id to day] ?: 0) <= target }
            }

            val isGreen = if (habit.typeEnum() == HabitType.GOOD) {
                val metAtLeastHalf = daysOnTrack * 2 >= activeDayCount
                if (prevTotal > 0) thisTotal >= prevTotal || metAtLeastHalf else thisTotal > 0
            } else {
                val withinWeeklyLimit = thisTotal <= target * activeDayCount
                if (prevTotal > 0) thisTotal <= prevTotal && withinWeeklyLimit else withinWeeklyLimit
            }

            val dayEntries = currentWindow.days.map { day ->
                DateLogic.dayShortLabel(day) to (logMap[habit.id to day] ?: 0)
            }

            HabitWeeklyComparison(
                habit = habit,
                thisWeekTotal = thisTotal,
                prevWeekTotal = prevTotal,
                daysOnTrack = daysOnTrack,
                delta = thisTotal - prevTotal,
                isGreenPerformance = isGreen,
                dayByDayEntries = dayEntries
            )
        }

        val goodHits = comparisons
            .filter { it.habit.typeEnum() == HabitType.GOOD }
            .sumOf { it.daysOnTrack }
        val goodPossible = (goodHabits.size * activeDayCount).coerceAtLeast(0)

        val badOnTrackDays = comparisons
            .filter { it.habit.typeEnum() == HabitType.BAD }
            .sumOf { it.daysOnTrack }
        val badPossible = (badHabits.size * activeDayCount).coerceAtLeast(0)

        val totalHits = goodHits + badOnTrackDays
        val totalPossible = goodPossible + badPossible
        val scorePercent = if (totalPossible > 0) ((totalHits * 100) / totalPossible).coerceIn(0, 100) else 100

        val badThisWeek = comparisons.filter { it.habit.typeEnum() == HabitType.BAD }.sumOf { it.thisWeekTotal }
        val badPrevWeek = comparisons.filter { it.habit.typeEnum() == HabitType.BAD }.sumOf { it.prevWeekTotal }

        val isGreenWeek = scorePercent >= 65 && (badThisWeek <= badPrevWeek || badThisWeek == 0)

        return WeeklyReport(
            weekStart = currentWindow.weekStart,
            weekEnd = currentWindow.weekEnd,
            weekRangeLabel = DateLogic.formatWeekRange(currentWindow.weekStart, currentWindow.weekEnd),
            isCompletedWeek = logicalToday > currentWindow.weekEnd,
            overallStatus = if (isGreenWeek) WeekStatus.GREEN else WeekStatus.RED,
            scorePercent = scorePercent,
            goodDaysHit = goodHits,
            goodDaysPossible = goodPossible,
            badTotalThisWeek = badThisWeek,
            badTotalPrevWeek = badPrevWeek,
            dailyBars = dailyBars,
            habitComparisons = comparisons
        )
    }

    private companion object {
        const val TAG = "HabitPulseVM"
    }
}
