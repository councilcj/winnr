package com.winnr.app.domain.model

data class SobrietyRank(val index: Int, val minDays: Int, val name: String, val lore: String)

object RankLadder {
    val ranks: List<SobrietyRank> = listOf(
        SobrietyRank(0, 0, "Initiate", "Every journey starts with a decision. You made yours."),
        SobrietyRank(1, 1, "First Step", "A full day behind you. The hardest door is the first one."),
        SobrietyRank(2, 3, "Spark", "Three days in. The worst of the acute pull is behind you."),
        SobrietyRank(3, 7, "Steadfast", "A full week. You are proving it to yourself."),
        SobrietyRank(4, 14, "Resilient", "Two weeks. New patterns are forming."),
        SobrietyRank(5, 21, "Habit Breaker", "Three weeks of choosing differently."),
        SobrietyRank(6, 30, "Ironclad", "A month. Your resolve has weight."),
        SobrietyRank(7, 45, "Disciplined", "Discipline is now a skill you own."),
        SobrietyRank(8, 60, "Vanguard", "Two months. You are leading your own change."),
        SobrietyRank(9, 90, "Rewired", "Ninety days. The old loop is genuinely weaker."),
        SobrietyRank(10, 120, "Unshakable", "Four months. Stress no longer topples you."),
        SobrietyRank(11, 180, "Sovereign", "Half a year. You govern your own impulses."),
        SobrietyRank(12, 365, "Titan", "A full year. Few ever get here."),
        SobrietyRank(13, 1000, "Legend", "One thousand days. A different person lives here now."),
    )

    fun rankForDays(days: Long): SobrietyRank = ranks.last { days >= it.minDays }

    fun nextRank(days: Long): SobrietyRank? = ranks.firstOrNull { it.minDays > days }

    /** Returns the new rank if moving from [previousDays] to [currentDays] crossed a rank boundary. */
    fun crossed(previousDays: Long, currentDays: Long): SobrietyRank? {
        val before = rankForDays(previousDays)
        val after = rankForDays(currentDays)
        return if (after.index > before.index) after else null
    }
}
