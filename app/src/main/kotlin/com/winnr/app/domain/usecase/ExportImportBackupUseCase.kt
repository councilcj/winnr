package com.winnr.app.domain.usecase

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.winnr.app.core.database.AchievementEntity
import com.winnr.app.core.database.DatabaseSeeder
import com.winnr.app.core.database.HabitEntity
import com.winnr.app.core.database.HabitEventEntity
import com.winnr.app.core.database.MoodJournalEntity
import com.winnr.app.core.database.PanicSessionEntity
import com.winnr.app.core.database.PledgeEntity
import com.winnr.app.core.database.StreakRecordEntity
import com.winnr.app.core.database.ThoughtReframeEntity
import com.winnr.app.core.database.WinnrDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = 1,
    val exportedAt: Long,
    val habits: List<HabitEntity>,
    val streaks: List<StreakRecordEntity>,
    val events: List<HabitEventEntity>,
    val pledges: List<PledgeEntity>,
    val journal: List<MoodJournalEntity>,
    val reframes: List<ThoughtReframeEntity>,
    val panicSessions: List<PanicSessionEntity>,
    val achievements: List<AchievementEntity>,
    /** App settings as plain strings, filled by the Settings feature (Phase 7). */
    val settings: Map<String, String> = emptyMap(),
) {
    companion object { const val FORMAT = "winnr-backup" }
}

data class ImportSummary(val habits: Int, val journalEntries: Int, val settings: Map<String, String>)

class ExportImportBackupUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: WinnrDatabase,
    private val seeder: DatabaseSeeder,
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun exportJson(uri: Uri, settings: Map<String, String> = emptyMap()) = withContext(Dispatchers.IO) {
        val backup = BackupFile(
            exportedAt = System.currentTimeMillis(),
            habits = db.habitDao().getAllOnce(),
            streaks = db.streakDao().getAllOnce(),
            events = db.habitEventDao().getAllOnce(),
            pledges = db.pledgeDao().getAllOnce(),
            journal = db.moodJournalDao().getAllOnce(),
            reframes = db.thoughtReframeDao().getAllOnce(),
            panicSessions = db.panicDao().getAllOnce(),
            achievements = db.achievementDao().getAllOnce(),
            settings = settings,
        )
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.encodeToString(backup).toByteArray(Charsets.UTF_8)) }
            ?: error("Could not open the destination file.")
        db.achievementDao().unlock("community_backup", Instant.now())
    }

    /** Replaces all user data with the backup contents. Throws before touching data if the file is not a Winnr backup. */
    suspend fun importJson(uri: Uri): ImportSummary = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Could not read the selected file.")
        val backup = json.decodeFromString<BackupFile>(text)
        require(backup.format == BackupFile.FORMAT) { "This file is not a Winnr backup." }
        require(backup.version <= 1) { "This backup was made by a newer version of Winnr." }

        db.clearAllTables()
        db.withTransaction {
            seeder.seedIfNeeded()
            db.habitDao().insertAll(backup.habits)
            db.streakDao().insertAll(backup.streaks)
            db.habitEventDao().insertAll(backup.events)
            db.pledgeDao().insertAll(backup.pledges)
            db.moodJournalDao().insertAll(backup.journal)
            db.thoughtReframeDao().insertAll(backup.reframes)
            db.panicDao().insertAll(backup.panicSessions)
            db.achievementDao().insertAll(backup.achievements)
        }
        ImportSummary(backup.habits.size, backup.journal.size, backup.settings)
    }

    /** CSV of the mood/trigger log for spreadsheets. */
    suspend fun exportMoodCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val habits = db.habitDao().getAllOnce().associate { it.id to it.name }
        val zone = ZoneId.systemDefault()
        val csv = buildString {
            appendLine("date,time,habit,mood,stress,energy,peak_craving,triggers,journal")
            for (e in db.moodJournalDao().getAllOnce().sortedBy { it.instant }) {
                val dt = e.instant.atZone(zone)
                appendLine(
                    listOf(
                        dt.toLocalDate().toString(), dt.toLocalTime().withNano(0).toString(),
                        habits[e.habitId] ?: "", e.mood.toString(), e.stress.toString(), e.energy.toString(),
                        e.peakCraving.toString(), e.triggers.joinToString(" "), e.journalMarkdown,
                    ).joinToString(",") { csvCell(it) }
                )
            }
        }
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            ?: error("Could not open the destination file.")
    }

    private fun csvCell(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}
