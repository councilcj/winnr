package com.winnr.app.feature.panic

import androidx.compose.runtime.Immutable
import com.winnr.app.core.database.HabitEventEntity
import com.winnr.app.core.database.PanicOutcome
import com.winnr.app.core.database.PanicSessionEntity
import com.winnr.app.core.database.ThoughtReframeEntity
import com.winnr.app.domain.repository.HabitSummary

@Immutable
data class PanicSummary(val outcome: PanicOutcome, val urgeStart: Int?, val urgeEnd: Int?, val minutes: Long)

@Immutable
data class PanicUiState(
    val loading: Boolean = true,
    val habits: List<HabitSummary> = emptyList(),
    val selected: HabitSummary? = null,
    val session: PanicSessionEntity? = null,
    val slips: List<HabitEventEntity> = emptyList(),
    val deck: List<ThoughtReframeEntity> = emptyList(),
    val triggers: List<String> = emptyList(),
    val soundEnabled: Boolean = true,
    val summary: PanicSummary? = null,
)

object PanicTool {
    const val BREATHING = "breathing"
    const val SURF = "surf"
    const val TAPE = "tape"
    const val FIDGET = "fidget"
    const val GROUNDING = "grounding"
    const val RESET = "reset"
    const val LIFELINE = "lifeline"
}

sealed interface PanicAction {
    data class SelectHabit(val id: Long) : PanicAction
    data class MarkTool(val key: String) : PanicAction
    data class SetUrgeStart(val value: Int) : PanicAction
    data class SetUrgeMid(val value: Int) : PanicAction
    data class SetUrgeEnd(val value: Int) : PanicAction
    data object CompleteSurf : PanicAction
    data class AddBreathing(val seconds: Int) : PanicAction
    data object BubblePopped : PanicAction
    data class ReframeShown(val id: Long) : PanicAction
    data class Finish(val outcome: PanicOutcome, val trigger: String?) : PanicAction
}
