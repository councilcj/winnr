package com.winnr.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.winnr.app.core.database.AchievementEntity
import com.winnr.app.core.database.HabitEntity
import com.winnr.app.core.database.HabitEventEntity
import com.winnr.app.core.database.HabitPresetEntity
import com.winnr.app.core.database.MoodJournalEntity
import com.winnr.app.core.database.PanicSessionEntity
import com.winnr.app.core.database.PledgeEntity
import com.winnr.app.core.database.PledgeStatus
import com.winnr.app.core.database.RecoveryMilestoneEntity
import com.winnr.app.core.database.StreakRecordEntity
import com.winnr.app.core.database.ThoughtReframeEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
abstract class HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY isFocusPrimary DESC, sortOrder ASC, id ASC")
    abstract fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    abstract fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract fun observeById(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract suspend fun getById(id: Long): HabitEntity?

    @Query("SELECT * FROM habits")
    abstract suspend fun getAllOnce(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE isArchived = 0")
    abstract suspend fun getActiveOnce(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(habits: List<HabitEntity>)

    @Update
    abstract suspend fun update(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("UPDATE habits SET isFocusPrimary = 0")
    abstract suspend fun clearFocus()

    @Query("UPDATE habits SET isFocusPrimary = 1 WHERE id = :id")
    abstract suspend fun markFocus(id: Long)

    /** Focus Mode: spotlight one habit, or pass null to turn Focus Mode off. */
    @Transaction
    open suspend fun setFocus(id: Long?) {
        clearFocus()
        if (id != null) markFocus(id)
    }

    @Query("UPDATE habits SET streakStart = :start, shieldsAwardedThroughDay = 0 WHERE id = :id")
    abstract suspend fun resetStreakStart(id: Long, start: Instant)

    @Query("UPDATE habits SET shieldsAvailable = shieldsAvailable - 1 WHERE id = :id AND shieldsAvailable > 0")
    abstract suspend fun consumeShield(id: Long): Int

    @Query("UPDATE habits SET shieldsAvailable = MIN(3, shieldsAvailable + 1), shieldsAwardedThroughDay = :throughDay WHERE id = :id")
    abstract suspend fun awardShield(id: Long, throughDay: Int)

    @Query("UPDATE habits SET timerDisplayMode = :mode WHERE id = :id")
    abstract suspend fun setTimerMode(id: Long, mode: com.winnr.app.core.database.TimerDisplayMode)

    @Query("UPDATE habits SET isArchived = :archived WHERE id = :id")
    abstract suspend fun setArchived(id: Long, archived: Boolean)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM habits")
    abstract suspend fun nextSortOrder(): Int
}

@Dao
interface StreakDao {
    @Insert
    suspend fun insert(record: StreakRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<StreakRecordEntity>)

    @Query("SELECT * FROM streak_records WHERE habitId = :habitId ORDER BY endInstant DESC")
    fun observeForHabit(habitId: Long): Flow<List<StreakRecordEntity>>

    @Query("SELECT * FROM streak_records ORDER BY endInstant DESC")
    fun observeAll(): Flow<List<StreakRecordEntity>>

    @Query("SELECT * FROM streak_records")
    suspend fun getAllOnce(): List<StreakRecordEntity>

    @Query("SELECT COALESCE(MAX(lengthSeconds), 0) FROM streak_records WHERE habitId = :habitId")
    fun observeBestSeconds(habitId: Long): Flow<Long>

    @Query("SELECT COALESCE(SUM(lengthSeconds), 0) FROM streak_records WHERE habitId = :habitId")
    fun observeArchivedSeconds(habitId: Long): Flow<Long>

    @Query("SELECT COUNT(*) FROM streak_records WHERE habitId = :habitId")
    fun observeCount(habitId: Long): Flow<Int>
}

@Dao
interface HabitEventDao {
    @Insert
    suspend fun insert(event: HabitEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<HabitEventEntity>)

    @Update
    suspend fun update(event: HabitEventEntity)

    @Query("SELECT * FROM habit_events WHERE habitId = :habitId ORDER BY instant DESC")
    fun observeForHabit(habitId: Long): Flow<List<HabitEventEntity>>

    @Query("SELECT * FROM habit_events WHERE habitId = :habitId AND localDate BETWEEN :from AND :to ORDER BY instant ASC")
    fun observeBetween(habitId: Long, from: LocalDate, to: LocalDate): Flow<List<HabitEventEntity>>

    @Query("SELECT * FROM habit_events WHERE localDate BETWEEN :from AND :to ORDER BY instant ASC")
    fun observeAllBetween(from: LocalDate, to: LocalDate): Flow<List<HabitEventEntity>>

    @Query("SELECT * FROM habit_events")
    suspend fun getAllOnce(): List<HabitEventEntity>

    @Query("SELECT * FROM habit_events WHERE habitId = :habitId AND type IN ('RELAPSE','SHIELDED_SLIP') ORDER BY instant DESC")
    fun observeSlips(habitId: Long): Flow<List<HabitEventEntity>>

    @Query(
        """SELECT hourOfDay AS bucket, COUNT(*) AS count FROM habit_events
           WHERE type IN ('RELAPSE','SHIELDED_SLIP') AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY hourOfDay"""
    )
    fun observeSlipHourHistogram(habitId: Long?): Flow<List<BucketCount>>

    @Query(
        """SELECT dayOfWeek AS bucket, COUNT(*) AS count FROM habit_events
           WHERE type IN ('RELAPSE','SHIELDED_SLIP') AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY dayOfWeek"""
    )
    fun observeSlipWeekdayHistogram(habitId: Long?): Flow<List<BucketCount>>

    @Query(
        """SELECT dayOfWeek AS day, hourOfDay AS hour, COUNT(*) AS count FROM habit_events
           WHERE type IN ('RELAPSE','SHIELDED_SLIP') AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY dayOfWeek, hourOfDay"""
    )
    fun observeSlipDayHourGrid(habitId: Long?): Flow<List<DayHourCount>>

    @Query(
        """SELECT primaryTrigger AS label, COUNT(*) AS count FROM habit_events
           WHERE type IN ('RELAPSE','SHIELDED_SLIP') AND primaryTrigger IS NOT NULL
           AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY primaryTrigger ORDER BY count DESC"""
    )
    fun observeSlipTriggerCounts(habitId: Long?): Flow<List<LabelCount>>

    @Query("SELECT COUNT(*) FROM habit_events WHERE type = 'NEAR_MISS' AND habitId = :habitId")
    fun observeNearMissCount(habitId: Long): Flow<Int>
}

@Dao
interface PledgeDao {
    @Insert
    suspend fun insert(pledge: PledgeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pledges: List<PledgeEntity>)

    @Update
    suspend fun update(pledge: PledgeEntity)

    @Query("SELECT * FROM pledges WHERE habitId = :habitId AND status = 'ACTIVE' ORDER BY expiresAt DESC LIMIT 1")
    fun observeActive(habitId: Long): Flow<PledgeEntity?>

    @Query("SELECT * FROM pledges WHERE status = 'ACTIVE'")
    fun observeAllActive(): Flow<List<PledgeEntity>>

    @Query("SELECT * FROM pledges WHERE status = 'ACTIVE'")
    suspend fun observeAllActiveOnce(): List<PledgeEntity>

    @Query("SELECT * FROM pledges WHERE status = 'AWAITING_REVIEW' ORDER BY expiresAt ASC")
    fun observeAwaitingReview(): Flow<List<PledgeEntity>>

    @Query("SELECT * FROM pledges WHERE status = 'ACTIVE' AND expiresAt <= :now")
    suspend fun getExpiredActive(now: Instant): List<PledgeEntity>

    @Query("UPDATE pledges SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: PledgeStatus)

    @Query("UPDATE pledges SET status = 'BROKEN' WHERE habitId = :habitId AND status IN ('ACTIVE','AWAITING_REVIEW')")
    suspend fun breakOpenPledges(habitId: Long)

    @Query(
        """UPDATE pledges SET status = 'COMPLETED', reviewDifficulty = :difficulty, nearMisses = :nearMisses,
           winNote = :winNote, reviewedAt = :reviewedAt WHERE id = :id"""
    )
    suspend fun completeReview(id: Long, difficulty: Int, nearMisses: Int, winNote: String?, reviewedAt: Instant)

    @Query("SELECT * FROM pledges WHERE habitId = :habitId ORDER BY startedAt DESC")
    fun observeForHabit(habitId: Long): Flow<List<PledgeEntity>>

    @Query("SELECT * FROM pledges")
    suspend fun getAllOnce(): List<PledgeEntity>

    @Query("SELECT COUNT(*) FROM pledges WHERE status = 'COMPLETED'")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pledges")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM pledges WHERE reviewedAt IS NOT NULL")
    suspend fun reviewedCount(): Int

    @Query("SELECT * FROM pledges WHERE id = :id")
    suspend fun getById(id: Long): PledgeEntity?
}

@Dao
interface MoodJournalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MoodJournalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MoodJournalEntity>)

    @Query("DELETE FROM mood_journal WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM mood_journal WHERE id = :id")
    suspend fun getById(id: Long): MoodJournalEntity?

    @Query("SELECT * FROM mood_journal ORDER BY instant DESC")
    fun observeAll(): Flow<List<MoodJournalEntity>>

    @Query("SELECT * FROM mood_journal")
    suspend fun getAllOnce(): List<MoodJournalEntity>

    @Query(
        """SELECT * FROM mood_journal
           WHERE (:habitId IS NULL OR habitId = :habitId)
           AND (:query = '' OR journalMarkdown LIKE '%' || :query || '%')
           AND (:tag = '' OR triggers LIKE '%"' || :tag || '"%')
           AND mood BETWEEN :minMood AND :maxMood
           ORDER BY instant DESC"""
    )
    fun search(habitId: Long?, query: String, tag: String, minMood: Int, maxMood: Int): Flow<List<MoodJournalEntity>>

    @Query(
        """SELECT localDate AS date, AVG(mood) AS avgMood, AVG(stress) AS avgStress, AVG(peakCraving) AS avgCraving
           FROM mood_journal
           WHERE localDate BETWEEN :from AND :to AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY localDate ORDER BY localDate ASC"""
    )
    fun observeDailyAverages(habitId: Long?, from: LocalDate, to: LocalDate): Flow<List<DailyMoodAverage>>

    @Query("SELECT COUNT(*) FROM mood_journal")
    fun observeCount(): Flow<Int>
}

@Dao
interface ThoughtReframeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reframe: ThoughtReframeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reframes: List<ThoughtReframeEntity>)

    @Query("DELETE FROM thought_reframes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM thought_reframes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ThoughtReframeEntity>>

    /** Self-Talk Arsenal deck for a habit: habit-specific plus general reframes. */
    @Query("SELECT * FROM thought_reframes WHERE habitId IS NULL OR habitId = :habitId ORDER BY isFavorite DESC, timesShown ASC, createdAt DESC")
    fun observeDeck(habitId: Long): Flow<List<ThoughtReframeEntity>>

    @Query("SELECT * FROM thought_reframes")
    suspend fun getAllOnce(): List<ThoughtReframeEntity>

    @Query("UPDATE thought_reframes SET timesShown = timesShown + 1 WHERE id = :id")
    suspend fun incrementShown(id: Long)

    @Query("UPDATE thought_reframes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("SELECT COUNT(*) FROM thought_reframes")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT distortion) FROM thought_reframes")
    fun observeDistinctDistortions(): Flow<Int>
}

@Dao
interface PanicDao {
    @Insert
    suspend fun insert(session: PanicSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<PanicSessionEntity>)

    @Update
    suspend fun update(session: PanicSessionEntity)

    @Query("SELECT * FROM panic_sessions WHERE id = :id")
    suspend fun getById(id: Long): PanicSessionEntity?

    @Query("SELECT * FROM panic_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<PanicSessionEntity>>

    @Query("SELECT * FROM panic_sessions ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PanicSessionEntity>>

    @Query("SELECT * FROM panic_sessions WHERE habitId = :habitId ORDER BY startedAt DESC")
    fun observeForHabit(habitId: Long): Flow<List<PanicSessionEntity>>

    @Query("SELECT * FROM panic_sessions")
    suspend fun getAllOnce(): List<PanicSessionEntity>

    @Query("SELECT COUNT(*) FROM panic_sessions WHERE outcome = 'SURVIVED'")
    fun observeSurvivedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM panic_sessions WHERE completedUrgeSurf = 1")
    fun observeSurfCompletedCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(bubblesPopped), 0) FROM panic_sessions")
    fun observeTotalBubbles(): Flow<Int>

    @Query(
        """SELECT hourOfDay AS bucket, COUNT(*) AS count FROM panic_sessions
           WHERE (:habitId IS NULL OR habitId = :habitId) GROUP BY hourOfDay"""
    )
    fun observeHourHistogram(habitId: Long?): Flow<List<BucketCount>>

    @Query(
        """SELECT dayOfWeek AS bucket, COUNT(*) AS count FROM panic_sessions
           WHERE (:habitId IS NULL OR habitId = :habitId) GROUP BY dayOfWeek"""
    )
    fun observeWeekdayHistogram(habitId: Long?): Flow<List<BucketCount>>

    @Query(
        """SELECT dayOfWeek AS day, hourOfDay AS hour, COUNT(*) AS count FROM panic_sessions
           WHERE (:habitId IS NULL OR habitId = :habitId) GROUP BY dayOfWeek, hourOfDay"""
    )
    fun observeDayHourGrid(habitId: Long?): Flow<List<DayHourCount>>

    @Query(
        """SELECT primaryTrigger AS label, COUNT(*) AS count FROM panic_sessions
           WHERE primaryTrigger IS NOT NULL AND (:habitId IS NULL OR habitId = :habitId)
           GROUP BY primaryTrigger ORDER BY count DESC"""
    )
    fun observeTriggerCounts(habitId: Long?): Flow<List<LabelCount>>
}

@Dao
interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(items: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AchievementEntity>)

    @Query("SELECT * FROM achievements ORDER BY category ASC, sortOrder ASC")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllOnce(): List<AchievementEntity>

    @Query("SELECT COUNT(*) FROM achievements")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM achievements WHERE unlockedAt IS NOT NULL")
    fun observeUnlockedCount(): Flow<Int>

    @Query("UPDATE achievements SET progress = :progress WHERE achievementKey = :key AND unlockedAt IS NULL")
    suspend fun setProgress(key: String, progress: Int)

    /** Returns 1 if this call newly unlocked the achievement, 0 if it was already unlocked. */
    @Query("UPDATE achievements SET progress = targetValue, unlockedAt = :at WHERE achievementKey = :key AND unlockedAt IS NULL")
    suspend fun unlock(key: String, at: Instant): Int
}

@Dao
interface PresetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(items: List<HabitPresetEntity>)

    @Insert
    suspend fun insertMilestones(items: List<RecoveryMilestoneEntity>)

    @Query("DELETE FROM recovery_milestones")
    suspend fun deleteAllMilestones()

    @Query("SELECT * FROM habit_presets ORDER BY sortOrder ASC")
    fun observePresets(): Flow<List<HabitPresetEntity>>

    @Query("SELECT * FROM habit_presets WHERE presetKey = :key")
    suspend fun getPreset(key: String): HabitPresetEntity?

    @Query("SELECT * FROM recovery_milestones WHERE presetKey = :key ORDER BY afterMinutes ASC")
    fun observeMilestones(key: String): Flow<List<RecoveryMilestoneEntity>>

    @Query("SELECT * FROM recovery_milestones WHERE presetKey = :key ORDER BY afterMinutes ASC")
    suspend fun getMilestones(key: String): List<RecoveryMilestoneEntity>

    @Query("SELECT COUNT(*) FROM habit_presets")
    suspend fun presetCount(): Int

    @Query("SELECT COUNT(*) FROM recovery_milestones")
    suspend fun milestoneCount(): Int

    @Query("SELECT COUNT(*) FROM habit_presets")
    fun observePresetCount(): Flow<Int>
}
