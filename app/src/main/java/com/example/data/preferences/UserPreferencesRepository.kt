package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daily_expense_jar_prefs"
)

data class UserPreferences(
    val hasSelectedLanguage: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val languageCode: String = "en",
    val useBanglaNumerals: Boolean = false,
    val currencySymbol: String = "৳",
    val themeMode: String = "system", // "system", "light", "dark"
    val defaultSalaryDay: Int = 1,
    val defaultMonthEndDay: Int = 0, // 0 = Auto (day before next salary day), 1..31 = explicit end day
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 30,
    val weeklySummaryEnabled: Boolean = false,
    val budgetWarningNotifiedMonthKey: String = ""
) {
    val isBangla: Boolean get() = languageCode == "bn"
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val HAS_SELECTED_LANGUAGE = booleanPreferencesKey("has_selected_language")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val USE_BANGLA_NUMERALS = booleanPreferencesKey("use_bangla_numerals")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_SALARY_DAY = intPreferencesKey("default_salary_day")
        val DEFAULT_MONTH_END_DAY = intPreferencesKey("default_month_end_day")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val WEEKLY_SUMMARY_ENABLED = booleanPreferencesKey("weekly_summary_enabled")
        val BUDGET_WARNING_MONTH = stringPreferencesKey("budget_warning_month")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANGUAGE] ?: false,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            useBanglaNumerals = prefs[Keys.USE_BANGLA_NUMERALS] ?: false,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "৳",
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            defaultSalaryDay = (prefs[Keys.DEFAULT_SALARY_DAY] ?: 1).coerceIn(1, 31),
            defaultMonthEndDay = (prefs[Keys.DEFAULT_MONTH_END_DAY] ?: 0).coerceIn(0, 31),
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 20,
            dailyReminderMinute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 30,
            weeklySummaryEnabled = prefs[Keys.WEEKLY_SUMMARY_ENABLED] ?: false,
            budgetWarningNotifiedMonthKey = prefs[Keys.BUDGET_WARNING_MONTH] ?: ""
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setLanguage(languageCode: String, useBanglaNumerals: Boolean? = null) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
            prefs[Keys.HAS_SELECTED_LANGUAGE] = true
            if (useBanglaNumerals != null) {
                prefs[Keys.USE_BANGLA_NUMERALS] = useBanglaNumerals
            }
        }
    }

    suspend fun setUseBanglaNumerals(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.USE_BANGLA_NUMERALS] = enabled }
    }

    suspend fun completeOnboarding() {
        context.userPreferencesDataStore.edit {
            it[Keys.HAS_SELECTED_LANGUAGE] = true
            it[Keys.HAS_COMPLETED_ONBOARDING] = true
        }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.userPreferencesDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setThemeMode(mode: String) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setDefaultSalaryDay(day: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_SALARY_DAY] = day.coerceIn(1, 31) }
    }

    suspend fun setDefaultMonthEndDay(day: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_MONTH_END_DAY] = day.coerceIn(0, 31) }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.DAILY_REMINDER_ENABLED] = enabled
            it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setWeeklySummaryEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.WEEKLY_SUMMARY_ENABLED] = enabled }
    }

    suspend fun markBudgetWarningNotified(monthKey: String) {
        context.userPreferencesDataStore.edit { it[Keys.BUDGET_WARNING_MONTH] = monthKey }
    }
}
