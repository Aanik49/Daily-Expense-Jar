package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.util.DateUtil
import kotlin.math.abs
import kotlin.math.roundToInt

data class AppStrings(
    val isBangla: Boolean,
    val appName: String,
    val tagline: String,
    val privacyMessage: String,
    // Splash / Language Select
    val chooseLanguageTitle: String,
    val chooseLanguageSubtitle: String,
    val banglaNumeralsOption: String,
    val banglaNumeralsPreview: String,
    val continueBtn: String,
    // Onboarding
    val skipBtn: String,
    val nextBtn: String,
    val startTrackingBtn: String,
    val onboard1Title: String,
    val onboard1Body: String,
    val onboard2Title: String,
    val onboard2Body: String,
    val onboard3Title: String,
    val onboard3Body: String,
    val setFirstBudgetOptional: String,
    val monthlyBudgetHint: String,
    val salaryStartDayLabel: String,
    val monthEndDayLabel: String,
    // Navigation
    val navHome: String,
    val navMonthly: String,
    val navBudget: String,
    val navReports: String,
    // Home
    val goodMorning: String,
    val goodAfternoon: String,
    val goodEvening: String,
    val todayTotal: String,
    val tapToAddTitle: String,
    val tapToAddHint: String,
    val todayEntries: String,
    val viewAll: String,
    val noExpensesToday: String,
    val noExpensesTodaySub: String,
    val setBudgetCta: String,
    val safeTodayLabel: String,
    val spendCarefullyTodayLabel: String,
    val remainForTodayLabel: String,
    val todayLimitLabel: String,
    val fixedCategoryLabel: String,
    val flexibleCategoryLabel: String,
    val fixedCategoryHint: String,
    val thisMonthLabel: String,
    val addTileLabel: String,
    val lastEntryPrefix: String,
    val switchThemeDesc: String,
    val streakDayLabel: String,
    val daysLabel: String,
    // Add Expense
    val addExpenseTitle: String,
    val editExpenseTitle: String,
    val notePlaceholder: String,
    val todayLabel: String,
    val yesterdayLabel: String,
    val saveBtn: String,
    val updateBtn: String,
    val enterAmountHint: String,
    val expenseSavedMsg: String,
    val expenseUpdatedMsg: String,
    // Daily View
    val dailyTitle: String,
    val swipeToDeleteHint: String,
    val expenseDeletedMsg: String,
    val undoBtn: String,
    val noExpensesOnDay: String,
    // Monthly View
    val monthlyTitle: String,
    val monthTotal: String,
    val dailyAverage: String,
    val calendarTitle: String,
    val spendingByCategory: String,
    val top3Categories: String,
    val noExpensesThisMonth: String,
    val tapDayToInspect: String,
    // Budget Screen
    val budgetTitle: String,
    val editBudgetBtn: String,
    val copyLastMonthBtn: String,
    val copiedLastMonthMsg: String,
    val noLastMonthBudgetMsg: String,
    val overallBudgetLabel: String,
    val categoryBudgetsLabel: String,
    val budgetHistoryLabel: String,
    val withinBudget: String,
    val nearLimitFriendly: String,
    val overLimitFriendly: String,
    val onTrackFriendly: String,
    val salaryCycleLabel: String,
    val changeCycleBtn: String,
    val changeMonthEndBtn: String,
    val editCycleDialogTitle: String,
    val editMonthEndDialogTitle: String,
    val cycleStartDateLabel: String,
    val cycleEndDateLabel: String,
    val autoOptionLabel: String,
    val resetToAutoBtn: String,
    val invalidEndDateMsg: String,
    val cycleHelperText: String,
    val spentLabel: String,
    val ofLabel: String,
    val noBudgetSetTitle: String,
    val noBudgetSetBody: String,
    // Reports
    val reportsTitle: String,
    val monthEndForecastTitle: String,
    val predictedSurplusLabel: String,
    val predictedDeficitLabel: String,
    val predictedOnTargetLabel: String,
    val finalSurplusLabel: String,
    val finalDeficitLabel: String,
    val dailyForecastBadge: String,
    val finalResultBadge: String,
    val flexBurnRateLabel: String,
    val targetPaceLabel: String,
    val projectedTotalLabel: String,
    val budgetTargetMarkerLabel: String,
    val sixMonthTrend: String,
    val vsLastMonth: String,
    val streakAndBadges: String,
    val currentStreakLabel: String,
    val longestStreakLabel: String,
    val badge7Days: String,
    val badge30Days: String,
    val badge100Days: String,
    val monthlyWrapUpTitle: String,
    val shareAsImageBtn: String,
    val exportCsvBtn: String,
    val exportSuccessMsg: String,
    val topCategoryLabel: String,
    val transactionsLabel: String,
    // Categories
    val categoriesTitle: String,
    val addCategoryBtn: String,
    val editCategoryTitle: String,
    val categoryNameEn: String,
    val categoryNameBn: String,
    val pickIconLabel: String,
    val pickColorLabel: String,
    val hiddenLabel: String,
    val showBtn: String,
    val hideBtn: String,
    val cancelBtn: String,
    val deleteBtn: String,
    // Settings
    val settingsTitle: String,
    val languageLabel: String,
    val numeralsLabel: String,
    val currencyLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val defaultSalaryDayLabel: String,
    val defaultMonthEndDayLabel: String,
    val monthEndDayHelperText: String,
    val remindersSection: String,
    val dailyReminderTitle: String,
    val dailyReminderDesc: String,
    val reminderTimeLabel: String,
    val todaysNotificationLineLabel: String,
    val sendTestNotifBtn: String,
    val testNotifSentMsg: String,
    val weeklySummaryTitle: String,
    val weeklySummaryDesc: String,
    val backupSection: String,
    val backupJsonBtn: String,
    val restoreJsonBtn: String,
    val backupSuccessMsg: String,
    val restoreSuccessMsg: String,
    val manageCategoriesTitle: String,
    val manageCategoriesSub: String,
    // Notifications
    val notifDailyTitle: String,
    val notifDailyBody: String,
    val notifBudgetWarningTitle: String,
    val notifWeeklyTitle: String
) {
    fun leftForDaysText(
        remainingFormatted: String,
        remainingDays: Int,
        isOver: Boolean,
        overFormatted: String,
        useBanglaNumerals: Boolean
    ): String {
        val daysStr = DateUtil.toLocalizedDigits(remainingDays.toString(), useBanglaNumerals)
        return if (!isOver) {
            if (isBangla) {
                "$daysStr দিনের জন্য বাকি আছে $remainingFormatted"
            } else {
                "You have $remainingFormatted left for $daysStr days"
            }
        } else {
            if (isBangla) {
                if (remainingDays > 0) {
                    "এই চক্রে আরও $daysStr দিন বাকি — যেকোনো সময় বাজেট সমন্বয় করুন"
                } else {
                    "বাজেট চক্র শেষ হয়েছে — যেকোনো সময় সমন্বয় করুন"
                }
            } else {
                if (remainingDays > 0) {
                    "$daysStr days left in this cycle — adjust anytime"
                } else {
                    "Budget cycle ended — adjust anytime"
                }
            }
        }
    }

    fun safeToSpendLine(amountFormatted: String): String {
        return if (isBangla) {
            "আজ নিরাপদ খরচ: $amountFormatted"
        } else {
            "Safe to spend today: $amountFormatted"
        }
    }

    fun spendCarefullyLine(amountFormatted: String): String {
        return if (isBangla) {
            "আজ সাবধানে খরচ করুন: $amountFormatted"
        } else {
            "Spend carefully today: $amountFormatted"
        }
    }

    fun overBudgetAmountLine(overFormatted: String): String {
        return if (isBangla) {
            "$overFormatted বাজেটের বেশি"
        } else {
            "$overFormatted over budget"
        }
    }

    fun remainForTodayLine(amountFormatted: String): String {
        return if (isBangla) {
            "আজকের বাকি $amountFormatted"
        } else {
            "Remain for today $amountFormatted"
        }
    }

    fun remainForTodayDetail(
        remainingPercent: Int,
        todayLimitFormatted: String,
        useBanglaNumerals: Boolean
    ): String {
        val pct = DateUtil.toLocalizedDigits(remainingPercent.toString(), useBanglaNumerals)
        return if (isBangla) {
            "আজকের সীমা $todayLimitFormatted-এর $pct% বাকি"
        } else {
            "$pct% of $todayLimitFormatted today's limit"
        }
    }

    fun tomorrowLimitLine(amountFormatted: String): String {
        return if (isBangla) {
            "আগামীকালের সীমা হবে $amountFormatted"
        } else {
            "Tomorrow's limit will be $amountFormatted"
        }
    }

    fun todayLimitCaption(
        todayLimitFormatted: String,
        flexSpentTodayFormatted: String
    ): String {
        return if (isBangla) {
            "আজকের সীমা: $todayLimitFormatted • আজ খরচ: $flexSpentTodayFormatted"
        } else {
            "Today's limit: $todayLimitFormatted • Spent today: $flexSpentTodayFormatted"
        }
    }

    fun flexiblePoolLine(
        flexibleBudgetFormatted: String,
        fixedBudgetFormatted: String
    ): String {
        return if (isBangla) {
            "নমনীয় বাজেট: $flexibleBudgetFormatted (ফিক্সড: $fixedBudgetFormatted)"
        } else {
            "Flexible pool: $flexibleBudgetFormatted (Fixed: $fixedBudgetFormatted)"
        }
    }

    fun budgetWarningBody(remainingFormatted: String, remainingDays: Int, useBanglaNumerals: Boolean): String {
        val daysStr = DateUtil.toLocalizedDigits(remainingDays.toString(), useBanglaNumerals)
        return if (isBangla) {
            "আপনি মাসিক বাজেটের ৯০% ব্যবহার করেছেন। $daysStr দিনের জন্য বাকি $remainingFormatted।"
        } else {
            "You're close to your monthly limit — $remainingFormatted left for $daysStr days."
        }
    }

    fun monthComparisonLine(deltaPercent: Double, useBanglaNumerals: Boolean): String {
        val pct = DateUtil.toLocalizedDigits(abs(deltaPercent).roundToInt().toString(), useBanglaNumerals)
        return when {
            deltaPercent < -1.0 -> if (isBangla) "গত মাসের চেয়ে $pct% কম খরচ" else "$pct% less than last month"
            deltaPercent > 1.0 -> if (isBangla) "গত মাসের চেয়ে $pct% বেশি খরচ" else "$pct% more than last month"
            else -> if (isBangla) "গত মাসের প্রায় সমান খরচ" else "About the same as last month"
        }
    }

    fun dayProgressBadge(elapsedDays: Int, totalDays: Int, useBanglaNumerals: Boolean): String {
        val e = DateUtil.toLocalizedDigits(elapsedDays.toString(), useBanglaNumerals)
        val t = DateUtil.toLocalizedDigits(totalDays.toString(), useBanglaNumerals)
        return if (isBangla) "দিন $e / $t" else "Day $e of $t"
    }

    fun perDayShort(amountFormatted: String): String {
        return if (isBangla) "$amountFormatted/দিন" else "$amountFormatted/day"
    }

    fun compactFlexBurnLine(burnFormatted: String): String {
        return if (isBangla) "দৈনিক নমনীয়: $burnFormatted/দিন" else "Flex burn: $burnFormatted/day"
    }

    fun forecastSummaryLine(
        burnFormatted: String,
        fixedFormatted: String,
        hasFixed: Boolean,
        isCompleted: Boolean
    ): String {
        return if (isCompleted) {
            if (isBangla) {
                "এই বাজেট চক্র শেষ — চূড়ান্ত মোট খরচের হিসাব দেখানো হচ্ছে।"
            } else {
                "Budget cycle completed — showing final month-end balance."
            }
        } else if (hasFixed) {
            if (isBangla) {
                "প্রতিদিন $burnFormatted নমনীয় খরচ ও $fixedFormatted ফিক্সড খরচ ধরে প্রতিদিন আপডেট হয়।"
            } else {
                "Based on $burnFormatted/day non-fixed burn + $fixedFormatted fixed costs • updates daily."
            }
        } else {
            if (isBangla) {
                "প্রতিদিন $burnFormatted নমনীয় খরচের হার অনুযায়ী হিসাব — প্রতিদিন আপডেট হয়।"
            } else {
                "Projected from $burnFormatted/day non-fixed burn rate • updates daily."
            }
        }
    }

    fun weeklySummaryBody(
        thisWeekFormatted: String,
        deltaPercent: Double,
        useBanglaNumerals: Boolean
    ): String {
        val pct = DateUtil.toLocalizedDigits(abs(deltaPercent).roundToInt().toString(), useBanglaNumerals)
        return when {
            deltaPercent < -1.0 -> if (isBangla) {
                "এই সপ্তাহে খরচ $thisWeekFormatted, গত সপ্তাহের চেয়ে $pct% কম"
            } else {
                "You spent $thisWeekFormatted this week, $pct% less than last week"
            }
            deltaPercent > 1.0 -> if (isBangla) {
                "এই সপ্তাহে খরচ $thisWeekFormatted, গত সপ্তাহের চেয়ে $pct% বেশি"
            } else {
                "You spent $thisWeekFormatted this week, $pct% more than last week"
            }
            else -> if (isBangla) {
                "এই সপ্তাহে মোট খরচ হয়েছে $thisWeekFormatted"
            } else {
                "You spent $thisWeekFormatted this week"
            }
        }
    }
}

val EnglishStrings = AppStrings(
    isBangla = false,
    appName = "Daily Expense Jar",
    tagline = "Log your spending in 3 seconds. Know where your money goes.",
    privacyMessage = "Your data stays on your phone",
    chooseLanguageTitle = "Welcome to Daily Expense Jar",
    chooseLanguageSubtitle = "Choose your preferred language to start tracking offline.",
    banglaNumeralsOption = "Show Bangla numerals (১২৩)",
    banglaNumeralsPreview = "Example: ৳১,৫০০",
    continueBtn = "Continue",
    skipBtn = "Skip",
    nextBtn = "Next",
    startTrackingBtn = "Start Tracking",
    onboard1Title = "Log in 3 Seconds",
    onboard1Body = "Tap a category, type an amount, and save. Built for daily cash habits like tea, transport, and groceries.",
    onboard2Title = "Calm Monthly Control",
    onboard2Body = "Set your monthly budget & salary day to see your safe-to-spend amount every single day.",
    onboard3Title = "100% Offline & Private",
    onboard3Body = "No account or sign-up needed. Everything lives safely on your phone.",
    setFirstBudgetOptional = "Set your first monthly budget (optional)",
    monthlyBudgetHint = "e.g. 15000",
    salaryStartDayLabel = "Salary Day",
    monthEndDayLabel = "Month End Day",
    navHome = "Home",
    navMonthly = "Monthly",
    navBudget = "Budget",
    navReports = "Reports",
    goodMorning = "Good morning",
    goodAfternoon = "Good afternoon",
    goodEvening = "Good evening",
    todayTotal = "Today's Spending",
    tapToAddTitle = "Quick Add Expense",
    tapToAddHint = "Tap any category to log",
    todayEntries = "Today's Entries",
    viewAll = "Daily List",
    noExpensesToday = "No expenses logged today",
    noExpensesTodaySub = "Tap any category above to drop your first coin in the jar.",
    setBudgetCta = "Set a monthly budget to see daily safe-to-spend",
    safeTodayLabel = "Safe to spend today",
    spendCarefullyTodayLabel = "Spend carefully today",
    remainForTodayLabel = "Remain for today",
    todayLimitLabel = "Today's limit",
    fixedCategoryLabel = "Fixed",
    flexibleCategoryLabel = "Flexible",
    fixedCategoryHint = "Excluded from daily safe-to-spend (e.g., rent, bills)",
    thisMonthLabel = "This month",
    addTileLabel = "+ Add",
    lastEntryPrefix = "Last",
    switchThemeDesc = "Switch theme",
    streakDayLabel = "day streak",
    daysLabel = "days",
    addExpenseTitle = "Add Expense",
    editExpenseTitle = "Edit Expense",
    notePlaceholder = "Add a short note (optional)",
    todayLabel = "Today",
    yesterdayLabel = "Yesterday",
    saveBtn = "Save",
    updateBtn = "Update",
    enterAmountHint = "Enter amount",
    expenseSavedMsg = "Added to your jar",
    expenseUpdatedMsg = "Expense updated",
    dailyTitle = "Daily Expenses",
    swipeToDeleteHint = "Swipe left to delete • Tap to edit",
    expenseDeletedMsg = "Expense removed",
    undoBtn = "Undo",
    noExpensesOnDay = "Nothing logged on this day",
    monthlyTitle = "Monthly Summary",
    monthTotal = "Month Total",
    dailyAverage = "Daily Average",
    calendarTitle = "Daily Calendar",
    spendingByCategory = "Spending by Category",
    top3Categories = "Top 3 Categories",
    noExpensesThisMonth = "No expenses in this budget month yet",
    tapDayToInspect = "Tap any day to see its entries",
    budgetTitle = "Monthly Budget",
    editBudgetBtn = "Edit Budget",
    copyLastMonthBtn = "Copy Last Month",
    copiedLastMonthMsg = "Copied last month's budget",
    noLastMonthBudgetMsg = "No budget found for last month",
    overallBudgetLabel = "Overall Monthly Budget",
    categoryBudgetsLabel = "Category Budgets",
    budgetHistoryLabel = "Budget History",
    withinBudget = "Within budget",
    nearLimitFriendly = "You're close to your limit",
    overLimitFriendly = "Slightly above target",
    onTrackFriendly = "You're right on track",
    salaryCycleLabel = "Budget Cycle",
    changeCycleBtn = "Salary Day",
    changeMonthEndBtn = "Month End Date",
    editCycleDialogTitle = "Month Salary Date",
    editMonthEndDialogTitle = "Month End Date",
    cycleStartDateLabel = "Cycle starts on",
    cycleEndDateLabel = "Cycle ends on",
    autoOptionLabel = "Auto",
    resetToAutoBtn = "Reset to Auto",
    invalidEndDateMsg = "Month end date must be on or after salary day",
    cycleHelperText = "Each budget month runs from its salary start date to its month end date.",
    spentLabel = "Spent",
    ofLabel = "of",
    noBudgetSetTitle = "Plan your monthly jar",
    noBudgetSetBody = "Set an overall budget and optional category limits to unlock your daily safe-to-spend guide.",
    reportsTitle = "Reports & Wrap-up",
    monthEndForecastTitle = "Month-End Forecast",
    predictedSurplusLabel = "Predicted Surplus",
    predictedDeficitLabel = "Predicted Deficit",
    predictedOnTargetLabel = "On Budget Target",
    finalSurplusLabel = "Final Surplus",
    finalDeficitLabel = "Final Deficit",
    dailyForecastBadge = "Daily Forecast",
    finalResultBadge = "Final Result",
    flexBurnRateLabel = "Flex Burn / Day",
    targetPaceLabel = "Target Pace",
    projectedTotalLabel = "Projected Total",
    budgetTargetMarkerLabel = "Budget",
    sixMonthTrend = "6-Month Spending Trend",
    vsLastMonth = "Compared to Last Month",
    streakAndBadges = "Logging Streak & Badges",
    currentStreakLabel = "Current Streak",
    longestStreakLabel = "Best Streak",
    badge7Days = "7 Days",
    badge30Days = "30 Days",
    badge100Days = "100 Days",
    monthlyWrapUpTitle = "Monthly Wrap-up Card",
    shareAsImageBtn = "Share as Image",
    exportCsvBtn = "Export CSV",
    exportSuccessMsg = "Exported successfully",
    topCategoryLabel = "Top Category",
    transactionsLabel = "Entries",
    categoriesTitle = "Manage Categories",
    addCategoryBtn = "Add Category",
    editCategoryTitle = "Edit Category",
    categoryNameEn = "Name (English)",
    categoryNameBn = "Name (Bangla - optional)",
    pickIconLabel = "Choose Icon",
    pickColorLabel = "Choose Color",
    hiddenLabel = "Hidden",
    showBtn = "Show",
    hideBtn = "Hide",
    cancelBtn = "Cancel",
    deleteBtn = "Delete",
    settingsTitle = "Settings",
    languageLabel = "Language",
    numeralsLabel = "Bangla Numerals (০১২৩)",
    currencyLabel = "Currency Symbol",
    themeLabel = "Appearance",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    defaultSalaryDayLabel = "Default Salary Day",
    defaultMonthEndDayLabel = "Default Month End Day",
    monthEndDayHelperText = "Auto ends the day before next salary day, or pick a fixed day (1–31).",
    remindersSection = "Reminders",
    dailyReminderTitle = "Daily Evening Reminder",
    dailyReminderDesc = "A fresh reminder line every day to log your spending",
    reminderTimeLabel = "Reminder Time",
    todaysNotificationLineLabel = "Today's notification line",
    sendTestNotifBtn = "Send Test Notification",
    testNotifSentMsg = "Today's notification sent",
    weeklySummaryTitle = "Weekly Summary",
    weeklySummaryDesc = "Weekly spending digest compared to last week",
    backupSection = "Offline Backup",
    backupJsonBtn = "Backup Data",
    restoreJsonBtn = "Restore Backup",
    backupSuccessMsg = "Backup saved to your device",
    restoreSuccessMsg = "Backup restored successfully",
    manageCategoriesTitle = "Categories & Icons",
    manageCategoriesSub = "Add custom categories, reorder, or hide",
    notifDailyTitle = "Daily Expense Jar",
    notifDailyBody = "Did you log today's spending? Takes just 3 seconds.",
    notifBudgetWarningTitle = "Budget Check-in",
    notifWeeklyTitle = "Your Weekly Spending Summary"
)

val BanglaStrings = AppStrings(
    isBangla = true,
    appName = "দৈনিক খরচের জার",
    tagline = "৩ সেকেন্ডে খরচ লিখুন। টাকা কোথায় যায় জানুন।",
    privacyMessage = "আপনার সব তথ্য শুধু আপনার ফোনেই থাকে",
    chooseLanguageTitle = "দৈনিক খরচের জারে স্বাগতম",
    chooseLanguageSubtitle = "অফলাইনে খরচ হিসাব শুরু করতে আপনার পছন্দের ভাষা বেছে নিন।",
    banglaNumeralsOption = "বাংলা সংখ্যা দেখান (১২৩)",
    banglaNumeralsPreview = "উদাহরণ: ৳১,৫০০",
    continueBtn = "এগিয়ে যান",
    skipBtn = "এড়িয়ে যান",
    nextBtn = "পরবর্তী",
    startTrackingBtn = "শুরু করুন",
    onboard1Title = "৩ সেকেন্ডে খরচ লিখুন",
    onboard1Body = "ক্যাটাগরি ট্যাপ করুন, পরিমাণ লিখুন, আর সেভ করুন। চা, যাতায়াত বা বাজারের প্রতিদিনের খরচের জন্য তৈরি।",
    onboard2Title = "সহজ মাসিক বাজেট নিয়ন্ত্রণ",
    onboard2Body = "মাসিক বাজেট ও বেতনের তারিখ ঠিক করুন, আর প্রতিদিন কত খরচ নিরাপদ তা সহজেই জানুন।",
    onboard3Title = "সম্পূর্ণ অফলাইন ও নিরাপদ",
    onboard3Body = "কোনো অ্যাকাউন্ট বা সাইন-আপ লাগবে না। আপনার সব হিসাব আপনার ফোনেই সুরক্ষিত থাকে।",
    setFirstBudgetOptional = "প্রথম মাসিক বাজেট ঠিক করুন (ঐচ্ছিক)",
    monthlyBudgetHint = "যেমন: ১৫০০০",
    salaryStartDayLabel = "বেতনের তারিখ",
    monthEndDayLabel = "মাস শেষের তারিখ",
    navHome = "হোম",
    navMonthly = "মাসিক",
    navBudget = "বাজেট",
    navReports = "রিপোর্ট",
    goodMorning = "শুভ সকাল",
    goodAfternoon = "শুভ অপরাহ্ণ",
    goodEvening = "শুভ সন্ধ্যা",
    todayTotal = "আজকের মোট খরচ",
    tapToAddTitle = "দ্রুত খরচ যোগ করুন",
    tapToAddHint = "খরচ লিখতে যেকোনো ক্যাটাগরি ট্যাপ করুন",
    todayEntries = "আজকের খরচসমূহ",
    viewAll = "দৈনিক তালিকা",
    noExpensesToday = "আজ এখনো কোনো খরচ লেখা হয়নি",
    noExpensesTodaySub = "আজকের প্রথম খরচ লিখতে উপরের যেকোনো ক্যাটাগরি ট্যাপ করুন।",
    setBudgetCta = "প্রতিদিনের নিরাপদ খরচ জানতে মাসিক বাজেট সেট করুন",
    safeTodayLabel = "আজ নিরাপদ খরচ",
    spendCarefullyTodayLabel = "আজ সাবধানে খরচ করুন",
    remainForTodayLabel = "আজকের বাকি",
    todayLimitLabel = "আজকের সীমা",
    fixedCategoryLabel = "ফিক্সড",
    flexibleCategoryLabel = "নমনীয়",
    fixedCategoryHint = "দৈনিক নিরাপদ খরচের হিসাবে ধরা হবে না (যেমন: ভাড়া, বিল)",
    thisMonthLabel = "এই মাস",
    addTileLabel = "+ যোগ",
    lastEntryPrefix = "সর্বশেষ",
    switchThemeDesc = "থিম পরিবর্তন",
    streakDayLabel = "দিনের ধারা",
    daysLabel = "দিন",
    addExpenseTitle = "খরচ যোগ করুন",
    editExpenseTitle = "খরচ সম্পাদনা",
    notePlaceholder = "ছোট নোট লিখুন (ঐচ্ছিক)",
    todayLabel = "আজ",
    yesterdayLabel = "গতকাল",
    saveBtn = "সেভ করুন",
    updateBtn = "আপডেট",
    enterAmountHint = "পরিমাণ লিখুন",
    expenseSavedMsg = "জারে খরচ যোগ হয়েছে",
    expenseUpdatedMsg = "খরচ আপডেট হয়েছে",
    dailyTitle = "দৈনিক খরচের তালিকা",
    swipeToDeleteHint = "মুছতে বামে সোয়াইপ করুন • এডিট করতে ট্যাপ করুন",
    expenseDeletedMsg = "খরচ মুছে ফেলা হয়েছে",
    undoBtn = "ফিরিয়ে আনুন",
    noExpensesOnDay = "এই দিনে কোনো খরচ লেখা হয়নি",
    monthlyTitle = "মাসিক সারসংক্ষেপ",
    monthTotal = "মাসের মোট খরচ",
    dailyAverage = "দৈনিক গড়",
    calendarTitle = "দৈনিক ক্যালেন্ডার",
    spendingByCategory = "ক্যাটাগরি অনুযায়ী খরচ",
    top3Categories = "শীর্ষ ৩ ক্যাটাগরি",
    noExpensesThisMonth = "এই বাজেট মাসে এখনো কোনো খরচ নেই",
    tapDayToInspect = "বিস্তারিত দেখতে যেকোনো তারিখ ট্যাপ করুন",
    budgetTitle = "মাসিক বাজেট",
    editBudgetBtn = "বাজেট এডিট করুন",
    copyLastMonthBtn = "গত মাস কপি করুন",
    copiedLastMonthMsg = "গত মাসের বাজেট কপি হয়েছে",
    noLastMonthBudgetMsg = "গত মাসের কোনো বাজেট পাওয়া যায়নি",
    overallBudgetLabel = "মোট মাসিক বাজেট",
    categoryBudgetsLabel = "ক্যাটাগরি বাজেট",
    budgetHistoryLabel = "বাজেটের ইতিহাস",
    withinBudget = "বাজেটের মধ্যে",
    nearLimitFriendly = "আপনি সীমার কাছাকাছি আছেন",
    overLimitFriendly = "লক্ষ্যের চেয়ে একটু বেশি",
    onTrackFriendly = "আপনি সুন্দরভাবে এগোচ্ছেন",
    salaryCycleLabel = "বাজেট চক্র",
    changeCycleBtn = "বেতনের তারিখ",
    changeMonthEndBtn = "মাস শেষের তারিখ",
    editCycleDialogTitle = "মাসের বেতনের তারিখ",
    editMonthEndDialogTitle = "মাস শেষের তারিখ",
    cycleStartDateLabel = "চক্র শুরু তারিখ",
    cycleEndDateLabel = "চক্র শেষ তারিখ",
    autoOptionLabel = "অটো",
    resetToAutoBtn = "অটোতে ফিরান",
    invalidEndDateMsg = "মাস শেষের তারিখ বেতনের তারিখের সমান বা পরে হতে হবে",
    cycleHelperText = "প্রতিটি বাজেট মাস বেতনের তারিখ থেকে মাস শেষের তারিখ পর্যন্ত হিসাব হয়।",
    spentLabel = "খরচ",
    ofLabel = "এর মধ্যে",
    noBudgetSetTitle = "মাসিক বাজেট সাজিয়ে নিন",
    noBudgetSetBody = "মোট বাজেট ও ক্যাটাগরি সীমা সেট করলে প্রতিদিনের নিরাপদ খরচের হিসাব দেখতে পাবেন।",
    reportsTitle = "রিপোর্ট ও সারসংক্ষেপ",
    monthEndForecastTitle = "মাস শেষের পূর্বাভাস",
    predictedSurplusLabel = "সম্ভাব্য উদ্বৃত্ত",
    predictedDeficitLabel = "সম্ভাব্য ঘাটতি",
    predictedOnTargetLabel = "বাজেটের সাথে সামঞ্জস্যপূর্ণ",
    finalSurplusLabel = "চূড়ান্ত উদ্বৃত্ত",
    finalDeficitLabel = "চূড়ান্ত ঘাটতি",
    dailyForecastBadge = "দৈনিক পূর্বাভাস",
    finalResultBadge = "চূড়ান্ত হিসাব",
    flexBurnRateLabel = "দৈনিক নমনীয় খরচ",
    targetPaceLabel = "লক্ষ্যমাত্রা",
    projectedTotalLabel = "সম্ভাব্য মোট",
    budgetTargetMarkerLabel = "বাজেট",
    sixMonthTrend = "৬ মাসের খরচের ধারা",
    vsLastMonth = "গত মাসের সাথে তুলনা",
    streakAndBadges = "ধারাবাহিকতা ও ব্যাজ",
    currentStreakLabel = "বর্তমান ধারা",
    longestStreakLabel = "সর্বোচ্চ ধারা",
    badge7Days = "৭ দিন",
    badge30Days = "৩০ দিন",
    badge100Days = "১০০ দিন",
    monthlyWrapUpTitle = "মাসিক সারসংক্ষেপ কার্ড",
    shareAsImageBtn = "ছবি হিসেবে শেয়ার",
    exportCsvBtn = "CSV এক্সপোর্ট",
    exportSuccessMsg = "সফলভাবে এক্সপোর্ট হয়েছে",
    topCategoryLabel = "সর্বোচ্চ ক্যাটাগরি",
    transactionsLabel = "মোট এন্ট্রি",
    categoriesTitle = "ক্যাটাগরি পরিচালনা",
    addCategoryBtn = "নতুন ক্যাটাগরি",
    editCategoryTitle = "ক্যাটাগরি এডিট",
    categoryNameEn = "নাম (ইংরেজি)",
    categoryNameBn = "নাম (বাংলা - ঐচ্ছিক)",
    pickIconLabel = "আইকন বাছুন",
    pickColorLabel = "রঙ বাছুন",
    hiddenLabel = "লুকানো",
    showBtn = "দেখান",
    hideBtn = "লুকান",
    cancelBtn = "বাতিল",
    deleteBtn = "মুছুন",
    settingsTitle = "সেটিংস",
    languageLabel = "ভাষা",
    numeralsLabel = "বাংলা সংখ্যা (০১২৩)",
    currencyLabel = "মুদ্রার চিহ্ন",
    themeLabel = "থিম",
    themeSystem = "সিস্টেম",
    themeLight = "লাইট",
    themeDark = "ডার্ক",
    defaultSalaryDayLabel = "সাধারণ বেতনের তারিখ",
    defaultMonthEndDayLabel = "সাধারণ মাস শেষের তারিখ",
    monthEndDayHelperText = "অটো রাখলে পরের বেতনের আগের দিন পর্যন্ত হিসাব হবে, অথবা নির্দিষ্ট তারিখ (১–৩১) বাছুন।",
    remindersSection = "রিমাইন্ডার",
    dailyReminderTitle = "দৈনিক সন্ধ্যার রিমাইন্ডার",
    dailyReminderDesc = "প্রতিদিন নতুন বার্তাসহ আজকের খরচ লেখার রিমাইন্ডার",
    reminderTimeLabel = "রিমাইন্ডারের সময়",
    todaysNotificationLineLabel = "আজকের নোটিফিকেশন বার্তা",
    sendTestNotifBtn = "টেস্ট নোটিফিকেশন পাঠান",
    testNotifSentMsg = "আজকের নোটিফিকেশন পাঠানো হয়েছে",
    weeklySummaryTitle = "সাপ্তাহিক সারসংক্ষেপ",
    weeklySummaryDesc = "গত সপ্তাহের সাথে তুলনাসহ সাপ্তাহিক রিপোর্ট",
    backupSection = "অফলাইন ব্যাকআপ",
    backupJsonBtn = "ব্যাকআপ সেভ করুন",
    restoreJsonBtn = "ব্যাকআপ ফিরিয়ে আনুন",
    backupSuccessMsg = "ব্যাকআপ ফোনে সেভ হয়েছে",
    restoreSuccessMsg = "ব্যাকআপ সফলভাবে ফিরে এসেছে",
    manageCategoriesTitle = "ক্যাটাগরি ও আইকন",
    manageCategoriesSub = "নতুন ক্যাটাগরি যোগ, ক্রম পরিবর্তন বা লুকান",
    notifDailyTitle = "দৈনিক খরচের জার",
    notifDailyBody = "আজকের খরচ কি লিখেছেন? মাত্র ৩ সেকেন্ড লাগবে।",
    notifBudgetWarningTitle = "বাজেট সতর্কতা",
    notifWeeklyTitle = "আপনার সাপ্তাহিক খরচের সারসংক্ষেপ"
)

fun stringsForLanguage(languageCode: String): AppStrings =
    if (languageCode == "bn") BanglaStrings else EnglishStrings

val LocalStrings = staticCompositionLocalOf { EnglishStrings }
