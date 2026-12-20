package com.winnr.app.feature.panic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.winnr.app.core.database.PanicOutcome
import com.winnr.app.core.database.PanicSessionEntity
import com.winnr.app.core.database.dao.HabitEventDao
import com.winnr.app.core.database.dao.PanicDao
import com.winnr.app.core.database.dao.PresetDao
import com.winnr.app.core.database.dao.ThoughtReframeDao
import com.winnr.app.core.datastore.SettingsRepository
import com.winnr.app.domain.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class PanicViewModel @Inject constructor(
    private val habitRepo: HabitRepository,
    private val panicDao: PanicDao,
    private val presetDao: PresetDao,
    eventDao: HabitEventDao,
    reframeDao: ThoughtReframeDao,
    settings: SettingsRepository,
    private val reframes: ThoughtReframeDao,
) : ViewModel() {

    private val selectedId = MutableStateFlow<Long?>(null)
    private val session = MutableStateFlow<PanicSessionEntity?>(null)
    private val summary = MutableStateFlow<PanicSummary?>(null)
    private val ready = MutableStateFlow(false)
    private val triggers = MutableStateFlow<List<String>>(emptyList())
    private var pendingBubbles = 0

    private val base = combine(habitRepo.observeSummaries(), selectedId, session, summary, ready) { habits, id, s, sum, isReady ->
        PanicUiState(
            loading = !isReady,
            habits = habits,
            selected = habits.firstOrNull { it.habit.id == id },
            session = s,
            summary = sum,
        )
    }

    private val extras = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(Pair(emptyList(), emptyList()))
        else combine(eventDao.observeSlips(id), reframeDao.observeDeck(id)) { slips, deck -> Pair(slips, deck) }
    }

    val uiState: StateFlow<PanicUiState> = combine(
        base, extras, settings.settings.map { it.panicSoundEnabled }, triggers,
    ) { b, (slips, deck), sound, trig ->
        b.copy(slips = slips, deck = deck, soundEnabled = sound, triggers = trig)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PanicUiState())

    init {
        viewModelScope.launch {
            val list = habitRepo.observeSummaries().first()
            val chosen = (list.firstOrNull { it.habit.isFocusPrimary } ?: list.firstOrNull())?.habit
            selectedId.value = chosen?.id
            refreshTriggers(chosen?.presetKey, chosen?.customTriggers.orEmpty())
            val now = Instant.now()
            val dt = now.atZone(ZoneId.systemDefault())
            val entity = PanicSessionEntity(
                habitId = chosen?.id, startedAt = now, hourOfDay = dt.hour, dayOfWeek = dt.dayOfWeek.value,
            )
            session.value = entity.copy(id = panicDao.insert(entity))
            ready.value = true
        }
    }

    private suspend fun refreshTriggers(presetKey: String?, custom: List<String>) {
        val preset = presetKey?.let { presetDao.getPreset(it) }
        triggers.value = (preset?.commonTriggers.orEmpty() + custom).distinct()
    }

    private suspend fun mutate(block: (PanicSessionEntity) -> PanicSessionEntity) {
        val current = session.value ?: return
        val updated = block(current)
        session.value = updated
        panicDao.update(updated)
    }

    private suspend fun flushBubbles() {
        if (pendingBubbles == 0) return
        val add = pendingBubbles
        pendingBubbles = 0
        mutate { it.copy(bubblesPopped = it.bubblesPopped + add) }
    }

    fun onAction(action: PanicAction) {
        viewModelScope.launch {
            when (action) {
                is PanicAction.SelectHabit -> {
                    selectedId.value = action.id
                    val habit = habitRepo.getHabit(action.id)
                    refreshTriggers(habit?.presetKey, habit?.customTriggers.orEmpty())
                    mutate { it.copy(habitId = action.id) }
                }
                is PanicAction.MarkTool -> mutate { if (action.key in it.toolsUsed) it else it.copy(toolsUsed = it.toolsUsed + action.key) }
                is PanicAction.SetUrgeStart -> mutate { it.copy(urgeStart = action.value) }
                is PanicAction.SetUrgeMid -> mutate { it.copy(urgeMid = action.value) }
                is PanicAction.SetUrgeEnd -> mutate { it.copy(urgeEnd = action.value) }
                PanicAction.CompleteSurf -> mutate { it.copy(completedUrgeSurf = true) }
                is PanicAction.AddBreathing -> if (action.seconds > 0) mutate { it.copy(breathingSeconds = it.breathingSeconds + action.seconds) }
                PanicAction.BubblePopped -> {
                    pendingBubbles++
                    if (pendingBubbles >= 8) flushBubbles()
                }
                is PanicAction.ReframeShown -> reframes.incrementShown(action.id)
                is PanicAction.Finish -> {
                    flushBubbles()
                    val now = Instant.now()
                    mutate { it.copy(endedAt = now, outcome = action.outcome, primaryTrigger = action.trigger ?: it.primaryTrigger) }
                    val s = session.value
                    summary.value = PanicSummary(
                        outcome = action.outcome,
                        urgeStart = s?.urgeStart,
                        urgeEnd = s?.urgeEnd ?: s?.urgeMid,
                        minutes = s?.let { Duration.between(it.startedAt, now).toMinutes() } ?: 0L,
                    )
                }
            }
        }
    }
}
