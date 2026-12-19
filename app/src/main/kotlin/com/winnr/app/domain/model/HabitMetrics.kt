package com.winnr.app.domain.model

import java.time.Duration
import java.time.Instant

data class HabitMetricsInput(
    val streakStart: Instant,
    val dailyCost: Double,
    val dailyMinutesWasted: Int,
    /** Seconds of clean time from archived (ended) streaks, so lifetime savings never reset. */
    val archivedSeconds: Long,
    val shieldsAvailable: Int,
    val shieldsAwardedThroughDay: Int,
    val rewardCost: Double?,
)

data class RewardProgress(val fraction: Double, val remaining: Double, val estimatedUnlock: Instant?)

data class HabitMetrics(
    val elapsed: Duration,
    val cleanDays: Long,
    val decimalDays: Double,
    val moneySaved: Double,
    val hoursReclaimed: Double,
    val rank: SobrietyRank,
    val nextRank: SobrietyRank?,
    val untilNextRank: Duration?,
    /** Non-null when a new Streak Shield is due for this streak day count (a multiple of 14). */
    val shieldMilestoneDay: Int?,
    val shieldAwardable: Boolean,
    val reward: RewardProgress?,
)
