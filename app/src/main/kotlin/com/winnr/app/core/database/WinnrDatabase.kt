package com.winnr.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.winnr.app.core.database.dao.AchievementDao
import com.winnr.app.core.database.dao.HabitDao
import com.winnr.app.core.database.dao.HabitEventDao
import com.winnr.app.core.database.dao.MoodJournalDao
import com.winnr.app.core.database.dao.PanicDao
import com.winnr.app.core.database.dao.PledgeDao
import com.winnr.app.core.database.dao.PresetDao
import com.winnr.app.core.database.dao.StreakDao
import com.winnr.app.core.database.dao.ThoughtReframeDao

@Database(
    entities = [
        HabitEntity::class,
        StreakRecordEntity::class,
        HabitEventEntity::class,
        PledgeEntity::class,
        MoodJournalEntity::class,
        ThoughtReframeEntity::class,
        PanicSessionEntity::class,
        AchievementEntity::class,
        HabitPresetEntity::class,
        RecoveryMilestoneEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class WinnrDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun streakDao(): StreakDao
    abstract fun habitEventDao(): HabitEventDao
    abstract fun pledgeDao(): PledgeDao
    abstract fun moodJournalDao(): MoodJournalDao
    abstract fun thoughtReframeDao(): ThoughtReframeDao
    abstract fun panicDao(): PanicDao
    abstract fun achievementDao(): AchievementDao
    abstract fun presetDao(): PresetDao

    companion object {
        const val PLAIN_NAME = "winnr.db"
        const val ENCRYPTED_NAME = "winnr_encrypted.db"
    }
}
