package com.winnr.app.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "habits", indices = [Index("isArchived"), Index("sortOrder")])
@Serializable
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String,
    /** Material icon name or a unicode/emoji symbol. */
    val iconSymbol: String,
    val shapeKey: String = "SQUIRCLE",
    val accentArgb: Int,
    val gradientEndArgb: Int? = null,
    val whyStatement: String = "",
    val regretStatement: String = "",
    /** Start of the ACTIVE streak. Reset on a full relapse; preserved when a Streak Shield is spent. */
    @Serializable(with = InstantAsLong::class) val streakStart: Instant,
    @Serializable(with = InstantAsLong::class) val createdAt: Instant,
    val currencySymbol: String = "$",
    val dailyCost: Double = 0.0,
    val dailyMinutesWasted: Int = 0,
    val shieldsAvailable: Int = 0,
    /** Highest clean-day count for which a shield has already been awarded in the active streak (multiples of 14). */
    val shieldsAwardedThroughDay: Int = 0,
    val timerDisplayMode: TimerDisplayMode = TimerDisplayMode.FULL_PRECISION,
    val rewardName: String? = null,
    val rewardCost: Double? = null,
    val supportContactName: String? = null,
    val supportContactPhone: String? = null,
    val customTriggers: List<String> = emptyList(),
    val isFocusPrimary: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
)

/** Zero-shame history: every completed/ended streak is archived here and never deleted. */
@Entity(
    tableName = "streak_records",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
@Serializable
data class StreakRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    @Serializable(with = InstantAsLong::class) val startInstant: Instant,
    @Serializable(with = InstantAsLong::class) val endInstant: Instant,
    val lengthSeconds: Long,
    val endReason: StreakEndReason,
    val shieldsUsed: Int = 0,
)

/** Relapses, shielded slips, near-misses and clean check-ins (feeds the heatmap and vulnerability charts). */
@Entity(
    tableName = "habit_events",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId"), Index("localDate"), Index("type")],
)
@Serializable
data class HabitEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    @Serializable(with = InstantAsLong::class) val instant: Instant,
    @Serializable(with = LocalDateAsLong::class) val localDate: LocalDate,
    val hourOfDay: Int,
    /** ISO day of week: 1 = Monday .. 7 = Sunday. */
    val dayOfWeek: Int,
    val type: HabitEventType,
    val primaryTrigger: String? = null,
    val location: String? = null,
    val precedingEmotion: String? = null,
    val missedWarningSigns: String? = null,
    val environmentalAdjustment: String? = null,
    val notes: String? = null,
)

@Entity(
    tableName = "pledges",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId"), Index("status"), Index("expiresAt")],
)
@Serializable
data class PledgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    @Serializable(with = InstantAsLong::class) val startedAt: Instant,
    val durationHours: Int,
    @Serializable(with = InstantAsLong::class) val expiresAt: Instant,
    val status: PledgeStatus = PledgeStatus.ACTIVE,
    val reviewDifficulty: Int? = null,
    val nearMisses: Int = 0,
    val winNote: String? = null,
    @Serializable(with = NullableInstantAsLong::class) val reviewedAt: Instant? = null,
)

@Entity(
    tableName = "mood_journal",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("habitId"), Index("localDate")],
)
@Serializable
data class MoodJournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long? = null,
    @Serializable(with = InstantAsLong::class) val instant: Instant,
    @Serializable(with = LocalDateAsLong::class) val localDate: LocalDate,
    val mood: Int,
    val stress: Int,
    val energy: Int,
    val peakCraving: Int,
    val triggers: List<String> = emptyList(),
    val journalMarkdown: String = "",
)

@Entity(
    tableName = "thought_reframes",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("habitId")],
)
@Serializable
data class ThoughtReframeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long? = null,
    @Serializable(with = InstantAsLong::class) val createdAt: Instant,
    val automaticThought: String,
    val distortion: CognitiveDistortion,
    val counterEvidence: String,
    val rationalReframe: String,
    val timesShown: Int = 0,
    val isFavorite: Boolean = false,
)

@Entity(
    tableName = "panic_sessions",
    foreignKeys = [ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("habitId"), Index("startedAt")],
)
@Serializable
data class PanicSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long? = null,
    @Serializable(with = InstantAsLong::class) val startedAt: Instant,
    @Serializable(with = NullableInstantAsLong::class) val endedAt: Instant? = null,
    val hourOfDay: Int,
    val dayOfWeek: Int,
    val toolsUsed: List<String> = emptyList(),
    val urgeStart: Int? = null,
    val urgeMid: Int? = null,
    val urgeEnd: Int? = null,
    val completedUrgeSurf: Boolean = false,
    val bubblesPopped: Int = 0,
    val breathingSeconds: Int = 0,
    val outcome: PanicOutcome = PanicOutcome.IN_PROGRESS,
    val primaryTrigger: String? = null,
)

@Entity(tableName = "achievements", indices = [Index("category")])
@Serializable
data class AchievementEntity(
    @PrimaryKey val achievementKey: String,
    val category: AchievementCategory,
    val title: String,
    val description: String,
    val shapeKey: String,
    val targetValue: Int,
    val progress: Int = 0,
    @Serializable(with = NullableInstantAsLong::class) val unlockedAt: Instant? = null,
    val sortOrder: Int = 0,
)

@Entity(tableName = "habit_presets")
@Serializable
data class HabitPresetEntity(
    @PrimaryKey val presetKey: String,
    val name: String,
    val iconSymbol: String,
    val defaultDailyCost: Double,
    val defaultDailyMinutes: Int,
    val accentArgb: Int,
    val shapeKey: String,
    val commonTriggers: List<String>,
    val cbtPrompts: List<String>,
    val sortOrder: Int,
)

@Entity(tableName = "recovery_milestones", indices = [Index("presetKey")])
@Serializable
data class RecoveryMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val presetKey: String,
    val afterMinutes: Long,
    val title: String,
    val description: String,
)
