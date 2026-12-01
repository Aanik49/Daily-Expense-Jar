package com.example

import com.example.domain.BudgetCycleCalculator
import com.example.util.DateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCycleCalculatorTest {

    @Test
    fun customPerMonthSalaryDates_matchDecemberToJanuaryExample() {
        val customStarts = mapOf(
            "2026-12" to 20261128,
            "2027-01" to 20261227
        )

        val decCycle = BudgetCycleCalculator.resolveCycle("2026-12", 1, customStarts)
        assertEquals(20261128, decCycle.startDateInt)
        assertEquals(20261226, decCycle.endDateInt) // Day before next month salary date (Dec 27)
        assertTrue(decCycle.contains(20261128))
        assertTrue(decCycle.contains(20261226))
        assertFalse(decCycle.contains(20261227))

        // Today = Nov 28 belongs to December's budget cycle
        val cycleForNov28 = BudgetCycleCalculator.findCycleForDate(20261128, 1, customStarts)
        assertEquals("2026-12", cycleForNov28.monthKey)

        // Dec 27 belongs to January's budget cycle
        val cycleForDec27 = BudgetCycleCalculator.findCycleForDate(20261227, 1, customStarts)
        assertEquals("2027-01", cycleForDec27.monthKey)
    }

    @Test
    fun safeToSpendToday_calculatesRemainingDividedByDays() {
        val safe = BudgetCycleCalculator.safeToSpendToday(
            overallBudget = 15000.0,
            totalSpent = 8800.0,
            remainingDays = 12
        )
        assertEquals(6200.0 / 12.0, safe, 0.01)
    }

    @Test
    fun streakCalculator_detectsCurrentLongestAndMilestones() {
        val days = (0..9).map { DateUtil.addDays(20261128, -it) }
        val info = BudgetCycleCalculator.calculateStreak(days, todayInt = 20261128)
        assertEquals(10, info.currentStreak)
        assertEquals(10, info.longestStreak)
        assertTrue(info.has7DayBadge)
        assertFalse(info.has30DayBadge)
    }

    @Test
    fun banglaNumeralConversion_formatsDigitsAccurately() {
        val formatted = DateUtil.formatCurrency(15000.0, "৳", useBanglaNumerals = true)
        assertEquals("৳১৫,০০০", formatted)
    }

    @Test
    fun flexibleDailySafeSpend_excludesFixedBudgetAndComputesAllThresholds() {
        // Overall 80,000, Fixed 50,000 -> Flexible 30,000.
        // Flexible spent before today = 20,000 -> Remaining at start of today = 10,000.
        // Remaining days including today = 2 -> Today's limit = 5,000.

        // 1) Spent 2,000 today (40% of 5,000) -> SAFE (green), remaining 3,000
        val safeCase = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            totalMonthlySpent = 72000.0, // 50k fixed + 22k flex
            flexibleSpentBeforeToday = 20000.0,
            flexibleSpentToday = 2000.0,
            remainingDaysIncludingToday = 2
        )
        assertEquals(30000.0, safeCase.flexibleBudget, 0.01)
        assertEquals(5000.0, safeCase.todayDailyLimit, 0.01)
        assertEquals(3000.0, safeCase.safeToSpendToday, 0.01)
        assertEquals(com.example.domain.DailySafeSpendStatus.SAFE, safeCase.status)

        // 2) Spent 4,000 today (80% of 5,000 >= 50%) -> ORANGE_CAUTION, safe today = 1,000
        val orangeCase = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            totalMonthlySpent = 74000.0,
            flexibleSpentBeforeToday = 20000.0,
            flexibleSpentToday = 4000.0,
            remainingDaysIncludingToday = 2
        )
        assertEquals(5000.0, orangeCase.todayDailyLimit, 0.01)
        assertEquals(1000.0, orangeCase.safeToSpendToday, 0.01)
        assertEquals(com.example.domain.DailySafeSpendStatus.ORANGE_CAUTION, orangeCase.status)

        // 3) Spent 4,500 today (90% of 5,000) -> RED_LOW_REMAINING, remain = 500
        val redLowCase = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            totalMonthlySpent = 74500.0,
            flexibleSpentBeforeToday = 20000.0,
            flexibleSpentToday = 4500.0,
            remainingDaysIncludingToday = 2
        )
        assertEquals(500.0, redLowCase.safeToSpendToday, 0.01)
        assertEquals(com.example.domain.DailySafeSpendStatus.RED_LOW_REMAINING, redLowCase.status)

        // 4) Spent 6,000 today (> 5,000 limit, still within monthly) -> OVER_TODAY_LIMIT, tomorrow = 4,000
        val overTodayCase = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            totalMonthlySpent = 76000.0,
            flexibleSpentBeforeToday = 20000.0,
            flexibleSpentToday = 6000.0,
            remainingDaysIncludingToday = 2
        )
        assertEquals(4000.0, overTodayCase.tomorrowLimit, 0.01)
        assertEquals(com.example.domain.DailySafeSpendStatus.OVER_TODAY_LIMIT, overTodayCase.status)

        // 5) Spent 2,000 over monthly budget (total 82,000 vs 80,000) -> OVER_MONTHLY_BUDGET, over = 2,000
        val overMonthlyCase = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            totalMonthlySpent = 82000.0,
            flexibleSpentBeforeToday = 20000.0,
            flexibleSpentToday = 12000.0,
            remainingDaysIncludingToday = 2
        )
        assertEquals(2000.0, overMonthlyCase.overMonthlyBudgetAmount, 0.01)
        assertEquals(com.example.domain.DailySafeSpendStatus.OVER_MONTHLY_BUDGET, overMonthlyCase.status)
    }

    @Test
    fun monthEndForecast_computesSurplusDeficitAndUpdatesDailyFromNonFixedBurnRate() {
        // 30-day cycle: Nov 1..Nov 30, 2026
        val cycle = BudgetCycleCalculator.resolveCycle("2026-11", 1, emptyMap())
        assertEquals(30, cycle.totalDays)

        // Overall 80,000; Fixed 50,000 -> Flexible 30,000 (Target pace = 1,000/day)
        // Day 5 (Nov 5): Spent 4,000 flexible -> burn rate = 800/day -> projected flex = 24,000
        // Even if fixed Rent (50,000) is NOT paid yet OR ALREADY paid, projected total = 50,000 + 24,000 = 74,000 -> +6,000 Surplus
        val surplusUnpaidFixed = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = cycle,
            referenceDateInt = 20261105,
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            fixedSpentSoFar = 0.0,
            flexibleSpentSoFar = 4000.0
        )
        assertEquals(5, surplusUnpaidFixed.elapsedDays)
        assertEquals(25, surplusUnpaidFixed.remainingDaysAfterToday)
        assertEquals(800.0, surplusUnpaidFixed.flexibleDailyBurnRate, 0.01)
        assertEquals(1000.0, surplusUnpaidFixed.targetDailyFlexibleRate, 0.01)
        assertEquals(24000.0, surplusUnpaidFixed.projectedFlexibleMonthEnd, 0.01)
        assertEquals(74000.0, surplusUnpaidFixed.projectedTotalMonthEnd, 0.01)
        assertEquals(6000.0, surplusUnpaidFixed.predictedBalance, 0.01)
        assertEquals(com.example.domain.MonthEndForecastStatus.SURPLUS, surplusUnpaidFixed.status)

        val surplusPaidFixed = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = cycle,
            referenceDateInt = 20261105,
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            fixedSpentSoFar = 50000.0,
            flexibleSpentSoFar = 4000.0
        )
        // Fixed spend is NOT extrapolated by daily burn rate!
        assertEquals(74000.0, surplusPaidFixed.projectedTotalMonthEnd, 0.01)
        assertEquals(6000.0, surplusPaidFixed.predictedBalance, 0.01)

        // Daily update check: Day 6 (Nov 6) with same 4,000 flexible spend -> burn drops to 666.67/day -> projected flex = 20,000 -> +10,000 Surplus
        val nextDayUpdate = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = cycle,
            referenceDateInt = 20261106,
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            fixedSpentSoFar = 50000.0,
            flexibleSpentSoFar = 4000.0
        )
        assertEquals(6, nextDayUpdate.elapsedDays)
        assertEquals(20000.0, nextDayUpdate.projectedFlexibleMonthEnd, 0.01)
        assertEquals(10000.0, nextDayUpdate.predictedBalance, 0.01)

        // Deficit case: Day 10 (Nov 10), spent 12,000 flexible -> burn = 1,200/day -> projected flex = 36,000
        // Projected total = 50,000 + 36,000 = 86,000 -> -6,000 Deficit
        val deficitCase = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = cycle,
            referenceDateInt = 20261110,
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            fixedSpentSoFar = 50000.0,
            flexibleSpentSoFar = 12000.0
        )
        assertEquals(1200.0, deficitCase.flexibleDailyBurnRate, 0.01)
        assertEquals(86000.0, deficitCase.projectedTotalMonthEnd, 0.01)
        assertEquals(-6000.0, deficitCase.predictedBalance, 0.01)
        assertEquals(com.example.domain.MonthEndForecastStatus.DEFICIT, deficitCase.status)

        // Completed past cycle (Dec 1): uses actuals with 0 remaining days
        val completedCycle = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = cycle,
            referenceDateInt = 20261201,
            overallBudget = 80000.0,
            fixedBudget = 50000.0,
            fixedSpentSoFar = 48000.0,
            flexibleSpentSoFar = 27000.0
        )
        assertTrue(completedCycle.isCycleCompleted)
        assertEquals(0, completedCycle.remainingDaysAfterToday)
        assertEquals(75000.0, completedCycle.projectedTotalMonthEnd, 0.01)
        assertEquals(5000.0, completedCycle.predictedBalance, 0.01)
        assertEquals(com.example.domain.MonthEndForecastStatus.SURPLUS, completedCycle.status)
    }

    @Test
    fun dailyNotificationLines_returnsDifferentLineEachDayAcrossMonthAndYearBoundary() {
        val enCount = com.example.notifications.DailyNotificationLines.englishLines.size
        val bnCount = com.example.notifications.DailyNotificationLines.banglaLines.size
        assertEquals(31, enCount)
        assertEquals(31, bnCount)
        assertEquals(31, com.example.notifications.DailyNotificationLines.englishLines.distinct().size)
        assertEquals(31, com.example.notifications.DailyNotificationLines.banglaLines.distinct().size)

        // Check 31 consecutive days crossing Dec 2026 -> Jan 2027: all 31 lines must be unique
        val startDate = 20261215
        val enMonthLines = (0 until 31).map { offset ->
            val d = DateUtil.addDays(startDate, offset)
            com.example.notifications.DailyNotificationLines.lineForDate(d, isBangla = false)
        }
        val bnMonthLines = (0 until 31).map { offset ->
            val d = DateUtil.addDays(startDate, offset)
            com.example.notifications.DailyNotificationLines.lineForDate(d, isBangla = true)
        }
        assertEquals(31, enMonthLines.distinct().size)
        assertEquals(31, bnMonthLines.distinct().size)
    }

    @Test
    fun monthEndDayAndCustomEndDate_calculateExactSalaryDayToMonthEndCycle() {
        // 1) Salary day 1 -> Month end day 25 (same calendar month)
        val cycle1To25 = BudgetCycleCalculator.resolveCycle(
            monthKey = "2026-11",
            defaultSalaryDay = 1,
            customStartDates = emptyMap(),
            defaultMonthEndDay = 25
        )
        assertEquals(20261101, cycle1To25.startDateInt)
        assertEquals(20261125, cycle1To25.endDateInt)
        assertEquals(25, cycle1To25.totalDays)
        assertTrue(cycle1To25.contains(20261125))
        assertFalse(cycle1To25.contains(20261126))

        // 2) Salary day 5 -> Month end day 4 (crosses into next calendar month)
        val cycle5To4 = BudgetCycleCalculator.resolveCycle(
            monthKey = "2026-11",
            defaultSalaryDay = 5,
            customStartDates = emptyMap(),
            defaultMonthEndDay = 4
        )
        assertEquals(20261105, cycle5To4.startDateInt)
        assertEquals(20261204, cycle5To4.endDateInt)
        assertEquals(30, cycle5To4.totalDays)
        val foundForDec2 = BudgetCycleCalculator.findCycleForDate(
            dateInt = 20261202,
            defaultSalaryDay = 5,
            customStartDates = emptyMap(),
            defaultMonthEndDay = 4
        )
        assertEquals("2026-11", foundForDec2.monthKey)

        // 3) Salary day 28 (previous month) -> Month end day 30 (current month)
        val cycle28To30 = BudgetCycleCalculator.resolveCycle(
            monthKey = "2026-12",
            defaultSalaryDay = 28,
            customStartDates = emptyMap(),
            defaultMonthEndDay = 30
        )
        assertEquals(20261128, cycle28To30.startDateInt)
        assertEquals(20261230, cycle28To30.endDateInt)
        assertEquals(33, cycle28To30.totalDays)

        // 4) February clamping: Month end day 31 -> Feb 28 (non-leap year)
        val febCycle = BudgetCycleCalculator.resolveCycle(
            monthKey = "2026-02",
            defaultSalaryDay = 1,
            customStartDates = emptyMap(),
            defaultMonthEndDay = 31
        )
        assertEquals(20260201, febCycle.startDateInt)
        assertEquals(20260228, febCycle.endDateInt)

        // 5) Per-month custom start & custom end override defaults
        val customStarts = mapOf("2026-12" to 20261128)
        val customEnds = mapOf("2026-12" to 20261224)
        val customCycle = BudgetCycleCalculator.resolveCycle(
            monthKey = "2026-12",
            defaultSalaryDay = 1,
            customStartDates = customStarts,
            defaultMonthEndDay = 30,
            customEndDates = customEnds
        )
        assertEquals(20261128, customCycle.startDateInt)
        assertEquals(20261224, customCycle.endDateInt)
        assertTrue(customCycle.isCustomStartDate)
        assertTrue(customCycle.isCustomEndDate)
        assertEquals(27, customCycle.totalDays)

        val foundDec20 = BudgetCycleCalculator.findCycleForDate(
            dateInt = 20261220,
            defaultSalaryDay = 1,
            customStartDates = customStarts,
            defaultMonthEndDay = 30,
            customEndDates = customEnds
        )
        assertEquals("2026-12", foundDec20.monthKey)
    }
}
