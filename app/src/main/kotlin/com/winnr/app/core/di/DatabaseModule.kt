package com.winnr.app.core.di

import android.content.Context
import androidx.room.Room
import com.winnr.app.core.database.KeystorePassphraseProvider
import com.winnr.app.core.database.WinnrDatabase
import com.winnr.app.core.database.dao.AchievementDao
import com.winnr.app.core.database.dao.HabitDao
import com.winnr.app.core.database.dao.HabitEventDao
import com.winnr.app.core.database.dao.MoodJournalDao
import com.winnr.app.core.database.dao.PanicDao
import com.winnr.app.core.database.dao.PledgeDao
import com.winnr.app.core.database.dao.PresetDao
import com.winnr.app.core.database.dao.StreakDao
import com.winnr.app.core.database.dao.ThoughtReframeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyProvider: KeystorePassphraseProvider,
    ): WinnrDatabase {
        val passphrase = keyProvider.passphraseOrNull()
        val builder = if (passphrase != null) {
            System.loadLibrary("sqlcipher")
            Room.databaseBuilder(context, WinnrDatabase::class.java, WinnrDatabase.ENCRYPTED_NAME)
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
        } else {
            Room.databaseBuilder(context, WinnrDatabase::class.java, WinnrDatabase.PLAIN_NAME)
        }
        return builder.build()
    }

    @Provides fun habitDao(db: WinnrDatabase): HabitDao = db.habitDao()
    @Provides fun streakDao(db: WinnrDatabase): StreakDao = db.streakDao()
    @Provides fun habitEventDao(db: WinnrDatabase): HabitEventDao = db.habitEventDao()
    @Provides fun pledgeDao(db: WinnrDatabase): PledgeDao = db.pledgeDao()
    @Provides fun moodJournalDao(db: WinnrDatabase): MoodJournalDao = db.moodJournalDao()
    @Provides fun thoughtReframeDao(db: WinnrDatabase): ThoughtReframeDao = db.thoughtReframeDao()
    @Provides fun panicDao(db: WinnrDatabase): PanicDao = db.panicDao()
    @Provides fun achievementDao(db: WinnrDatabase): AchievementDao = db.achievementDao()
    @Provides fun presetDao(db: WinnrDatabase): PresetDao = db.presetDao()
}
