package com.winnr.app.core.database

enum class TimerDisplayMode {
    FULL_PRECISION, DECIMAL_DAYS, NEXT_MILESTONE;

    fun next(): TimerDisplayMode = entries[(ordinal + 1) % entries.size]
}

enum class HabitEventType { RELAPSE, SHIELDED_SLIP, NEAR_MISS, CLEAN_CHECK_IN }

enum class StreakEndReason { RELAPSE, MANUAL_RESET, ARCHIVED }

enum class PledgeStatus { ACTIVE, AWAITING_REVIEW, COMPLETED, BROKEN }

enum class PanicOutcome { IN_PROGRESS, SURVIVED, RELAPSED, ABANDONED }

enum class CognitiveDistortion(val label: String, val definition: String) {
    ALL_OR_NOTHING("All-or-Nothing Thinking", "Seeing one slip or one tough moment as total failure, so you might as well give up."),
    RATIONALIZATION("Rationalization / Permission-Giving", "Building a reasonable-sounding excuse so that giving in feels allowed."),
    EMOTIONAL_REASONING("Emotional Reasoning", "Treating a strong feeling as proof: 'I feel like I need it, so I must.'"),
    FOMO("FOMO", "Believing everyone else is enjoying something you are now missing out on."),
    NOSTALGIC_RECALL("Nostalgic Recall Bias", "Remembering only the good parts of the habit and forgetting the cost and regret."),
    STRESS_RELIEF_ILLUSION("Stress-Relief Illusion", "Believing the habit relieves stress, when it mostly relieves withdrawal and adds more stress later.");
}

enum class AchievementCategory(val label: String) {
    STREAK("Streak Milestones"),
    PANIC("Panic Mode Victories"),
    PLEDGE("Daily Pledge Consistency"),
    CBT("CBT & Self-Reflection"),
    FINANCE("Financial Discipline"),
    COMMUNITY("Community & Accountability")
}
