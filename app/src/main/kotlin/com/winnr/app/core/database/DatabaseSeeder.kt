package com.winnr.app.core.database

import com.winnr.app.core.database.dao.AchievementDao
import com.winnr.app.core.database.dao.PresetDao
import javax.inject.Inject
import javax.inject.Singleton

/** Idempotent first-launch seeding of presets, recovery timelines and achievements. Safe to call every start. */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val presetDao: PresetDao,
    private val achievementDao: AchievementDao,
) {
    suspend fun seedIfNeeded() {
        val (presets, milestones) = SeedData.presetBundle()
        if (presetDao.presetCount() < presets.size) presetDao.upsertPresets(presets)
        if (presetDao.milestoneCount() != milestones.size) {
            presetDao.deleteAllMilestones()
            presetDao.insertMilestones(milestones)
        }
        // IGNORE keeps existing progress/unlock state while adding any achievements introduced by app updates.
        achievementDao.insertIgnore(SeedData.achievements())
    }
}
