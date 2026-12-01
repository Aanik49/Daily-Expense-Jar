package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.ExpenseJarApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.BudgetCycleCalculator
import com.example.domain.DailySafeSpendStatus
import com.example.ui.i18n.stringsForLanguage
import com.example.util.DateUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QuickAddWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, QuickAddWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgetsNow(context, manager, ids)
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? ExpenseJarApplication ?: return
            val prefs = app.preferencesRepository.getPreferencesOnce()
            val strings = stringsForLanguage(prefs.languageCode)
            val todayInt = DateUtil.todayInt()
            val todayTotal = app.repository.getTotalForDateOnce(todayInt)

            val budgetMonths = app.repository.getAllBudgetMonthsOnce()
            val customStarts = budgetMonths
                .filter { it.salaryStartDateInt > 0 }
                .associate { it.monthKey to it.salaryStartDateInt }
            val customEnds = budgetMonths
                .filter { it.monthEndDateInt > 0 }
                .associate { it.monthKey to it.monthEndDateInt }
            val activeCycle = BudgetCycleCalculator.findCycleForDate(
                dateInt = todayInt,
                defaultSalaryDay = prefs.defaultSalaryDay,
                customStartDates = customStarts,
                defaultMonthEndDay = prefs.defaultMonthEndDay,
                customEndDates = customEnds
            )
            val activeBudget = budgetMonths.firstOrNull { it.monthKey == activeCycle.monthKey }?.overallBudget ?: 0.0
            val allCategories = app.repository.getAllCategoriesOnce().associateBy { it.id }
            val activeCatBudgets = app.repository.getCategoryBudgetsForMonthOnce(activeCycle.monthKey)
            val fixedBudget = activeCatBudgets
                .filter { allCategories[it.categoryId]?.isFixed == true }
                .sumOf { it.amount }
            val cycleExpenses = app.repository.getAllExpensesOnce()
                .filter { activeCycle.contains(it.dateInt) }
            val cycleSpent = cycleExpenses.sumOf { it.amount }
            val flexExpenses = cycleExpenses.filter { allCategories[it.categoryId]?.isFixed != true }
            val flexToday = flexExpenses.filter { it.dateInt == todayInt }.sumOf { it.amount }
            val flexBefore = (flexExpenses.sumOf { it.amount } - flexToday).coerceAtLeast(0.0)
            val remainingDays = BudgetCycleCalculator.remainingDaysInCycle(activeCycle, todayInt)

            val todayFormatted = DateUtil.formatCurrency(
                todayTotal,
                prefs.currencySymbol,
                prefs.useBanglaNumerals
            )
            val daily = BudgetCycleCalculator.calculateDailySafeSpend(
                overallBudget = activeBudget,
                fixedBudget = fixedBudget,
                totalMonthlySpent = cycleSpent,
                flexibleSpentBeforeToday = flexBefore,
                flexibleSpentToday = flexToday,
                remainingDaysIncludingToday = remainingDays
            )
            val statusText = when (daily.status) {
                DailySafeSpendStatus.NO_BUDGET -> strings.tagline
                DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> strings.overBudgetAmountLine(
                    DateUtil.formatCurrency(daily.overMonthlyBudgetAmount, prefs.currencySymbol, prefs.useBanglaNumerals)
                )
                DailySafeSpendStatus.OVER_TODAY_LIMIT -> strings.tomorrowLimitLine(
                    DateUtil.formatCurrency(daily.tomorrowLimit, prefs.currencySymbol, prefs.useBanglaNumerals)
                )
                DailySafeSpendStatus.RED_LOW_REMAINING -> strings.remainForTodayLine(
                    DateUtil.formatCurrency(daily.safeToSpendToday, prefs.currencySymbol, prefs.useBanglaNumerals)
                )
                DailySafeSpendStatus.SAFE,
                DailySafeSpendStatus.ORANGE_CAUTION -> strings.safeToSpendLine(
                    DateUtil.formatCurrency(daily.safeToSpendToday, prefs.currencySymbol, prefs.useBanglaNumerals)
                )
            }

            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_QUICK_ADD, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val quickAddPi = PendingIntent.getActivity(
                context,
                3001,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openHomeIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openHomePi = PendingIntent.getActivity(
                context,
                3002,
                openHomeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_quick_add).apply {
                    setTextViewText(R.id.widget_title, strings.todayTotal)
                    setTextViewText(R.id.widget_today_total, todayFormatted)
                    setTextViewText(R.id.widget_budget_status, statusText)
                    setTextViewText(R.id.widget_add_btn, "+ ${strings.addExpenseTitle}")
                    setOnClickPendingIntent(R.id.widget_add_btn, quickAddPi)
                    setOnClickPendingIntent(R.id.widget_root, openHomePi)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
