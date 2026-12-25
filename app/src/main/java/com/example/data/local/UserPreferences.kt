package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quitsmoke_prefs")

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class AppLanguage(val code: String) { EN("en"), BN("bn") }

data class UserPrefsState(
    val quitStartMs: Long = 0L,
    val streakStartMs: Long = 0L,
    val bestStreakSeconds: Long = 0L,
    val dailyBaselineSticks: Int = 10,
    val selectedBrandId: Long = 1L,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.EN,
    val savingsGoalTitle: String = "New Headphones",
    val savingsGoalAmountBdt: Double = 5000.0,
    val morningReminderEnabled: Boolean = false,
    val eveningReminderEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val initialized: Boolean = false
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val QUIT_START_MS = longPreferencesKey("quit_start_ms")
        val STREAK_START_MS = longPreferencesKey("streak_start_ms")
        val BEST_STREAK_SECONDS = longPreferencesKey("best_streak_seconds")
        val DAILY_BASELINE_STICKS = intPreferencesKey("daily_baseline_sticks")
        val SELECTED_BRAND_ID = longPreferencesKey("selected_brand_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SAVINGS_GOAL_TITLE = stringPreferencesKey("savings_goal_title")
        val SAVINGS_GOAL_AMOUNT_BDT = doublePreferencesKey("savings_goal_amount_bdt")
        val MORNING_REMINDER = booleanPreferencesKey("morning_reminder")
        val EVENING_REMINDER = booleanPreferencesKey("evening_reminder")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val INITIALIZED = booleanPreferencesKey("initialized")
        val BRANDS_V2_SYNCED = booleanPreferencesKey("brands_v2_synced")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { prefs ->
        val now = System.currentTimeMillis()
        UserPrefsState(
            quitStartMs = prefs[Keys.QUIT_START_MS] ?: now,
            streakStartMs = prefs[Keys.STREAK_START_MS] ?: now,
            bestStreakSeconds = prefs[Keys.BEST_STREAK_SECONDS] ?: 0L,
            dailyBaselineSticks = (prefs[Keys.DAILY_BASELINE_STICKS] ?: 10).coerceIn(1, 100),
            selectedBrandId = prefs[Keys.SELECTED_BRAND_ID] ?: 1L,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            language = if (prefs[Keys.LANGUAGE] == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN,
            savingsGoalTitle = prefs[Keys.SAVINGS_GOAL_TITLE] ?: "New Headphones",
            savingsGoalAmountBdt = (prefs[Keys.SAVINGS_GOAL_AMOUNT_BDT] ?: 5000.0).coerceAtLeast(100.0),
            morningReminderEnabled = prefs[Keys.MORNING_REMINDER] ?: false,
            eveningReminderEnabled = prefs[Keys.EVENING_REMINDER] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            initialized = prefs[Keys.INITIALIZED] ?: false
        )
    }

    suspend fun ensureInitialized() {
        val current = context.dataStore.data.first()
        if (current[Keys.INITIALIZED] != true) {
            val now = System.currentTimeMillis()
            context.dataStore.edit { prefs ->
                prefs[Keys.QUIT_START_MS] = now
                prefs[Keys.STREAK_START_MS] = now
                prefs[Keys.BEST_STREAK_SECONDS] = 0L
                prefs[Keys.DAILY_BASELINE_STICKS] = 10
                prefs[Keys.SELECTED_BRAND_ID] = 1L
                prefs[Keys.THEME_MODE] = ThemeMode.LIGHT.name
                prefs[Keys.LANGUAGE] = AppLanguage.EN.code
                prefs[Keys.SAVINGS_GOAL_TITLE] = "New Headphones"
                prefs[Keys.SAVINGS_GOAL_AMOUNT_BDT] = 5000.0
                prefs[Keys.INITIALIZED] = true
            }
        }
    }

    suspend fun isBrandsV2Synced(): Boolean {
        return context.dataStore.data.first()[Keys.BRANDS_V2_SYNCED] == true
    }

    suspend fun markBrandsV2Synced() {
        context.dataStore.edit { prefs ->
            prefs[Keys.BRANDS_V2_SYNCED] = true
        }
    }

    suspend fun setQuitStartMs(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIT_START_MS] = timestampMs
            if ((prefs[Keys.STREAK_START_MS] ?: 0L) < timestampMs) {
                prefs[Keys.STREAK_START_MS] = timestampMs
            }
        }
    }

    suspend fun gentleResetStreak(nowMs: Long, currentStreakSeconds: Long) {
        context.dataStore.edit { prefs ->
            val prevBest = prefs[Keys.BEST_STREAK_SECONDS] ?: 0L
            if (currentStreakSeconds > prevBest) {
                prefs[Keys.BEST_STREAK_SECONDS] = currentStreakSeconds
            }
            prefs[Keys.STREAK_START_MS] = nowMs
        }
    }

    suspend fun updateBestStreak(seconds: Long) {
        context.dataStore.edit { prefs ->
            val prev = prefs[Keys.BEST_STREAK_SECONDS] ?: 0L
            if (seconds > prev) {
                prefs[Keys.BEST_STREAK_SECONDS] = seconds
            }
        }
    }

    suspend fun setDailyBaselineSticks(sticks: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_BASELINE_STICKS] = sticks.coerceIn(1, 100)
        }
    }

    suspend fun setSelectedBrandId(brandId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_BRAND_ID] = brandId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setSavingsGoal(title: String, amountBdt: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVINGS_GOAL_TITLE] = title.trim().ifEmpty { "Personal Goal" }
            prefs[Keys.SAVINGS_GOAL_AMOUNT_BDT] = amountBdt.coerceAtLeast(100.0)
        }
    }

    suspend fun setMorningReminder(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MORNING_REMINDER] = enabled
        }
    }

    suspend fun setEveningReminder(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EVENING_REMINDER] = enabled
        }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAPTIC_FEEDBACK] = enabled
        }
    }

    suspend fun restoreFromBackup(state: UserPrefsState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIT_START_MS] = state.quitStartMs
            prefs[Keys.STREAK_START_MS] = state.streakStartMs
            prefs[Keys.BEST_STREAK_SECONDS] = state.bestStreakSeconds
            prefs[Keys.DAILY_BASELINE_STICKS] = state.dailyBaselineSticks.coerceIn(1, 100)
            prefs[Keys.SELECTED_BRAND_ID] = state.selectedBrandId
            prefs[Keys.THEME_MODE] = state.themeMode.name
            prefs[Keys.LANGUAGE] = state.language.code
            prefs[Keys.SAVINGS_GOAL_TITLE] = state.savingsGoalTitle
            prefs[Keys.SAVINGS_GOAL_AMOUNT_BDT] = state.savingsGoalAmountBdt.coerceAtLeast(100.0)
            prefs[Keys.MORNING_REMINDER] = state.morningReminderEnabled
            prefs[Keys.EVENING_REMINDER] = state.eveningReminderEnabled
            prefs[Keys.HAPTIC_FEEDBACK] = state.hapticFeedbackEnabled
            prefs[Keys.INITIALIZED] = true
        }
    }
}
