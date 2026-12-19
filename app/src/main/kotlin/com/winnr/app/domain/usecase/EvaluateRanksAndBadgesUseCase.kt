package com.winnr.app.domain.usecase

import com.winnr.app.domain.model.RankLadder
import com.winnr.app.domain.model.SobrietyRank
import javax.inject.Inject

/** Everything the achievement rules need, gathered by the repository layer in one pass. */
data class ProgressSnapshot(
    val longestStreakDays: Int = 0,
    val panicSurvived: Int = 0,
    val urgeSurfsCompleted: Int = 0,
    val bestUrgeDrop: Int = 0,
    val bubblesPopped: Int = 0,
    val breathingSessions: Int = 0,
    val pledgesMade: Int = 0,
    val pledgesCompleted: Int = 0,
    val ironcladCompleted: Int = 0,
    val eveningReviews: Int = 0,
    val perfectWeekPledges: Int = 0,
    val reframes: Int = 0,
    val journalEntries: Int = 0,
    val journalStreakDays: Int = 0,
    val distinctDistortions: Int = 0,
    val totalMoneySaved: Double = 0.0,
    val rewardFunded: Boolean = false,
    val hasSupportContact: Boolean = false,
    val reachedOut: Boolean = false,
    val postMortems: Int = 0,
    val slipsLogged: Int = 0,
    val shieldsEarnedEver: Int = 0,
    val backupsExported: Int = 0,
)

class EvaluateRanksAndBadgesUseCase @Inject constructor() {

    /** Progress value per achievement key. The caller unlocks when progress >= the achievement's target. */
    fun progressByKey(s: ProgressSnapshot): Map<String, Int> = mapOf(
        "streak_1d" to s.longestStreakDays,
        "streak_3d" to s.longestStreakDays,
        "streak_7d" to s.longestStreakDays,
        "streak_14d" to s.longestStreakDays,
        "streak_30d" to s.longestStreakDays,
        "streak_60d" to s.longestStreakDays,
        "streak_90d" to s.longestStreakDays,
        "streak_365d" to s.longestStreakDays,
        "panic_first" to s.panicSurvived,
        "panic_wave_rider" to s.urgeSurfsCompleted,
        "panic_storm_breaker" to s.panicSurvived,
        "panic_urge_drop" to s.bestUrgeDrop,
        "panic_bubbles" to s.bubblesPopped,
        "panic_breath" to s.breathingSessions,
        "pledge_first" to s.pledgesMade,
        "pledge_oathkeeper" to s.pledgesCompleted,
        "pledge_30" to s.pledgesCompleted,
        "pledge_ironclad" to s.ironcladCompleted,
        "pledge_reviews" to s.eveningReviews,
        "pledge_perfect_week" to s.perfectWeekPledges,
        "cbt_first" to s.reframes,
        "cbt_architect" to s.reframes,
        "cbt_arsenal" to s.reframes,
        "cbt_journal_7" to s.journalStreakDays,
        "cbt_journal_30" to s.journalEntries,
        "cbt_distortion_hunter" to s.distinctDistortions,
        "money_10" to s.totalMoneySaved.toInt(),
        "money_100" to s.totalMoneySaved.toInt(),
        "money_250" to s.totalMoneySaved.toInt(),
        "money_500" to s.totalMoneySaved.toInt(),
        "money_1000" to s.totalMoneySaved.toInt(),
        "money_reward" to if (s.rewardFunded) 1 else 0,
        "community_partner" to if (s.hasSupportContact) 1 else 0,
        "community_reach_out" to if (s.reachedOut) 1 else 0,
        "community_postmortem" to s.postMortems,
        "community_honest" to s.slipsLogged,
        "community_shield" to s.shieldsEarnedEver,
        "community_backup" to s.backupsExported,
    )

    /** Rank crossing between two readings of the longest active streak, for the unlock celebration. */
    fun rankUnlocked(previousDays: Long, currentDays: Long): SobrietyRank? = RankLadder.crossed(previousDays, currentDays)
}
