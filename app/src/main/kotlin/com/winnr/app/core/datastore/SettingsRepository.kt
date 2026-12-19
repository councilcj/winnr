package com.winnr.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.winnr.app.core.designsystem.WinnrPalette
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

enum class DarkModePref { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val palette: WinnrPalette = WinnrPalette.EMERALD_RESOLVE,
    val useDynamicColor: Boolean = false,
    val darkMode: DarkModePref = DarkModePref.DARK,
    val pureBlack: Boolean = true,
    val secureScreen: Boolean = false,
    val biometricLock: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val panicSoundEnabled: Boolean = true,
    val launcherAlias: String = "winnr",
    val cardLayoutGrid: Boolean = false,
    val focusMode: Boolean = false,
    val morningReminderEnabled: Boolean = true,
    val morningReminderMinute: Int = 8 * 60,
    val eveningReminderEnabled: Boolean = true,
    val eveningReminderMinute: Int = 21 * 60,
    val dangerWindowEnabled: Boolean = false,
    val dangerWindowHour: Int = 22,
    val supportContactName: String = "",
    val supportContactPhone: String = "",
    val onboardingComplete: Boolean = false,
)

private val Context.settingsStore by preferencesDataStore(name = "winnr_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private object K {
        val palette = stringPreferencesKey("palette")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val darkMode = stringPreferencesKey("dark_mode")
        val pureBlack = booleanPreferencesKey("pure_black")
        val secure = booleanPreferencesKey("secure_screen")
        val biometric = booleanPreferencesKey("biometric_lock")
        val haptics = booleanPreferencesKey("haptics")
        val panicSound = booleanPreferencesKey("panic_sound")
        val alias = stringPreferencesKey("launcher_alias")
        val grid = booleanPreferencesKey("card_grid")
        val focus = booleanPreferencesKey("focus_mode")
        val morningOn = booleanPreferencesKey("morning_on")
        val morningMin = intPreferencesKey("morning_min")
        val eveningOn = booleanPreferencesKey("evening_on")
        val eveningMin = intPreferencesKey("evening_min")
        val dangerOn = booleanPreferencesKey("danger_on")
        val dangerHour = intPreferencesKey("danger_hour")
        val supportName = stringPreferencesKey("support_name")
        val supportPhone = stringPreferencesKey("support_phone")
        val onboarding = booleanPreferencesKey("onboarding_complete")
    }

    val settings: Flow<AppSettings> = context.settingsStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            palette = this[K.palette]?.let { runCatching { WinnrPalette.valueOf(it) }.getOrNull() } ?: d.palette,
            useDynamicColor = this[K.dynamic] ?: d.useDynamicColor,
            darkMode = this[K.darkMode]?.let { runCatching { DarkModePref.valueOf(it) }.getOrNull() } ?: d.darkMode,
            pureBlack = this[K.pureBlack] ?: d.pureBlack,
            secureScreen = this[K.secure] ?: d.secureScreen,
            biometricLock = this[K.biometric] ?: d.biometricLock,
            hapticsEnabled = this[K.haptics] ?: d.hapticsEnabled,
            panicSoundEnabled = this[K.panicSound] ?: d.panicSoundEnabled,
            launcherAlias = this[K.alias] ?: d.launcherAlias,
            cardLayoutGrid = this[K.grid] ?: d.cardLayoutGrid,
            focusMode = this[K.focus] ?: d.focusMode,
            morningReminderEnabled = this[K.morningOn] ?: d.morningReminderEnabled,
            morningReminderMinute = this[K.morningMin] ?: d.morningReminderMinute,
            eveningReminderEnabled = this[K.eveningOn] ?: d.eveningReminderEnabled,
            eveningReminderMinute = this[K.eveningMin] ?: d.eveningReminderMinute,
            dangerWindowEnabled = this[K.dangerOn] ?: d.dangerWindowEnabled,
            dangerWindowHour = this[K.dangerHour] ?: d.dangerWindowHour,
            supportContactName = this[K.supportName] ?: d.supportContactName,
            supportContactPhone = this[K.supportPhone] ?: d.supportContactPhone,
            onboardingComplete = this[K.onboarding] ?: d.onboardingComplete,
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: AppSettings) {
        this[K.palette] = s.palette.name
        this[K.dynamic] = s.useDynamicColor
        this[K.darkMode] = s.darkMode.name
        this[K.pureBlack] = s.pureBlack
        this[K.secure] = s.secureScreen
        this[K.biometric] = s.biometricLock
        this[K.haptics] = s.hapticsEnabled
        this[K.panicSound] = s.panicSoundEnabled
        this[K.alias] = s.launcherAlias
        this[K.grid] = s.cardLayoutGrid
        this[K.focus] = s.focusMode
        this[K.morningOn] = s.morningReminderEnabled
        this[K.morningMin] = s.morningReminderMinute
        this[K.eveningOn] = s.eveningReminderEnabled
        this[K.eveningMin] = s.eveningReminderMinute
        this[K.dangerOn] = s.dangerWindowEnabled
        this[K.dangerHour] = s.dangerWindowHour
        this[K.supportName] = s.supportContactName
        this[K.supportPhone] = s.supportContactPhone
        this[K.onboarding] = s.onboardingComplete
    }
}
