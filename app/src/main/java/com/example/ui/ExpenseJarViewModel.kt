package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ExpenseJarApplication
import com.example.data.local.BudgetMonthEntity
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.BudgetCycleCalculator
import com.example.domain.BudgetCycleRange
import com.example.domain.DailySafeSpendSummary
import com.example.domain.MonthEndForecast
import com.example.domain.StreakInfo
import com.example.notifications.NotificationHelper
import com.example.ui.i18n.stringsForLanguage
import com.example.util.DateUtil
import com.example.widget.QuickAddWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

data class ExpenseItemUi(
    val expense: ExpenseEntity,
    val category: CategoryEntity?
)

data class GroupedExpenseUi(
    val categoryId: Long,
    val category: CategoryEntity?,
    val totalAmount: Double,
    val entries: List<ExpenseItemUi>
)

data class CategorySpendingUi(
    val category: CategoryEntity,
    val spent: Double,
    val budget: Double,
    val percentageOfTotal: Float
)

data class BudgetHistoryRowUi(
    val monthKey: String,
    val cycleRange: BudgetCycleRange,
    val budgetAmount: Double,
    val spentAmount: Double
) {
    val isWithinBudget: Boolean get() = budgetAmount > 0.0 && spentAmount <= budgetAmount
}

data class MonthlyTrendPointUi(
    val monthKey: String,
    val spent: Double,
    val budget: Double
)

data class ExpenseJarUiState(
    val isLoaded: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val allCategories: List<CategoryEntity> = emptyList(),
    val visibleCategories: List<CategoryEntity> = emptyList(),
    val todayDateInt: Int = DateUtil.todayInt(),
    val selectedDateInt: Int = DateUtil.todayInt(),
    val selectedMonthKey: String = DateUtil.today().toMonthKey(),
    // Active budget cycle (for today on Home)
    val activeCycle: BudgetCycleRange = BudgetCycleCalculator.resolveCycle(
        DateUtil.today().toMonthKey(), 1, emptyMap()
    ),
    val activeOverallBudget: Double = 0.0,
    val activeCycleSpent: Double = 0.0,
    val activeRemainingDays: Int = 1,
    val activeSafeToSpendToday: Double = 0.0,
    val activeDailySafeSpend: DailySafeSpendSummary = DailySafeSpendSummary(),
    val activeMonthEndForecast: MonthEndForecast = MonthEndForecast(),
    // Today
    val todayTotal: Double = 0.0,
    val todayExpenses: List<ExpenseItemUi> = emptyList(),
    val todayGroupedExpenses: List<GroupedExpenseUi> = emptyList(),
    val latestExpense: ExpenseItemUi? = null,
    val lastLoggedCategoryId: Long? = null,
    // Daily View (selectedDateInt)
    val selectedDateTotal: Double = 0.0,
    val selectedDateExpenses: List<ExpenseItemUi> = emptyList(),
    val selectedDateGroupedExpenses: List<GroupedExpenseUi> = emptyList(),
    // Selected Month (Monthly, Budget, Reports)
    val selectedCycle: BudgetCycleRange = BudgetCycleCalculator.resolveCycle(
        DateUtil.today().toMonthKey(), 1, emptyMap()
    ),
    val selectedMonthBudgetEntity: BudgetMonthEntity? = null,
    val selectedMonthOverallBudget: Double = 0.0,
    val selectedMonthTotalSpent: Double = 0.0,
    val selectedMonthDailyAverage: Double = 0.0,
    val selectedMonthRemainingDays: Int = 1,
    val selectedMonthSafeToSpend: Double = 0.0,
    val selectedMonthDailySafeSpend: DailySafeSpendSummary = DailySafeSpendSummary(),
    val selectedMonthEndForecast: MonthEndForecast = MonthEndForecast(),
    val selectedMonthExpenses: List<ExpenseItemUi> = emptyList(),
    val selectedMonthDailyTotals: Map<Int, Double> = emptyMap(),
    val selectedMonthCategoryBreakdown: List<CategorySpendingUi> = emptyList(),
    val selectedMonthCategoryBudgets: List<CategorySpendingUi> = emptyList(),
    val selectedMonthCategoryBudgetMap: Map<Long, Double> = emptyMap(),
    val previousMonthTotalSpent: Double = 0.0,
    val monthOverMonthDeltaPercent: Double = 0.0,
    // History, Trends & Retention
    val budgetHistory: List<BudgetHistoryRowUi> = emptyList(),
    val sixMonthTrends: List<MonthlyTrendPointUi> = emptyList(),
    val streakInfo: StreakInfo = StreakInfo(0, 0)
)

private data class RawDbSnapshot(
    val categories: List<CategoryEntity>,
    val expenses: List<ExpenseEntity>,
    val budgetMonths: List<BudgetMonthEntity>,
    val categoryBudgets: List<CategoryBudgetEntity>,
    val prefs: UserPreferences
)

class ExpenseJarViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ExpenseJarApplication
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository

    private val todayDateIntFlow = MutableStateFlow(DateUtil.todayInt())
    private val selectedDateIntFlow = MutableStateFlow(DateUtil.todayInt())
    private val selectedMonthKeyFlow = MutableStateFlow<String?>(null)
    private var lastDeletedExpense: ExpenseEntity? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
        // Automatically refresh date-dependent metrics (burn-rate forecast & daily limits) at midnight each day
        viewModelScope.launch {
            while (isActive) {
                delay(DateUtil.millisUntilNextMidnight())
                refreshCurrentDate()
            }
        }
    }

    fun refreshCurrentDate() {
        val nowInt = DateUtil.todayInt()
        if (todayDateIntFlow.value != nowInt) {
            todayDateIntFlow.value = nowInt
        }
    }

    private val rawDataFlow = combine(
        repository.allCategories,
        repository.allExpenses,
        repository.allBudgetMonths,
        repository.allCategoryBudgets,
        prefsRepo.preferencesFlow
    ) { categories, expenses, budgetMonths, categoryBudgets, prefs ->
        RawDbSnapshot(categories, expenses, budgetMonths, categoryBudgets, prefs)
    }

    val uiState: StateFlow<ExpenseJarUiState> = combine(
        rawDataFlow,
        todayDateIntFlow,
        selectedDateIntFlow,
        selectedMonthKeyFlow
    ) { raw, todayInt, selectedDateInt, userMonthKey ->
        buildUiState(raw, todayInt, selectedDateInt, userMonthKey)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseJarUiState()
    )

    private fun buildUiState(
        raw: RawDbSnapshot,
        todayInt: Int,
        selectedDateInt: Int,
        explicitMonthKey: String?
    ): ExpenseJarUiState {
        val categoryById = raw.categories.associateBy { it.id }
        val visibleCategories = raw.categories.filter { !it.isHidden }
        val budgetByMonth = raw.budgetMonths.associateBy { it.monthKey }
        val customStarts = raw.budgetMonths
            .filter { it.salaryStartDateInt > 0 }
            .associate { it.monthKey to it.salaryStartDateInt }
        val customEnds = raw.budgetMonths
            .filter { it.monthEndDateInt > 0 }
            .associate { it.monthKey to it.monthEndDateInt }

        val activeCycle = BudgetCycleCalculator.findCycleForDate(
            dateInt = todayInt,
            defaultSalaryDay = raw.prefs.defaultSalaryDay,
            customStartDates = customStarts,
            defaultMonthEndDay = raw.prefs.defaultMonthEndDay,
            customEndDates = customEnds
        )
        val activeOverallBudget = budgetByMonth[activeCycle.monthKey]?.overallBudget ?: 0.0
        val activeFixedBudget = raw.categoryBudgets
            .filter { it.monthKey == activeCycle.monthKey && categoryById[it.categoryId]?.isFixed == true }
            .sumOf { it.amount }
        val activeCycleExpenses = raw.expenses.filter { activeCycle.contains(it.dateInt) }
        val activeCycleSpent = activeCycleExpenses.sumOf { it.amount }
        val activeFlexibleExpenses = activeCycleExpenses.filter { categoryById[it.categoryId]?.isFixed != true }
        val activeFixedSpentTotal = activeCycleExpenses
            .filter { categoryById[it.categoryId]?.isFixed == true }
            .sumOf { it.amount }
        val activeFlexibleSpentToday = activeFlexibleExpenses
            .filter { it.dateInt == todayInt }
            .sumOf { it.amount }
        val activeFlexibleSpentTotal = activeFlexibleExpenses.sumOf { it.amount }
        val activeFlexibleSpentBeforeToday = (activeFlexibleSpentTotal - activeFlexibleSpentToday).coerceAtLeast(0.0)
        val activeRemainingDays = BudgetCycleCalculator.remainingDaysInCycle(activeCycle, todayInt)
        val activeDailySafeSpend = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = activeOverallBudget,
            fixedBudget = activeFixedBudget,
            totalMonthlySpent = activeCycleSpent,
            flexibleSpentBeforeToday = activeFlexibleSpentBeforeToday,
            flexibleSpentToday = activeFlexibleSpentToday,
            remainingDaysIncludingToday = activeRemainingDays
        )
        val activeSafeToday = activeDailySafeSpend.safeToSpendToday
        val activeMonthEndForecast = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = activeCycle,
            referenceDateInt = todayInt,
            overallBudget = activeOverallBudget,
            fixedBudget = activeFixedBudget,
            fixedSpentSoFar = activeFixedSpentTotal,
            flexibleSpentSoFar = activeFlexibleSpentTotal
        )

        val effectiveMonthKey = explicitMonthKey ?: activeCycle.monthKey
        val selectedCycle = BudgetCycleCalculator.resolveCycle(
            monthKey = effectiveMonthKey,
            defaultSalaryDay = raw.prefs.defaultSalaryDay,
            customStartDates = customStarts,
            defaultMonthEndDay = raw.prefs.defaultMonthEndDay,
            customEndDates = customEnds
        )
        val selectedMonthBudgetEntity = budgetByMonth[effectiveMonthKey]
        val selectedOverallBudget = selectedMonthBudgetEntity?.overallBudget ?: 0.0

        val todayItems = raw.expenses
            .filter { it.dateInt == todayInt }
            .map { ExpenseItemUi(it, categoryById[it.categoryId]) }
        val todayTotal = todayItems.sumOf { it.expense.amount }
        val todayGrouped = groupExpensesByCategory(todayItems)

        val selectedDateItems = raw.expenses
            .filter { it.dateInt == selectedDateInt }
            .map { ExpenseItemUi(it, categoryById[it.categoryId]) }
        val selectedDateTotal = selectedDateItems.sumOf { it.expense.amount }
        val selectedDateGrouped = groupExpensesByCategory(selectedDateItems)

        val monthExpenses = raw.expenses
            .filter { selectedCycle.contains(it.dateInt) }
        val monthExpenseItems = monthExpenses.map { ExpenseItemUi(it, categoryById[it.categoryId]) }
        val monthTotalSpent = monthExpenses.sumOf { it.amount }
        val elapsedDays = BudgetCycleCalculator.elapsedDaysInCycle(selectedCycle, todayInt)
        val dailyAvg = if (monthTotalSpent > 0.0) monthTotalSpent / max(1, elapsedDays) else 0.0
        val selectedRemainingDays = BudgetCycleCalculator.remainingDaysInCycle(selectedCycle, todayInt)
        val selectedFixedBudget = raw.categoryBudgets
            .filter { it.monthKey == effectiveMonthKey && categoryById[it.categoryId]?.isFixed == true }
            .sumOf { it.amount }
        val selectedFlexibleExpenses = monthExpenses.filter { categoryById[it.categoryId]?.isFixed != true }
        val selectedFixedSpentTotal = monthExpenses
            .filter { categoryById[it.categoryId]?.isFixed == true }
            .sumOf { it.amount }
        val selectedFlexibleSpentToday = if (selectedCycle.contains(todayInt)) {
            selectedFlexibleExpenses.filter { it.dateInt == todayInt }.sumOf { it.amount }
        } else {
            0.0
        }
        val selectedFlexibleSpentTotal = selectedFlexibleExpenses.sumOf { it.amount }
        val selectedFlexibleSpentBeforeToday = (selectedFlexibleSpentTotal - selectedFlexibleSpentToday).coerceAtLeast(0.0)
        val selectedDailySafeSpend = BudgetCycleCalculator.calculateDailySafeSpend(
            overallBudget = selectedOverallBudget,
            fixedBudget = selectedFixedBudget,
            totalMonthlySpent = monthTotalSpent,
            flexibleSpentBeforeToday = selectedFlexibleSpentBeforeToday,
            flexibleSpentToday = selectedFlexibleSpentToday,
            remainingDaysIncludingToday = selectedRemainingDays
        )
        val selectedSafeToSpend = selectedDailySafeSpend.safeToSpendToday
        val selectedMonthEndForecast = BudgetCycleCalculator.calculateMonthEndForecast(
            cycle = selectedCycle,
            referenceDateInt = todayInt,
            overallBudget = selectedOverallBudget,
            fixedBudget = selectedFixedBudget,
            fixedSpentSoFar = selectedFixedSpentTotal,
            flexibleSpentSoFar = selectedFlexibleSpentTotal
        )

        val dailyTotalsMap = monthExpenses
            .groupBy { it.dateInt }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val catBudgetsMap = raw.categoryBudgets
            .filter { it.monthKey == effectiveMonthKey }
            .associate { it.categoryId to it.amount }

        val spentByCategory = monthExpenses
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val categoryBreakdown = spentByCategory
            .mapNotNull { (catId, spent) ->
                val cat = categoryById[catId] ?: return@mapNotNull null
                CategorySpendingUi(
                    category = cat,
                    spent = spent,
                    budget = catBudgetsMap[catId] ?: 0.0,
                    percentageOfTotal = if (monthTotalSpent > 0.0) (spent / monthTotalSpent).toFloat() else 0f
                )
            }
            .sortedByDescending { it.spent }

        val categoryBudgetRows = raw.categories
            .filter { !it.isHidden || (catBudgetsMap[it.id] ?: 0.0) > 0.0 || (spentByCategory[it.id] ?: 0.0) > 0.0 }
            .map { cat ->
                val spent = spentByCategory[cat.id] ?: 0.0
                val budget = catBudgetsMap[cat.id] ?: 0.0
                CategorySpendingUi(
                    category = cat,
                    spent = spent,
                    budget = budget,
                    percentageOfTotal = if (budget > 0.0) (spent / budget).toFloat() else 0f
                )
            }
            .sortedWith(
                compareByDescending<CategorySpendingUi> { it.budget > 0.0 }
                    .thenByDescending { it.spent }
                    .thenBy { it.category.sortOrder }
            )

        val prevMonthKey = DateUtil.shiftMonthKey(effectiveMonthKey, -1)
        val prevCycle = BudgetCycleCalculator.resolveCycle(
            monthKey = prevMonthKey,
            defaultSalaryDay = raw.prefs.defaultSalaryDay,
            customStartDates = customStarts,
            defaultMonthEndDay = raw.prefs.defaultMonthEndDay,
            customEndDates = customEnds
        )
        val prevMonthSpent = raw.expenses
            .filter { prevCycle.contains(it.dateInt) }
            .sumOf { it.amount }
        val deltaPct = if (prevMonthSpent > 0.0) {
            ((monthTotalSpent - prevMonthSpent) / prevMonthSpent) * 100.0
        } else {
            0.0
        }

        // Last 6 months trends (oldest -> selectedMonthKey)
        val sixMonthTrends = (-5..0).map { offset ->
            val key = DateUtil.shiftMonthKey(effectiveMonthKey, offset)
            val cycle = BudgetCycleCalculator.resolveCycle(
                monthKey = key,
                defaultSalaryDay = raw.prefs.defaultSalaryDay,
                customStartDates = customStarts,
                defaultMonthEndDay = raw.prefs.defaultMonthEndDay,
                customEndDates = customEnds
            )
            val spent = raw.expenses.filter { cycle.contains(it.dateInt) }.sumOf { it.amount }
            val budget = budgetByMonth[key]?.overallBudget ?: 0.0
            MonthlyTrendPointUi(key, spent, budget)
        }

        // Budget History (past months that have a budget configured, excluding or including current)
        val historyRows = raw.budgetMonths
            .filter { it.overallBudget > 0.0 }
            .sortedByDescending { it.monthKey }
            .take(12)
            .map { bm ->
                val cycle = BudgetCycleCalculator.resolveCycle(
                    monthKey = bm.monthKey,
                    defaultSalaryDay = raw.prefs.defaultSalaryDay,
                    customStartDates = customStarts,
                    defaultMonthEndDay = raw.prefs.defaultMonthEndDay,
                    customEndDates = customEnds
                )
                val spent = raw.expenses.filter { cycle.contains(it.dateInt) }.sumOf { it.amount }
                BudgetHistoryRowUi(
                    monthKey = bm.monthKey,
                    cycleRange = cycle,
                    budgetAmount = bm.overallBudget,
                    spentAmount = spent
                )
            }

        val streakInfo = BudgetCycleCalculator.calculateStreak(
            distinctDateInts = raw.expenses.map { it.dateInt },
            todayInt = todayInt
        )

        val latestExpense = todayItems
            .maxByOrNull { it.expense.createdAtMillis }

        val lastLoggedCategoryId = raw.expenses
            .maxByOrNull { it.createdAtMillis }
            ?.categoryId
            ?.takeIf { id -> visibleCategories.any { it.id == id } }

        return ExpenseJarUiState(
            isLoaded = true,
            preferences = raw.prefs,
            allCategories = raw.categories,
            visibleCategories = visibleCategories,
            todayDateInt = todayInt,
            selectedDateInt = selectedDateInt,
            selectedMonthKey = effectiveMonthKey,
            activeCycle = activeCycle,
            activeOverallBudget = activeOverallBudget,
            activeCycleSpent = activeCycleSpent,
            activeRemainingDays = activeRemainingDays,
            activeSafeToSpendToday = activeSafeToday,
            activeDailySafeSpend = activeDailySafeSpend,
            activeMonthEndForecast = activeMonthEndForecast,
            todayTotal = todayTotal,
            todayExpenses = todayItems,
            todayGroupedExpenses = todayGrouped,
            latestExpense = latestExpense,
            lastLoggedCategoryId = lastLoggedCategoryId,
            selectedDateTotal = selectedDateTotal,
            selectedDateExpenses = selectedDateItems,
            selectedDateGroupedExpenses = selectedDateGrouped,
            selectedCycle = selectedCycle,
            selectedMonthBudgetEntity = selectedMonthBudgetEntity,
            selectedMonthOverallBudget = selectedOverallBudget,
            selectedMonthTotalSpent = monthTotalSpent,
            selectedMonthDailyAverage = dailyAvg,
            selectedMonthRemainingDays = selectedRemainingDays,
            selectedMonthSafeToSpend = selectedSafeToSpend,
            selectedMonthDailySafeSpend = selectedDailySafeSpend,
            selectedMonthEndForecast = selectedMonthEndForecast,
            selectedMonthExpenses = monthExpenseItems,
            selectedMonthDailyTotals = dailyTotalsMap,
            selectedMonthCategoryBreakdown = categoryBreakdown,
            selectedMonthCategoryBudgets = categoryBudgetRows,
            selectedMonthCategoryBudgetMap = catBudgetsMap,
            previousMonthTotalSpent = prevMonthSpent,
            monthOverMonthDeltaPercent = deltaPct,
            budgetHistory = historyRows,
            sixMonthTrends = sixMonthTrends,
            streakInfo = streakInfo
        )
    }

    private fun groupExpensesByCategory(items: List<ExpenseItemUi>): List<GroupedExpenseUi> {
        return items
            .groupBy { it.expense.categoryId }
            .map { (catId, list) ->
                val sortedEntries = list.sortedWith(
                    compareByDescending<ExpenseItemUi> { it.expense.timeMinutes }
                        .thenByDescending { it.expense.createdAtMillis }
                        .thenByDescending { it.expense.id }
                )
                GroupedExpenseUi(
                    categoryId = catId,
                    category = sortedEntries.firstOrNull()?.category,
                    totalAmount = sortedEntries.sumOf { it.expense.amount },
                    entries = sortedEntries
                )
            }
            .sortedByDescending { group ->
                group.entries.maxOfOrNull { it.expense.createdAtMillis } ?: 0L
            }
    }

    fun selectDate(dateInt: Int) {
        selectedDateIntFlow.value = dateInt
    }

    fun shiftSelectedMonth(delta: Int) {
        val current = selectedMonthKeyFlow.value ?: uiState.value.selectedMonthKey
        selectedMonthKeyFlow.value = DateUtil.shiftMonthKey(current, delta)
    }

    fun selectMonth(monthKey: String) {
        selectedMonthKeyFlow.value = monthKey
    }

    fun saveExpense(
        id: Long = 0L,
        categoryId: Long,
        amount: Double,
        note: String,
        dateInt: Int,
        timeMinutes: Int,
        onComplete: () -> Unit = {}
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.saveExpense(
                ExpenseEntity(
                    id = id,
                    categoryId = categoryId,
                    amount = amount,
                    note = note.trim(),
                    dateInt = dateInt,
                    timeMinutes = timeMinutes
                )
            )
            checkAndTriggerBudgetWarning()
            QuickAddWidgetProvider.requestUpdate(app)
            onComplete()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        lastDeletedExpense = expense
        viewModelScope.launch {
            repository.deleteExpense(expense.id)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun undoDeleteExpense() {
        val deleted = lastDeletedExpense ?: return
        lastDeletedExpense = null
        viewModelScope.launch {
            repository.saveExpense(deleted.copy(id = 0L))
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    private suspend fun checkAndTriggerBudgetWarning() {
        val prefs = prefsRepo.getPreferencesOnce()
        val todayInt = DateUtil.todayInt()
        val budgetMonths = repository.getAllBudgetMonthsOnce()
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
        val overall = budgetMonths.firstOrNull { it.monthKey == activeCycle.monthKey }?.overallBudget ?: 0.0
        if (overall <= 0.0) return
        if (prefs.budgetWarningNotifiedMonthKey == activeCycle.monthKey) return

        val spent = repository.getTotalInRangeOnce(activeCycle.startDateInt, activeCycle.endDateInt)
        if (spent / overall >= 0.90) {
            val remaining = (overall - spent).coerceAtLeast(0.0)
            val remainingDays = BudgetCycleCalculator.remainingDaysInCycle(activeCycle, todayInt)
            val strings = stringsForLanguage(prefs.languageCode)
            val remText = DateUtil.formatCurrency(remaining, prefs.currencySymbol, prefs.useBanglaNumerals)
            NotificationHelper.showBudget90Warning(
                context = app,
                title = strings.notifBudgetWarningTitle,
                body = strings.budgetWarningBody(remText, remainingDays, prefs.useBanglaNumerals)
            )
            prefsRepo.markBudgetWarningNotified(activeCycle.monthKey)
        }
    }

    fun saveMonthlyBudget(
        monthKey: String,
        overallBudget: Double,
        salaryStartDateInt: Int,
        categoryAmounts: Map<Long, Double>,
        monthEndDateInt: Int = 0,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveMonthlyBudget(
                monthKey = monthKey,
                overallBudget = overallBudget,
                salaryStartDateInt = salaryStartDateInt,
                categoryAmounts = categoryAmounts,
                monthEndDateInt = monthEndDateInt
            )
            QuickAddWidgetProvider.requestUpdate(app)
            onDone()
        }
    }

    fun updateMonthSalaryStartDate(monthKey: String, salaryStartDateInt: Int) {
        viewModelScope.launch {
            repository.updateMonthSalaryStartDate(monthKey, salaryStartDateInt)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun updateMonthEndDate(monthKey: String, monthEndDateInt: Int) {
        viewModelScope.launch {
            repository.updateMonthEndDate(monthKey, monthEndDateInt)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun copyLastMonthBudget(targetMonthKey: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val copied = repository.copyPreviousMonthBudget(targetMonthKey)
            if (copied) QuickAddWidgetProvider.requestUpdate(app)
            onResult(copied)
        }
    }

    fun saveCategory(
        id: Long = 0L,
        nameEn: String,
        nameBn: String,
        iconKey: String,
        colorHex: Long,
        sortOrder: Int = 0,
        isHidden: Boolean = false,
        isDefault: Boolean = false,
        isFixed: Boolean = false
    ) {
        if (nameEn.isBlank() && nameBn.isBlank()) return
        val cleanEn = nameEn.trim().ifBlank { nameBn.trim() }
        val cleanBn = nameBn.trim()
        viewModelScope.launch {
            repository.saveCategory(
                CategoryEntity(
                    id = id,
                    nameEn = cleanEn,
                    nameBn = cleanBn,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    sortOrder = sortOrder,
                    isHidden = isHidden,
                    isDefault = isDefault,
                    isFixed = isFixed
                )
            )
        }
    }

    fun toggleCategoryHidden(category: CategoryEntity) {
        viewModelScope.launch {
            repository.toggleCategoryHidden(category)
        }
    }

    fun moveCategory(categoryId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveCategory(categoryId, moveUp)
        }
    }

    // Preferences Actions
    fun setLanguage(languageCode: String, useBanglaNumerals: Boolean? = null) {
        viewModelScope.launch {
            prefsRepo.setLanguage(languageCode, useBanglaNumerals)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun setUseBanglaNumerals(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setUseBanglaNumerals(enabled)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun completeOnboarding(initialBudget: Double?, salaryDay: Int, monthEndDay: Int = 0) {
        viewModelScope.launch {
            prefsRepo.setDefaultSalaryDay(salaryDay)
            prefsRepo.setDefaultMonthEndDay(monthEndDay)
            if (initialBudget != null && initialBudget > 0.0) {
                val activeCycle = BudgetCycleCalculator.findCycleForDate(
                    dateInt = DateUtil.todayInt(),
                    defaultSalaryDay = salaryDay,
                    customStartDates = emptyMap(),
                    defaultMonthEndDay = monthEndDay,
                    customEndDates = emptyMap()
                )
                repository.saveMonthlyBudget(
                    monthKey = activeCycle.monthKey,
                    overallBudget = initialBudget,
                    salaryStartDateInt = 0,
                    categoryAmounts = emptyMap(),
                    monthEndDateInt = 0
                )
            }
            prefsRepo.completeOnboarding()
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch {
            prefsRepo.setCurrencySymbol(symbol)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setDefaultSalaryDay(day: Int) {
        viewModelScope.launch {
            prefsRepo.setDefaultSalaryDay(day)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun setDefaultMonthEndDay(day: Int) {
        viewModelScope.launch {
            prefsRepo.setDefaultMonthEndDay(day)
            QuickAddWidgetProvider.requestUpdate(app)
        }
    }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepo.setDailyReminder(enabled, hour, minute)
            NotificationHelper.scheduleDailyReminder(app, enabled, hour, minute)
        }
    }

    fun setWeeklySummary(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWeeklySummaryEnabled(enabled)
            NotificationHelper.scheduleWeeklySummary(app, enabled)
        }
    }

    suspend fun generateCsvForSelectedMonth(): String {
        val state = uiState.value
        return repository.exportCsvForRange(
            startDateInt = state.selectedCycle.startDateInt,
            endDateInt = state.selectedCycle.endDateInt,
            isBangla = state.preferences.isBangla
        )
    }

    suspend fun generateBackupJson(): String = repository.exportFullBackupJson()

    suspend fun restoreBackupJson(json: String): Boolean {
        val ok = repository.importFullBackupJson(json)
        if (ok) QuickAddWidgetProvider.requestUpdate(app)
        return ok
    }
}
