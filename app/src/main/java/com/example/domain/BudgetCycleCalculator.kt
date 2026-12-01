package com.example.domain

import com.example.util.DateUtil
import kotlin.math.max

/**
 * Represents a budget month window defined by the user's flexible salary day.
 *
 * Example: If December 2026 starts on Nov 28 (20261128) and January 2027 starts on Dec 27 (20261227),
 * then December's budget period is 20261128..20261226 (inclusive) and January starts on 20261227.
 */
data class BudgetCycleRange(
    val monthKey: String,
    val startDateInt: Int,
    val endDateInt: Int,
    val isCustomStartDate: Boolean,
    val isCustomEndDate: Boolean = false
) {
    val totalDays: Int
        get() = max(1, DateUtil.daysBetweenInclusive(startDateInt, endDateInt))

    fun contains(dateInt: Int): Boolean = dateInt in startDateInt..endDateInt
}

data class StreakInfo(
    val currentStreak: Int,
    val longestStreak: Int,
    val has7DayBadge: Boolean = currentStreak >= 7 || longestStreak >= 7,
    val has30DayBadge: Boolean = currentStreak >= 30 || longestStreak >= 30,
    val has100DayBadge: Boolean = currentStreak >= 100 || longestStreak >= 100
)

enum class DailySafeSpendStatus {
    NO_BUDGET,
    SAFE,                 // < 50% of today's daily limit spent (Green)
    ORANGE_CAUTION,       // >= 50% and < 90% of today's daily limit spent (Orange)
    RED_LOW_REMAINING,    // >= 90% and <= 100% of today's daily limit spent (Red)
    OVER_TODAY_LIMIT,     // > 100% of today's daily limit spent, within monthly budget (Red)
    OVER_MONTHLY_BUDGET   // Monthly (or flexible) budget exceeded (Red)
}

data class DailySafeSpendSummary(
    val overallBudget: Double = 0.0,
    val fixedBudget: Double = 0.0,
    val flexibleBudget: Double = 0.0,
    val totalMonthlySpent: Double = 0.0,
    val flexibleSpentBeforeToday: Double = 0.0,
    val flexibleSpentToday: Double = 0.0,
    val flexibleRemainingAtStartOfToday: Double = 0.0,
    val flexibleRemainingAfterToday: Double = 0.0,
    val remainingDaysIncludingToday: Int = 1,
    val todayDailyLimit: Double = 0.0,
    val safeToSpendToday: Double = 0.0,
    val todaySpentRatio: Float = 0f,
    val tomorrowLimit: Double = 0.0,
    val overMonthlyBudgetAmount: Double = 0.0,
    val status: DailySafeSpendStatus = DailySafeSpendStatus.NO_BUDGET
)

enum class MonthEndForecastStatus {
    NO_BUDGET,
    SURPLUS,
    ON_TARGET,
    DEFICIT
}

data class MonthEndForecast(
    val overallBudget: Double = 0.0,
    val fixedBudget: Double = 0.0,
    val flexibleBudget: Double = 0.0,
    val fixedSpentSoFar: Double = 0.0,
    val expectedFixedTotal: Double = 0.0,
    val flexibleSpentSoFar: Double = 0.0,
    val elapsedDays: Int = 1,
    val totalDays: Int = 30,
    val remainingDaysAfterToday: Int = 29,
    val flexibleDailyBurnRate: Double = 0.0,
    val targetDailyFlexibleRate: Double = 0.0,
    val projectedFlexibleMonthEnd: Double = 0.0,
    val projectedTotalMonthEnd: Double = 0.0,
    /** Positive = Predicted Surplus, Negative = Predicted Deficit */
    val predictedBalance: Double = 0.0,
    val isCycleCompleted: Boolean = false,
    val status: MonthEndForecastStatus = MonthEndForecastStatus.NO_BUDGET
)

object BudgetCycleCalculator {

    /**
     * Resolves the starting date of a given [monthKey] ("YYYY-MM").
     *
     * If the user explicitly set a custom salary start date for [monthKey], that exact date is used.
     * Otherwise, [defaultSalaryDay] (1..31) determines the start:
     * - If defaultSalaryDay == 1 -> 1st of [monthKey] (standard calendar month).
     * - If defaultSalaryDay in 2..20 -> [defaultSalaryDay] of [monthKey] (e.g., 5th of Dec -> Dec 5).
     * - If defaultSalaryDay >= 21 -> [defaultSalaryDay] of the PREVIOUS calendar month
     *   (e.g., salary on 28th means December's budget starts Nov 28!).
     */
    fun resolveStartDateInt(
        monthKey: String,
        defaultSalaryDay: Int,
        customStartDates: Map<String, Int>
    ): Pair<Int, Boolean> {
        val custom = customStartDates[monthKey]
        if (custom != null && custom > 0) {
            return custom to true
        }
        val safeDay = defaultSalaryDay.coerceIn(1, 31)
        val (year, month) = DateUtil.parseMonthKey(monthKey)
        val date = if (safeDay >= 21) {
            val prevKey = DateUtil.shiftMonthKey(monthKey, -1)
            val (py, pm) = DateUtil.parseMonthKey(prevKey)
            DateUtil.clampDay(py, pm, safeDay)
        } else {
            DateUtil.clampDay(year, month, safeDay)
        }
        return date.toDateInt() to false
    }

    /**
     * Computes the exact [BudgetCycleRange] for [monthKey]:
     * - Start = customStartDates[monthKey] if set, otherwise resolved from [defaultSalaryDay].
     * - End:
     *   1. customEndDates[monthKey] if explicitly set and >= startDateInt.
     *   2. If [defaultMonthEndDay] in 1..31, resolves that day in [monthKey] (or next month if earlier than start).
     *   3. Otherwise (defaultMonthEndDay == 0 / Auto), uses dayBefore(startDate(nextMonthKey)), guarded so end >= start.
     */
    fun resolveCycle(
        monthKey: String,
        defaultSalaryDay: Int,
        customStartDates: Map<String, Int>,
        defaultMonthEndDay: Int = 0,
        customEndDates: Map<String, Int> = emptyMap()
    ): BudgetCycleRange {
        val (startInt, isCustomStart) = resolveStartDateInt(monthKey, defaultSalaryDay, customStartDates)
        val explicitCustomEnd = customEndDates[monthKey]?.takeIf { it >= startInt }

        val (resolvedEnd, isCustomEnd) = when {
            explicitCustomEnd != null -> explicitCustomEnd to true
            defaultMonthEndDay in 1..31 -> {
                val (year, month) = DateUtil.parseMonthKey(monthKey)
                val sameMonthCandidate = DateUtil.clampDay(year, month, defaultMonthEndDay).toDateInt()
                val endDate = if (sameMonthCandidate >= startInt) {
                    sameMonthCandidate
                } else {
                    val nextKey = DateUtil.shiftMonthKey(monthKey, 1)
                    val (ny, nm) = DateUtil.parseMonthKey(nextKey)
                    DateUtil.clampDay(ny, nm, defaultMonthEndDay).toDateInt()
                }
                endDate to false
            }
            else -> {
                val nextKey = DateUtil.shiftMonthKey(monthKey, 1)
                val (nextStartInt, _) = resolveStartDateInt(nextKey, defaultSalaryDay, customStartDates)
                val rawEnd = DateUtil.addDays(nextStartInt, -1)
                val safeEnd = if (rawEnd >= startInt) rawEnd else DateUtil.addDays(startInt, 27)
                safeEnd to false
            }
        }

        return BudgetCycleRange(
            monthKey = monthKey,
            startDateInt = startInt,
            endDateInt = resolvedEnd,
            isCustomStartDate = isCustomStart,
            isCustomEndDate = isCustomEnd
        )
    }

    /**
     * Finds which budget month [dateInt] belongs to, checking the calendar month of [dateInt],
     * as well as the previous and next month keys (needed when salary day / month end date shifts a cycle
     * across calendar month boundaries, e.g., Nov 28 belonging to December's cycle).
     */
    fun findCycleForDate(
        dateInt: Int,
        defaultSalaryDay: Int,
        customStartDates: Map<String, Int>,
        defaultMonthEndDay: Int = 0,
        customEndDates: Map<String, Int> = emptyMap()
    ): BudgetCycleRange {
        val date = DateUtil.fromDateInt(dateInt)
        val baseMonthKey = date.toMonthKey()
        val candidates = listOf(
            DateUtil.shiftMonthKey(baseMonthKey, 1),
            baseMonthKey,
            DateUtil.shiftMonthKey(baseMonthKey, -1)
        )
        for (key in candidates) {
            val cycle = resolveCycle(
                monthKey = key,
                defaultSalaryDay = defaultSalaryDay,
                customStartDates = customStartDates,
                defaultMonthEndDay = defaultMonthEndDay,
                customEndDates = customEndDates
            )
            if (cycle.contains(dateInt)) {
                return cycle
            }
        }
        return resolveCycle(
            monthKey = baseMonthKey,
            defaultSalaryDay = defaultSalaryDay,
            customStartDates = customStartDates,
            defaultMonthEndDay = defaultMonthEndDay,
            customEndDates = customEndDates
        )
    }

    /**
     * Remaining days in [cycle] starting from [referenceDateInt] (inclusive of today).
     * If [referenceDateInt] is before the cycle start, returns cycle.totalDays.
     * If [referenceDateInt] is after the cycle end, returns 0.
     */
    fun remainingDaysInCycle(cycle: BudgetCycleRange, referenceDateInt: Int): Int {
        return when {
            referenceDateInt < cycle.startDateInt -> cycle.totalDays
            referenceDateInt > cycle.endDateInt -> 0
            else -> DateUtil.daysBetweenInclusive(referenceDateInt, cycle.endDateInt)
        }
    }

    /**
     * Elapsed days in [cycle] up to [referenceDateInt] (at least 1 when inside cycle).
     */
    fun elapsedDaysInCycle(cycle: BudgetCycleRange, referenceDateInt: Int): Int {
        return when {
            referenceDateInt < cycle.startDateInt -> 1
            referenceDateInt > cycle.endDateInt -> cycle.totalDays
            else -> max(1, DateUtil.daysBetweenInclusive(cycle.startDateInt, referenceDateInt))
        }
    }

    /**
     * Daily safe-to-spend amount = max(0.0, remainingBudget) / max(1, remainingDays).
     */
    fun safeToSpendToday(overallBudget: Double, totalSpent: Double, remainingDays: Int): Double {
        if (overallBudget <= 0.0) return 0.0
        val remaining = (overallBudget - totalSpent).coerceAtLeast(0.0)
        return remaining / max(1, remainingDays)
    }

    /**
     * Calculates today's flexible daily limit and safe-to-spend status excluding fixed category budgets
     * and fixed category expenses:
     * - flexibleBudget = max(0, overallBudget - fixedBudget)
     * - remainingFlexibleAtStartOfToday = max(0, flexibleBudget - flexibleSpentBeforeToday)
     * - todayDailyLimit = remainingFlexibleAtStartOfToday / max(1, remainingDaysIncludingToday)
     * - safeToSpendToday = max(0, todayDailyLimit - flexibleSpentToday)
     *
     * Status rules:
     * - Over overall budget (or over flexible budget): OVER_MONTHLY_BUDGET (Red)
     * - Spent today > todayDailyLimit (within monthly budget): OVER_TODAY_LIMIT (Red) with tomorrow's recalculated limit
     * - Spent today >= 90% of todayDailyLimit: RED_LOW_REMAINING (Red)
     * - Spent today >= 50% of todayDailyLimit: ORANGE_CAUTION (Orange)
     * - Otherwise: SAFE (Green)
     */
    fun calculateDailySafeSpend(
        overallBudget: Double,
        fixedBudget: Double,
        totalMonthlySpent: Double,
        flexibleSpentBeforeToday: Double,
        flexibleSpentToday: Double,
        remainingDaysIncludingToday: Int
    ): DailySafeSpendSummary {
        if (overallBudget <= 0.0) {
            return DailySafeSpendSummary(
                totalMonthlySpent = totalMonthlySpent,
                flexibleSpentBeforeToday = flexibleSpentBeforeToday,
                flexibleSpentToday = flexibleSpentToday,
                remainingDaysIncludingToday = remainingDaysIncludingToday,
                status = DailySafeSpendStatus.NO_BUDGET
            )
        }

        val safeFixed = fixedBudget.coerceAtLeast(0.0)
        val flexibleBudget = (overallBudget - safeFixed).coerceAtLeast(0.0)
        val safeFlexBefore = flexibleSpentBeforeToday.coerceAtLeast(0.0)
        val safeFlexToday = flexibleSpentToday.coerceAtLeast(0.0)
        val flexibleTotalSpent = safeFlexBefore + safeFlexToday

        val remainingAtStartOfToday = (flexibleBudget - safeFlexBefore).coerceAtLeast(0.0)
        val remainingAfterToday = flexibleBudget - flexibleTotalSpent
        val effectiveDays = max(1, remainingDaysIncludingToday)
        val todayLimit = remainingAtStartOfToday / effectiveDays
        val safeToday = (todayLimit - safeFlexToday).coerceAtLeast(0.0)

        val todayRatio = when {
            todayLimit > 0.0 -> (safeFlexToday / todayLimit).toFloat()
            safeFlexToday > 0.0 -> 1f
            else -> 0f
        }

        val daysAfterToday = (remainingDaysIncludingToday - 1).coerceAtLeast(0)
        val tomorrowLimit = if (daysAfterToday > 0) {
            (remainingAfterToday / daysAfterToday).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val overallOver = totalMonthlySpent - overallBudget
        val flexibleOver = flexibleTotalSpent - flexibleBudget

        val (status, overAmount) = when {
            overallOver > 0.005 -> DailySafeSpendStatus.OVER_MONTHLY_BUDGET to overallOver
            flexibleOver > 0.005 -> DailySafeSpendStatus.OVER_MONTHLY_BUDGET to flexibleOver
            safeFlexToday > todayLimit + 0.005 -> DailySafeSpendStatus.OVER_TODAY_LIMIT to 0.0
            todayLimit > 0.0 && todayRatio >= 0.90f -> DailySafeSpendStatus.RED_LOW_REMAINING to 0.0
            todayLimit > 0.0 && todayRatio >= 0.50f -> DailySafeSpendStatus.ORANGE_CAUTION to 0.0
            else -> DailySafeSpendStatus.SAFE to 0.0
        }

        return DailySafeSpendSummary(
            overallBudget = overallBudget,
            fixedBudget = safeFixed,
            flexibleBudget = flexibleBudget,
            totalMonthlySpent = totalMonthlySpent,
            flexibleSpentBeforeToday = safeFlexBefore,
            flexibleSpentToday = safeFlexToday,
            flexibleRemainingAtStartOfToday = remainingAtStartOfToday,
            flexibleRemainingAfterToday = remainingAfterToday,
            remainingDaysIncludingToday = remainingDaysIncludingToday,
            todayDailyLimit = todayLimit,
            safeToSpendToday = safeToday,
            todaySpentRatio = todayRatio,
            tomorrowLimit = tomorrowLimit,
            overMonthlyBudgetAmount = overAmount,
            status = status
        )
    }

    /**
     * Predicts Month-End Surplus/Deficit based on the current daily burn rate of non-fixed (flexible)
     * categories, recalculated daily as elapsed days advance:
     *
     * - flexibleDailyBurnRate = flexibleSpentSoFar / elapsedDays
     * - projectedFlexibleMonthEnd = flexibleSpentSoFar + flexibleDailyBurnRate * remainingDaysAfterToday
     * - expectedFixedTotal = max(fixedBudget, fixedSpentSoFar) for active cycles (or fixedSpentSoFar if completed),
     *   ensuring fixed obligations like Rent/Internet are never extrapolated linearly by daily burn rate.
     * - projectedTotalMonthEnd = expectedFixedTotal + projectedFlexibleMonthEnd
     * - predictedBalance = overallBudget - projectedTotalMonthEnd (> 0 Surplus, < 0 Deficit)
     */
    fun calculateMonthEndForecast(
        cycle: BudgetCycleRange,
        referenceDateInt: Int,
        overallBudget: Double,
        fixedBudget: Double,
        fixedSpentSoFar: Double,
        flexibleSpentSoFar: Double
    ): MonthEndForecast {
        val totalDays = cycle.totalDays
        val isCycleCompleted = referenceDateInt > cycle.endDateInt
        val isCycleNotStarted = referenceDateInt < cycle.startDateInt

        val elapsedDays = when {
            isCycleNotStarted -> 0
            isCycleCompleted -> totalDays
            else -> max(1, DateUtil.daysBetweenInclusive(cycle.startDateInt, referenceDateInt))
        }
        val remainingDaysAfterToday = (totalDays - elapsedDays).coerceAtLeast(0)

        val safeFixedBudget = fixedBudget.coerceAtLeast(0.0)
        val safeFixedSpent = fixedSpentSoFar.coerceAtLeast(0.0)
        val safeFlexSpent = flexibleSpentSoFar.coerceAtLeast(0.0)
        val flexibleDailyBurnRate = if (elapsedDays > 0) safeFlexSpent / elapsedDays else 0.0

        val projectedFlexibleMonthEnd = when {
            isCycleCompleted || isCycleNotStarted -> safeFlexSpent
            else -> safeFlexSpent + (flexibleDailyBurnRate * remainingDaysAfterToday)
        }

        if (overallBudget <= 0.0) {
            return MonthEndForecast(
                fixedBudget = safeFixedBudget,
                fixedSpentSoFar = safeFixedSpent,
                expectedFixedTotal = safeFixedSpent,
                flexibleSpentSoFar = safeFlexSpent,
                elapsedDays = elapsedDays,
                totalDays = totalDays,
                remainingDaysAfterToday = remainingDaysAfterToday,
                flexibleDailyBurnRate = flexibleDailyBurnRate,
                projectedFlexibleMonthEnd = projectedFlexibleMonthEnd,
                projectedTotalMonthEnd = safeFixedSpent + projectedFlexibleMonthEnd,
                isCycleCompleted = isCycleCompleted,
                status = MonthEndForecastStatus.NO_BUDGET
            )
        }

        val flexibleBudget = (overallBudget - safeFixedBudget).coerceAtLeast(0.0)
        val targetDailyFlexibleRate = flexibleBudget / max(1, totalDays)
        val expectedFixedTotal = if (isCycleCompleted) {
            safeFixedSpent
        } else {
            max(safeFixedBudget, safeFixedSpent)
        }
        val projectedTotalMonthEnd = expectedFixedTotal + projectedFlexibleMonthEnd
        val predictedBalance = overallBudget - projectedTotalMonthEnd

        val status = when {
            predictedBalance > 0.5 -> MonthEndForecastStatus.SURPLUS
            predictedBalance < -0.5 -> MonthEndForecastStatus.DEFICIT
            else -> MonthEndForecastStatus.ON_TARGET
        }

        return MonthEndForecast(
            overallBudget = overallBudget,
            fixedBudget = safeFixedBudget,
            flexibleBudget = flexibleBudget,
            fixedSpentSoFar = safeFixedSpent,
            expectedFixedTotal = expectedFixedTotal,
            flexibleSpentSoFar = safeFlexSpent,
            elapsedDays = elapsedDays,
            totalDays = totalDays,
            remainingDaysAfterToday = remainingDaysAfterToday,
            flexibleDailyBurnRate = flexibleDailyBurnRate,
            targetDailyFlexibleRate = targetDailyFlexibleRate,
            projectedFlexibleMonthEnd = projectedFlexibleMonthEnd,
            projectedTotalMonthEnd = projectedTotalMonthEnd,
            predictedBalance = predictedBalance,
            isCycleCompleted = isCycleCompleted,
            status = status
        )
    }

    /**
     * Calculates logging streak from distinct expense dateInts (YYYYMMDD).
     * Streak counts consecutive days ending on today OR yesterday (so evening users don't lose their streak before logging today).
     */
    fun calculateStreak(distinctDateInts: List<Int>, todayInt: Int = DateUtil.todayInt()): StreakInfo {
        if (distinctDateInts.isEmpty()) return StreakInfo(0, 0)
        val uniqueSorted = distinctDateInts.distinct().sorted()
        val dateSet = uniqueSorted.toHashSet()

        // Current streak: start from today if logged today, else yesterday if logged yesterday
        var current = 0
        var cursor = when {
            dateSet.contains(todayInt) -> todayInt
            dateSet.contains(DateUtil.addDays(todayInt, -1)) -> DateUtil.addDays(todayInt, -1)
            else -> -1
        }
        if (cursor > 0) {
            while (dateSet.contains(cursor)) {
                current++
                cursor = DateUtil.addDays(cursor, -1)
            }
        }

        // Longest historical streak
        var longest = 0
        var run = 0
        var prevDate = -1
        for (d in uniqueSorted) {
            if (prevDate == -1 || DateUtil.addDays(prevDate, 1) == d) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prevDate = d
        }

        return StreakInfo(
            currentStreak = current,
            longestStreak = max(longest, current)
        )
    }
}
