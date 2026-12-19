package com.winnr.app.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.winnr.app.core.database.dao.PresetDao
import com.winnr.app.core.datastore.SettingsRepository
import com.winnr.app.domain.model.RankLadder
import com.winnr.app.domain.repository.AchievementRepository
import com.winnr.app.domain.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

private data class LocalUi(
    val selectedHabitId: Long? = null,
    val pledgeDuration: com.winnr.app.domain.repository.PledgeDuration = com.winnr.app.domain.repository.PledgeDuration.DAILY_24,
    val editor: EditorState? = null,
    val slipHabitId: Long? = null,
    val reviewHabitId: Long? = null,
    val rankUnlock: RankUnlockUi? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val habits: HabitRepository,
    private val achievements: AchievementRepository,
    private val settings: SettingsRepository,
    presetDao: PresetDao,
) : ViewModel() {

    private val local = MutableStateFlow(LocalUi())

    private val _events = MutableSharedFlow<DashboardEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<DashboardEvent> = _events.asSharedFlow()

    /** Ticks on the system second boundary so the live counters never drift. */
    val now: StateFlow<Instant> = flow {
        while (true) {
            emit(Instant.now())
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Instant.now())

    val uiState: StateFlow<DashboardUiState> = combine(
        habits.observeSummaries(),
        presetDao.observePresets(),
        settings.settings,
        local,
    ) { list, presets, prefs, ui ->
        DashboardUiState(
            loading = false,
            habits = list,
            presets = presets,
            layoutGrid = prefs.cardLayoutGrid,
            focusMode = prefs.focusMode,
            selectedHabitId = ui.selectedHabitId,
            pledgeDuration = ui.pledgeDuration,
            editor = ui.editor,
            slipHabitId = ui.slipHabitId,
            reviewHabitId = ui.reviewHabitId,
            rankUnlock = ui.rankUnlock,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    init {
        viewModelScope.launch { maintenanceLoop() }
    }

    private suspend fun maintenanceLoop() {
        val lastRank = HashMap<Long, Int>()
        while (true) {
            runCatching {
                val now = Instant.now()
                val result = habits.runMaintenance(now)
                result.shieldsAwardedFor.forEach {
                    _events.emit(DashboardEvent.Message("Streak Shield earned for ${it.name}"))
                }
                for (habit in habits.activeHabits()) {
                    val days = Duration.between(habit.streakStart, now).toDays()
                    val index = RankLadder.rankForDays(days).index
                    val previous = lastRank.put(habit.id, index)
                    if (previous != null && index > previous) {
                        val rank = RankLadder.ranks[index]
                        local.update { it.copy(rankUnlock = RankUnlockUi(habit.name, rank)) }
                        _events.emit(DashboardEvent.RankUnlocked(habit.name, rank))
                    }
                }
                achievements.evaluate(now).forEach { _events.emit(DashboardEvent.Message("Badge unlocked: ${it.title}")) }
            }
            delay(30_000L)
        }
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.ToggleLayout -> viewModelScope.launch { settings.update { it.copy(cardLayoutGrid = !it.cardLayoutGrid) } }
            DashboardAction.ToggleFocusMode -> viewModelScope.launch {
                val turningOn = !uiState.value.focusMode
                settings.update { it.copy(focusMode = turningOn) }
                habits.setFocus(if (turningOn) uiState.value.selected?.habit?.id else null)
            }
            is DashboardAction.SelectHabit -> local.update { it.copy(selectedHabitId = action.id) }
            is DashboardAction.CycleTimer -> viewModelScope.launch {
                uiState.value.habits.firstOrNull { it.habit.id == action.id }?.let { habits.cycleTimerMode(it.habit) }
            }
            is DashboardAction.SetPledgeDuration -> local.update { it.copy(pledgeDuration = action.duration) }
            is DashboardAction.CommitPledge -> viewModelScope.launch {
                habits.makePledge(action.habitId, local.value.pledgeDuration)
                _events.emit(DashboardEvent.PledgeCommitted)
                runCatching { achievements.evaluate() }.getOrNull()?.forEach {
                    _events.emit(DashboardEvent.Message("Badge unlocked: ${it.title}"))
                }
            }
            is DashboardAction.OpenEditor -> local.update { it.copy(editor = EditorState(action.habitId, action.presetKey)) }
            DashboardAction.DismissEditor -> local.update { it.copy(editor = null) }
            is DashboardAction.SaveHabit -> viewModelScope.launch {
                val id = if (action.draft.id == null) habits.createHabit(action.draft) else {
                    habits.updateHabit(action.draft); action.draft.id
                }
                local.update { it.copy(editor = null, selectedHabitId = id) }
            }
            is DashboardAction.DeleteHabit -> viewModelScope.launch {
                habits.deleteHabit(action.id)
                local.update { it.copy(editor = null, selectedHabitId = null) }
            }
            is DashboardAction.OpenSlip -> local.update { it.copy(slipHabitId = action.habitId) }
            DashboardAction.DismissSlip -> local.update { it.copy(slipHabitId = null) }
            is DashboardAction.ConfirmSlip -> viewModelScope.launch {
                runCatching { habits.logSlip(action.habitId, action.resolution, action.postMortem) }
                    .onSuccess {
                        local.update { it.copy(slipHabitId = null) }
                        _events.emit(DashboardEvent.Message("Logged honestly. Your history is safe. Tomorrow is a new data point."))
                        runCatching { achievements.evaluate() }.getOrNull()?.forEach {
                            _events.emit(DashboardEvent.Message("Badge unlocked: ${it.title}"))
                        }
                    }
                    .onFailure { _events.emit(DashboardEvent.Message(it.message ?: "Could not log that slip.")) }
            }
            is DashboardAction.OpenReview -> local.update { it.copy(reviewHabitId = action.habitId) }
            DashboardAction.DismissReview -> local.update { it.copy(reviewHabitId = null) }
            is DashboardAction.SubmitReview -> viewModelScope.launch {
                habits.completeEveningReview(action.pledgeId, action.difficulty, action.nearMisses, action.winNote)
                local.update { it.copy(reviewHabitId = null) }
                _events.emit(DashboardEvent.Message("Pledge closed. Well done."))
                runCatching { achievements.evaluate() }.getOrNull()?.forEach {
                    _events.emit(DashboardEvent.Message("Badge unlocked: ${it.title}"))
                }
            }
            DashboardAction.DismissRankUnlock -> local.update { it.copy(rankUnlock = null) }
        }
    }
}
