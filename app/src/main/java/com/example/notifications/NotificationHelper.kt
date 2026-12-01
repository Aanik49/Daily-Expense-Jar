package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ExpenseJarApplication
import com.example.MainActivity
import com.example.R
import com.example.ui.i18n.stringsForLanguage
import com.example.util.DateUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object NotificationHelper {
    const val CHANNEL_REMINDERS = "daily_expense_jar_reminders"
    const val CHANNEL_BUDGET = "daily_expense_jar_budget"

    private const val REQ_DAILY_REMINDER = 1001
    private const val REQ_WEEKLY_SUMMARY = 1002
    private const val NOTIF_ID_DAILY = 2001
    private const val NOTIF_ID_WEEKLY = 2002
    private const val NOTIF_ID_BUDGET_90 = 2003

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.channel_reminders_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_reminders_desc)
            }
            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET,
                context.getString(R.string.channel_budget_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_budget_desc)
            }
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(budgetChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_DAILY_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun scheduleWeeklySummary(context: Context, enabled: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WeeklySummaryReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_WEEKLY_SUMMARY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val trigger = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY * 7L,
            pendingIntent
        )
    }

    fun showBudget90Warning(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_BUDGET_90,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_BUDGET_90, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun sendTestDailyNotification(context: Context, title: String, isBangla: Boolean) {
        val body = DailyNotificationLines.lineForDate(
            dateInt = DateUtil.todayInt(),
            isBangla = isBangla
        )
        showDailyReminderNow(context = context, title = title, body = body)
    }

    internal fun showDailyReminderNow(context: Context, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_QUICK_ADD, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_DAILY,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DAILY, notification)
        } catch (_: SecurityException) {
        }
    }

    internal fun showWeeklySummaryNow(context: Context, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_WEEKLY,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_WEEKLY, notification)
        } catch (_: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? ExpenseJarApplication
                val prefs = app?.preferencesRepository?.getPreferencesOnce()
                val isBangla = prefs?.isBangla == true
                val strings = stringsForLanguage(prefs?.languageCode ?: "en")
                val dailyLine = DailyNotificationLines.lineForDate(
                    dateInt = DateUtil.todayInt(),
                    isBangla = isBangla
                )
                NotificationHelper.showDailyReminderNow(
                    context = context,
                    title = strings.notifDailyTitle,
                    body = dailyLine
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class WeeklySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? ExpenseJarApplication ?: return@launch
                val prefs = app.preferencesRepository.getPreferencesOnce()
                val strings = stringsForLanguage(prefs.languageCode)
                val today = DateUtil.todayInt()
                val thisWeekStart = DateUtil.addDays(today, -6)
                val lastWeekEnd = DateUtil.addDays(thisWeekStart, -1)
                val lastWeekStart = DateUtil.addDays(lastWeekEnd, -6)

                val thisWeekTotal = app.repository.getTotalInRangeOnce(thisWeekStart, today)
                val lastWeekTotal = app.repository.getTotalInRangeOnce(lastWeekStart, lastWeekEnd)
                val deltaPct = if (lastWeekTotal > 0.0) {
                    ((thisWeekTotal - lastWeekTotal) / lastWeekTotal) * 100.0
                } else {
                    0.0
                }
                val formatted = DateUtil.formatCurrency(
                    thisWeekTotal,
                    prefs.currencySymbol,
                    prefs.useBanglaNumerals
                )
                val body = strings.weeklySummaryBody(formatted, deltaPct, prefs.useBanglaNumerals)
                NotificationHelper.showWeeklySummaryNow(
                    context = context,
                    title = strings.notifWeeklyTitle,
                    body = body
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
