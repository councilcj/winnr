package com.winnr.app.domain.repository

import com.winnr.app.core.database.AchievementEntity
import com.winnr.app.core.database.HabitEventType
import com.winnr.app.core.database.PledgeStatus
import com.winnr.app.core.database.dao.AchievementDao
import com.winnr.app.core.database.dao.HabitDao
import com.winnr.app.core.database.dao.HabitEventDao
import com.winnr.app.core.database.dao.MoodJournalDao
import com.winnr.app.core.database.dao.PanicDao
import com.winnr.app.core.database.dao.PledgeDao
import com.winnr.app.core.database.dao.StreakDao
import com.winnr.app.core.database.dao.ThoughtReframeDao
import com.winnr.app.domain.usecase.EvaluateRanksAndBadgesUseCase
import com.winnr.app.domain.usecase.ProgressSnapshot
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val streakDao: StreakDao,
    private val eventDao: HabitEventDao,
    private val pledgeDao: PledgeDao,
    private val journalDao: MoodJournalDao,
    private val reframeDao: ThoughtReframeDao,
    private val panicDao: PanicDao,
    private val achievementDao: AchievementDao,
    private val evaluator: EvaluateRanksAndBadgesUseCase,
) {
    /** Builds the snapshot from what is stored; features added later simply start contributing real numbers. */
    suspend fun snapshot(now: Instant = Instant.now()): ProgressSnapshot {
        val zone = ZoneId.systemDefault()
        val habits = habitDao.getAllOnce()
        val streaks = streakDao.getAllOnce()
        val events = eventDao.getAllOnce()
        val pledges = pledgeDao.getAllOnce()
        val panic = panicDao.getAllOnce()
        val journal = journalDao.getAllOnce()

        val activeDays = habits.maxOfOrNull { Duration.between(it.streakStart, now).toDays() } ?: 0L
        val archivedDays = streaks.maxOfOrNull { it.lengthSeconds / 86_400L } ?: 0L

        val money = habits.sumOf { h ->
            val archived = streaks.filter { it.habitId == h.id }.sumOf { it.lengthSeconds }
            val active = Duration.between(h.streakStart, now).seconds.coerceAtLeast(0)
            (archived + active) / 86_400.0 * h.dailyCost
        }

        val slips = events.filter { it.type == HabitEventType.RELAPSE || it.type == HabitEventType.SHIELDED_SLIP }
        val completed = pledges.filter { it.status == PledgeStatus.COMPLETED && it.reviewedAt != null }
        val completedDays = completed.mapNotNull { it.reviewedAt?.atZone(zone)?.toLocalDate() }.toSortedSet()

        return ProgressSnapshot(
            longestStreakDays = maxOf(activeDays, archivedDays).toInt(),
            panicSurvived = panic.count { it.outcome == com.winnr.app.core.database.PanicOutcome.SURVIVED },
            urgeSurfsCompleted = panic.count { it.completedUrgeSurf },
            bestUrgeDrop = panic.maxOfOrNull { (it.urgeStart ?: 0) - (it.urgeEnd ?: it.urgeStart ?: 0) } ?: 0,
            bubblesPopped = panic.sumOf { it.bubblesPopped },
            breathingSessions = panic.count { it.breathingSeconds >= 30 },
            pledgesMade = pledges.size,
            pledgesCompleted = completed.size,
            ironcladCompleted = completed.count { it.durationHours >= 168 },
            eveningReviews = pledges.count { it.reviewedAt != null },
            perfectWeekPledges = longestRun(completedDays).coerceAtMost(7),
            reframes = reframeDao.observeCount().first(),
            journalEntries = journal.size,
            journalStreakDays = longestRun(journal.map { it.localDate }.toSortedSet()),
            distinctDistortions = reframeDao.observeDistinctDistortions().first(),
            totalMoneySaved = money,
            rewardFunded = habits.any { h -> h.rewardCost?.let { it > 0 && money >= it } == true },
            hasSupportContact = habits.any { !it.supportContactPhone.isNullOrBlank() },
            reachedOut = panic.any { "lifeline" in it.toolsUsed },
            postMortems = slips.count { !it.missedWarningSigns.isNullOrBlank() || !it.environmentalAdjustment.isNullOrBlank() },
            slipsLogged = slips.size,
        ).copy(
            shieldsEarnedEver = habits.sumOf { it.shieldsAvailable } + events.count { it.type == HabitEventType.SHIELDED_SLIP },
        )
    }

    /** Recomputes progress and unlocks anything that reached its target. Returns the newly unlocked achievements. */
    suspend fun evaluate(now: Instant = Instant.now()): List<AchievementEntity> {
        val progress = evaluator.progressByKey(snapshot(now))
        val newlyUnlocked = ArrayList<AchievementEntity>()
        for (a in achievementDao.getAllOnce()) {
            if (a.unlockedAt != null) continue
            val value = progress[a.achievementKey] ?: continue
            if (value >= a.targetValue) {
                if (achievementDao.unlock(a.achievementKey, now) == 1) newlyUnlocked += a
            } else if (value != a.progress) {
                achievementDao.setProgress(a.achievementKey, value)
            }
        }
        return newlyUnlocked
    }

    /** Longest run of consecutive calendar days in a sorted set. */
    private fun longestRun(days: java.util.SortedSet<LocalDate>): Int {
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in days) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }
}
