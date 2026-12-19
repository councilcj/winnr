package com.winnr.app.feature.dashboard

import androidx.compose.runtime.Immutable
import com.winnr.app.core.database.HabitPresetEntity
import com.winnr.app.domain.model.SobrietyRank
import com.winnr.app.domain.repository.HabitDraft
import com.winnr.app.domain.repository.HabitSummary
import com.winnr.app.domain.repository.PledgeDuration
import com.winnr.app.domain.repository.PostMortem
import com.winnr.app.domain.repository.SlipResolution

@Immutable
data class EditorState(val habitId: Long?, val presetKey: String?)

@Immutable
data class DashboardUiState(
    val loading: Boolean = true,
    val habits: List<HabitSummary> = emptyList(),
    val presets: List<HabitPresetEntity> = emptyList(),
    val layoutGrid: Boolean = false,
    val focusMode: Boolean = false,
    val selectedHabitId: Long? = null,
    val pledgeDuration: PledgeDuration = PledgeDuration.DAILY_24,
    val editor: EditorState? = null,
    val slipHabitId: Long? = null,
    val reviewHabitId: Long? = null,
    val rankUnlock: RankUnlockUi? = null,
) {
    /** Habits actually shown: Focus Mode spotlights the primary (or first) habit. */
    val visibleHabits: List<HabitSummary>
        get() = if (focusMode && habits.isNotEmpty()) {
            listOf(habits.firstOrNull { it.habit.isFocusPrimary } ?: habits.first())
        } else habits

    val selected: HabitSummary?
        get() = visibleHabits.firstOrNull { it.habit.id == selectedHabitId } ?: visibleHabits.firstOrNull()
}

@Immutable
data class RankUnlockUi(val habitName: String, val rank: SobrietyRank)

sealed interface DashboardAction {
    data object ToggleLayout : DashboardAction
    data object ToggleFocusMode : DashboardAction
    data class SelectHabit(val id: Long) : DashboardAction
    data class CycleTimer(val id: Long) : DashboardAction
    data class SetPledgeDuration(val duration: PledgeDuration) : DashboardAction
    data class CommitPledge(val habitId: Long) : DashboardAction
    data class OpenEditor(val habitId: Long?, val presetKey: String? = null) : DashboardAction
    data object DismissEditor : DashboardAction
    data class SaveHabit(val draft: HabitDraft) : DashboardAction
    data class DeleteHabit(val id: Long) : DashboardAction
    data class OpenSlip(val habitId: Long) : DashboardAction
    data object DismissSlip : DashboardAction
    data class ConfirmSlip(val habitId: Long, val resolution: SlipResolution, val postMortem: PostMortem?) : DashboardAction
    data class OpenReview(val habitId: Long) : DashboardAction
    data object DismissReview : DashboardAction
    data class SubmitReview(val pledgeId: Long, val difficulty: Int, val nearMisses: Int, val winNote: String?) : DashboardAction
    data object DismissRankUnlock : DashboardAction
}

sealed interface DashboardEvent {
    data class Message(val text: String) : DashboardEvent
    data object PledgeCommitted : DashboardEvent
    data class RankUnlocked(val habitName: String, val rank: SobrietyRank) : DashboardEvent
}
