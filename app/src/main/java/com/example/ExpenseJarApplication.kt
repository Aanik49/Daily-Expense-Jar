package com.example

import android.app.Application
import com.example.data.local.ExpenseJarDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ExpenseRepository
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ExpenseJarApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: ExpenseJarDatabase by lazy {
        ExpenseJarDatabase.getInstance(this)
    }

    val repository: ExpenseRepository by lazy {
        ExpenseRepository(database)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        appScope.launch {
            repository.ensureDefaultCategories()
            val prefs = preferencesRepository.getPreferencesOnce()
            if (prefs.dailyReminderEnabled) {
                NotificationHelper.scheduleDailyReminder(
                    context = this@ExpenseJarApplication,
                    enabled = true,
                    hour = prefs.dailyReminderHour,
                    minute = prefs.dailyReminderMinute
                )
            }
            if (prefs.weeklySummaryEnabled) {
                NotificationHelper.scheduleWeeklySummary(
                    context = this@ExpenseJarApplication,
                    enabled = true
                )
            }
        }
    }
}
