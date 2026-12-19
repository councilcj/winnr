package com.winnr.app.domain.repository

import androidx.room.withTransaction
import com.winnr.app.core.database.HabitEntity
import com.winnr.app.core.database.HabitEventEntity
import com.winnr.app.core.database.HabitEventType
import com.winnr.app.core.database.PledgeEntity
import com.winnr.app.core.database.PledgeStatus
import com.winnr.app.core.database.StreakEndReason
import com.winnr.app.core.database.StreakRecordEntity
import com.winnr.app.core.database.TimerDisplayMode
import com.winnr.app.core.database.WinnrDatabase
import com.winnr.app.core.database.dao.HabitDao
import com.winnr.app.core.database.dao.HabitEventDao
import com.winnr.app.core.database.dao.PledgeDao
import com.winnr.app.core.database.dao.StreakDao
import com.winnr.app.domain.model.HabitMetricsInput
import com.winnr.app.domain.usecase.CalculateHabitMetricsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class HabitSummary(
    val habit: HabitEntity,
    val archivedSeconds: Long,
    val bestSeconds: Long,
    val activePledge: PledgeEntity?,
    val awaitingReview: PledgeEntity?,
) {
    fun metricsInput() = HabitMetricsInput(
        streakStart = habit.streakStart,
        dailyCost = habit.dailyCost,
        dailyMinutesWasted = habit.dailyMinutesWasted,
        archivedSeconds = archivedSeconds,
        shieldsAvailable = habit.shieldsAvailable,
        shieldsAwardedThroughDay = habit.shieldsAwardedThroughDay,
        rewardCost = habit.rewardCost,
    )
}

data class HabitDraft(
    val id: Long? = null,
    val name: String,
    val presetKey: String,
    val iconSymbol: String,
    val shapeKey: String,
    val accentArgb: Int,
    val whyStatement: String,
    val regretStatement: String,
    val currencySymbol: String,
    val dailyCost: Double,
    val dailyMinutesWasted: Int,
    val startedDaysAgo: Int,
    val rewardName: String?,
    val rewardCost: Double?,
    val supportContactName: String?,
    val supportContactPhone: String?,
    val customTriggers: List<String> = emptyList(),
)

enum class SlipResolution { FULL_RESET, SPEND_SHIELD }

data class PostMortem(
    val primaryTrigger: String?,
    val location: String?,
    val precedingEmotion: String?,
    val missedWarningSigns: String?,
    val environmentalAdjustment: String?,
)

enum class PledgeDuration(val hours: Int, val label: String, val shortLabel: String) {
    FOCUS_12(12, "12-Hour Focus Pledge", "12h"),
    DAILY_24(24, "24-Hour Daily Pledge", "24h"),
    WEEKEND_48(48, "48-Hour Weekend Shield", "48h"),
    IRONCLAD_168(168, "7-Day Ironclad Oath", "7d"),
}

data class MaintenanceResult(val shieldsAwardedFor: List<HabitEntity>, val pledgesAwaitingReview: Int)

@Singleton
class HabitRepository @Inject constructor(
    private val db: WinnrDatabase,
    private val habitDao: HabitDao,
    private val streakDao: StreakDao,
    private val eventDao: HabitEventDao,
    private val pledgeDao: PledgeDao,
    private val metrics: CalculateHabitMetricsUseCase,
) {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun observeSummaries(): Flow<List<HabitSummary>> = combine(
        habitDao.observeActive(),
        streakDao.observeAll(),
        pledgeDao.observeAllActive(),
        pledgeDao.observeAwaitingReview(),
    ) { habits, streaks, active, awaiting ->
        val byHabit = streaks.groupBy { it.habitId }
        habits.map { h ->
            val records = byHabit[h.id].orEmpty()
            HabitSummary(
                habit = h,
                archivedSeconds = records.sumOf { it.lengthSeconds },
                bestSeconds = records.maxOfOrNull { it.lengthSeconds } ?: 0L,
                activePledge = active.firstOrNull { it.habitId == h.id },
                awaitingReview = awaiting.firstOrNull { it.habitId == h.id },
            )
        }
    }

    suspend fun activeHabits(): List<HabitEntity> = habitDao.getActiveOnce()

    suspend fun createHabit(draft: HabitDraft, now: Instant = Instant.now()): Long {
        val entity = HabitEntity(
            name = draft.name.trim(),
            presetKey = draft.presetKey,
            iconSymbol = draft.iconSymbol,
            shapeKey = draft.shapeKey,
            accentArgb = draft.accentArgb,
            whyStatement = draft.whyStatement.trim(),
            regretStatement = draft.regretStatement.trim(),
            streakStart = now.minus(Duration.ofDays(draft.startedDaysAgo.coerceAtLeast(0).toLong())),
            createdAt = now,
            currencySymbol = draft.currencySymbol.ifBlank { "$" },
            dailyCost = draft.dailyCost,
            dailyMinutesWasted = draft.dailyMinutesWasted,
            rewardName = draft.rewardName?.takeIf { it.isNotBlank() },
            rewardCost = draft.rewardCost,
            supportContactName = draft.supportContactName?.takeIf { it.isNotBlank() },
            supportContactPhone = draft.supportContactPhone?.takeIf { it.isNotBlank() },
            customTriggers = draft.customTriggers,
            sortOrder = habitDao.nextSortOrder(),
        )
        return habitDao.insert(entity)
    }

    suspend fun updateHabit(draft: HabitDraft) {
        val id = requireNotNull(draft.id) { "Draft has no id." }
        val existing = habitDao.getById(id) ?: return
        habitDao.update(
            existing.copy(
                name = draft.name.trim(),
                iconSymbol = draft.iconSymbol,
                shapeKey = draft.shapeKey,
                accentArgb = draft.accentArgb,
                whyStatement = draft.whyStatement.trim(),
                regretStatement = draft.regretStatement.trim(),
                currencySymbol = draft.currencySymbol.ifBlank { "$" },
                dailyCost = draft.dailyCost,
                dailyMinutesWasted = draft.dailyMinutesWasted,
                rewardName = draft.rewardName?.takeIf { it.isNotBlank() },
                rewardCost = draft.rewardCost,
                supportContactName = draft.supportContactName?.takeIf { it.isNotBlank() },
                supportContactPhone = draft.supportContactPhone?.takeIf { it.isNotBlank() },
                customTriggers = draft.customTriggers,
            )
        )
    }

    suspend fun getHabit(id: Long): HabitEntity? = habitDao.getById(id)

    suspend fun deleteHabit(id: Long) = habitDao.deleteById(id)

    suspend fun setFocus(id: Long?) = habitDao.setFocus(id)

    suspend fun cycleTimerMode(habit: HabitEntity) = habitDao.setTimerMode(habit.id, habit.timerDisplayMode.next())

    /** Starts a pledge. If one is already running for this habit it is kept and its id returned. */
    suspend fun makePledge(habitId: Long, duration: PledgeDuration, now: Instant = Instant.now()): Long =
        db.withTransaction {
            pledgeDao.observeAllActiveOnce().firstOrNull { it.habitId == habitId }?.let { return@withTransaction it.id }
            pledgeDao.insert(
                PledgeEntity(
                    habitId = habitId,
                    startedAt = now,
                    durationHours = duration.hours,
                    expiresAt = now.plus(Duration.ofHours(duration.hours.toLong())),
                )
            )
        }

    suspend fun completeEveningReview(pledgeId: Long, difficulty: Int, nearMisses: Int, winNote: String?, now: Instant = Instant.now()) {
        db.withTransaction {
            val pledge = pledgeDao.getById(pledgeId) ?: return@withTransaction
            pledgeDao.completeReview(pledgeId, difficulty.coerceIn(1, 5), nearMisses.coerceAtLeast(0), winNote?.takeIf { it.isNotBlank() }, now)
            val dt = now.atZone(zone)
            repeat(nearMisses.coerceIn(0, 20)) {
                eventDao.insert(
                    HabitEventEntity(
                        habitId = pledge.habitId, instant = now, localDate = dt.toLocalDate(),
                        hourOfDay = dt.hour, dayOfWeek = dt.dayOfWeek.value, type = HabitEventType.NEAR_MISS,
                    )
                )
            }
        }
    }

    /**
     * Zero-shame slip logging. FULL_RESET archives the streak and restarts the timer;
     * SPEND_SHIELD keeps the streak but records an honest SHIELDED_SLIP on the calendar.
     * @throws IllegalStateException if a shield is requested and none is available.
     */
    suspend fun logSlip(habitId: Long, resolution: SlipResolution, postMortem: PostMortem?, now: Instant = Instant.now()) {
        db.withTransaction {
            val habit = habitDao.getById(habitId) ?: return@withTransaction
            val dt = now.atZone(zone)
            val type = when (resolution) {
                SlipResolution.FULL_RESET -> HabitEventType.RELAPSE
                SlipResolution.SPEND_SHIELD -> HabitEventType.SHIELDED_SLIP
            }
            when (resolution) {
                SlipResolution.FULL_RESET -> {
                    val length = Duration.between(habit.streakStart, now).seconds.coerceAtLeast(0)
                    streakDao.insert(
                        StreakRecordEntity(
                            habitId = habitId, startInstant = habit.streakStart, endInstant = now,
                            lengthSeconds = length, endReason = StreakEndReason.RELAPSE,
                        )
                    )
                    habitDao.resetStreakStart(habitId, now)
                    pledgeDao.breakOpenPledges(habitId)
                }
                SlipResolution.SPEND_SHIELD -> {
                    check(habitDao.consumeShield(habitId) == 1) { "No Streak Shield available." }
                }
            }
            eventDao.insert(
                HabitEventEntity(
                    habitId = habitId, instant = now, localDate = dt.toLocalDate(),
                    hourOfDay = dt.hour, dayOfWeek = dt.dayOfWeek.value, type = type,
                    primaryTrigger = postMortem?.primaryTrigger?.takeIf { it.isNotBlank() },
                    location = postMortem?.location?.takeIf { it.isNotBlank() },
                    precedingEmotion = postMortem?.precedingEmotion?.takeIf { it.isNotBlank() },
                    missedWarningSigns = postMortem?.missedWarningSigns?.takeIf { it.isNotBlank() },
                    environmentalAdjustment = postMortem?.environmentalAdjustment?.takeIf { it.isNotBlank() },
                )
            )
        }
    }

    /** Idempotent housekeeping: expire pledges into review and award due Streak Shields. */
    suspend fun runMaintenance(now: Instant = Instant.now()): MaintenanceResult = db.withTransaction {
        val expired = pledgeDao.getExpiredActive(now)
        expired.forEach { pledgeDao.setStatus(it.id, PledgeStatus.AWAITING_REVIEW) }

        val awarded = ArrayList<HabitEntity>()
        for (habit in habitDao.getActiveOnce()) {
            val input = HabitMetricsInput(
                streakStart = habit.streakStart, dailyCost = habit.dailyCost, dailyMinutesWasted = habit.dailyMinutesWasted,
                archivedSeconds = 0, shieldsAvailable = habit.shieldsAvailable,
                shieldsAwardedThroughDay = habit.shieldsAwardedThroughDay, rewardCost = null,
            )
            val m = metrics(input, now)
            val day = m.shieldMilestoneDay
            if (day != null && m.shieldAwardable) {
                habitDao.awardShield(habit.id, day)
                awarded += habit
            }
        }
        MaintenanceResult(awarded, expired.size)
    }
}
