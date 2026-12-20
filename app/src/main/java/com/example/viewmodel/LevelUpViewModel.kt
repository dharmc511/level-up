package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyHabit
import com.example.data.DailyHistory
import com.example.data.DateUtils
import com.example.data.GrowthCategory
import com.example.data.JournalEntry
import com.example.data.LevelUpRepository
import com.example.data.MissionTask
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppTab(val label: String) {
    Dashboard("Dashboard"),
    Tasks("Missions"),
    Habits("Habits"),
    Progress("Progress"),
    Journal("Journal")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CategoryStat(
    val category: GrowthCategory,
    val completed: Int,
    val total: Int
) {
    val percent: Int get() = if (total > 0) ((completed.toFloat() / total) * 100f).roundToInt() else 0
    val fraction: Float get() = if (total > 0) completed.toFloat() / total else 0f
}

data class LevelUpSnapshot(
    val todayDate: String,
    val profile: UserProfile?,
    val tasks: List<MissionTask>,
    val habits: List<DailyHabit>,
    val history: List<DailyHistory>
) {
    val completedCount: Int get() = tasks.count { it.done }
    val totalCount: Int get() = tasks.size
    val dailyScore: Int get() = if (totalCount > 0) ((completedCount.toFloat() / totalCount) * 100f).roundToInt() else 0
    val earnedTodayXp: Long get() = tasks.filter { it.done }.sumOf { it.xp }
    val totalXp: Long get() = profile?.totalXp ?: 0L
    val level: Int get() = (totalXp / 200L).toInt() + 1
    val levelProgress: Int get() = (totalXp % 200L).toInt()
    val streak: Int get() = DateUtils.computeStreak(todayDate, dailyScore, totalCount, history)
    val habitsDoneToday: Int get() = habits.count { it.isDoneOn(todayDate) }
    val categoryStats: List<CategoryStat>
        get() = GrowthCategory.entries.map { cat ->
            val list = tasks.filter { it.category.equals(cat.displayName, ignoreCase = true) }
            CategoryStat(cat, list.count { it.done }, list.size)
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LevelUpViewModel(
    private val repository: LevelUpRepository,
    private val currentUserId: String,
    private val userDisplayName: String
) : ViewModel() {

    private val _todayDate = MutableStateFlow(DateUtils.todayIso())
    val todayDate: StateFlow<String> = _todayDate.asStateFlow()

    private val _journalDate = MutableStateFlow(DateUtils.todayIso())
    val journalDate: StateFlow<String> = _journalDate.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.Dashboard)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _showTaskDialog = MutableStateFlow(false)
    val showTaskDialog: StateFlow<Boolean> = _showTaskDialog.asStateFlow()

    private val _editingTask = MutableStateFlow<MissionTask?>(null)
    val editingTask: StateFlow<MissionTask?> = _editingTask.asStateFlow()

    private val _showHabitDialog = MutableStateFlow(false)
    val showHabitDialog: StateFlow<Boolean> = _showHabitDialog.asStateFlow()

    private val _isSavingJournal = MutableStateFlow(false)
    val isSavingJournal: StateFlow<Boolean> = _isSavingJournal.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    val uiState: StateFlow<UiState<LevelUpSnapshot>> = _todayDate
        .flatMapLatest { today ->
            combine(
                repository.observeProfile(currentUserId),
                repository.observeTasksForDate(currentUserId, today),
                repository.observeHabits(currentUserId),
                repository.observeHistory(currentUserId)
            ) { profile, tasks, habits, history ->
                LevelUpSnapshot(
                    todayDate = today,
                    profile = profile,
                    tasks = tasks,
                    habits = habits,
                    history = history
                )
            }
        }
        .toUiStateFlow("Failed to load your growth data")

    val journalState: StateFlow<UiState<JournalEntry?>> = _journalDate
        .flatMapLatest { date ->
            repository.observeJournalForDate(currentUserId, date)
        }
        .toUiStateFlow("Failed to load reflection")

    init {
        initializeToday()
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun refreshTodayIfChanged() {
        val now = DateUtils.todayIso()
        if (now != _todayDate.value) {
            _todayDate.value = now
            _journalDate.value = now
            initializeToday()
        }
    }

    fun retryInitialize() {
        initializeToday()
    }

    private fun initializeToday() {
        viewModelScope.launch {
            val result = repository.ensureInitializedForToday(
                userId = currentUserId,
                displayName = userDisplayName,
                todayDate = _todayDate.value
            )
            result.onFailure {
                _toastEvents.tryEmit("Sync issue: ${it.localizedMessage ?: "Please try again."}")
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectFilter(filter: String) {
        _selectedCategoryFilter.value = filter
    }

    fun shiftJournalDate(deltaDays: Int) {
        val next = DateUtils.addDays(_journalDate.value, deltaDays)
        // Allow browsing past entries up to today
        if (next <= _todayDate.value) {
            _journalDate.value = next
        }
    }

    fun resetJournalToToday() {
        _journalDate.value = _todayDate.value
    }

    // --- Dialogs ---

    fun openAddTaskDialog() {
        _editingTask.value = null
        _showTaskDialog.value = true
    }

    fun openEditTaskDialog(task: MissionTask) {
        _editingTask.value = task
        _showTaskDialog.value = true
    }

    fun dismissTaskDialog() {
        _showTaskDialog.value = false
        _editingTask.value = null
    }

    fun openAddHabitDialog() {
        _showHabitDialog.value = true
    }

    fun dismissHabitDialog() {
        _showHabitDialog.value = false
    }

    // --- Mutations ---

    fun saveTask(title: String, category: String, xp: Long) {
        val editing = _editingTask.value
        val today = _todayDate.value
        viewModelScope.launch {
            val result = if (editing != null) {
                repository.updateTask(currentUserId, editing.id, title, category, xp)
            } else {
                repository.addTask(currentUserId, today, title, category, xp)
            }
            result.onSuccess {
                dismissTaskDialog()
                _toastEvents.tryEmit(if (editing != null) "Mission updated" else "New mission added")
            }.onFailure {
                _toastEvents.tryEmit("Could not save mission: ${it.localizedMessage ?: "error"}")
            }
        }
    }

    fun toggleTask(task: MissionTask) {
        val snapshot = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.toggleTask(
                userId = currentUserId,
                task = task,
                currentTotalXp = snapshot.totalXp,
                allTodayTasks = snapshot.tasks
            )
            result.onSuccess {
                if (!task.done) {
                    _toastEvents.tryEmit("+${task.xp} XP earned!")
                } else {
                    _toastEvents.tryEmit("Mission unchecked")
                }
            }.onFailure {
                _toastEvents.tryEmit("Could not update mission")
            }
        }
    }

    fun deleteTask(task: MissionTask) {
        val snapshot = (uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val result = repository.deleteTask(currentUserId, task, snapshot.totalXp)
            result.onSuccess {
                _toastEvents.tryEmit("Mission deleted")
            }.onFailure {
                _toastEvents.tryEmit("Could not delete mission")
            }
        }
    }

    fun addHabit(name: String, category: String) {
        viewModelScope.launch {
            val result = repository.addHabit(currentUserId, name, category)
            result.onSuccess {
                dismissHabitDialog()
                _toastEvents.tryEmit("Habit added")
            }.onFailure {
                _toastEvents.tryEmit("Could not add habit")
            }
        }
    }

    fun toggleHabit(habit: DailyHabit) {
        val today = _todayDate.value
        val wasDone = habit.isDoneOn(today)
        viewModelScope.launch {
            val result = repository.toggleHabit(currentUserId, habit, today)
            result.onSuccess {
                _toastEvents.tryEmit(if (!wasDone) "Habit checked off!" else "Habit unchecked")
            }.onFailure {
                _toastEvents.tryEmit("Could not update habit")
            }
        }
    }

    fun deleteHabit(habit: DailyHabit) {
        viewModelScope.launch {
            val result = repository.deleteHabit(currentUserId, habit.id)
            result.onSuccess {
                _toastEvents.tryEmit("Habit removed")
            }.onFailure {
                _toastEvents.tryEmit("Could not remove habit")
            }
        }
    }

    fun saveJournal(achieved: String, improve: String, tomorrow: String) {
        val date = _journalDate.value
        viewModelScope.launch {
            _isSavingJournal.value = true
            val result = repository.saveJournal(currentUserId, date, achieved, improve, tomorrow)
            _isSavingJournal.value = false
            result.onSuccess {
                _toastEvents.tryEmit("Reflection saved")
            }.onFailure {
                _toastEvents.tryEmit("Could not save reflection")
            }
        }
    }

    private companion object {
        const val TAG = "LevelUpVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
