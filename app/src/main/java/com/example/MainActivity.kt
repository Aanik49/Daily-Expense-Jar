package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ExpenseEntity
import com.example.ui.ExpenseJarViewModel
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.AddExpenseSheet
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DailyListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageSelectScreen
import com.example.ui.screens.MonthlySummaryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DailyExpenseJarTheme
import com.example.util.DateUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Routes {
    const val HOME = "home"
    const val MONTHLY = "monthly"
    const val BUDGET = "budget"
    const val REPORTS = "reports"
    const val DAILY = "daily"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
}

private data class MainTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {

    private val viewModel: ExpenseJarViewModel by viewModels()
    private val openQuickAddSignal = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true) {
            openQuickAddSignal.value = true
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val quickAddRequested by openQuickAddSignal.collectAsStateWithLifecycle()
            val strings = remember(state.preferences.languageCode) {
                stringsForLanguage(state.preferences.languageCode)
            }

            DailyExpenseJarTheme(
                themeMode = state.preferences.themeMode,
                isBangla = state.preferences.isBangla
            ) {
                CompositionLocalProvider(LocalStrings provides strings) {
                    if (!state.isLoaded) {
                        Box(modifier = Modifier.fillMaxSize())
                    } else {
                        var showOnboardingAfterLang by remember { mutableStateOf(false) }

                        when {
                            !state.preferences.hasCompletedOnboarding && !state.preferences.hasSelectedLanguage && !showOnboardingAfterLang -> {
                                LanguageSelectScreen(
                                    selectedLanguage = state.preferences.languageCode,
                                    useBanglaNumerals = state.preferences.useBanglaNumerals,
                                    onSelectLanguage = { code, numerals ->
                                        viewModel.setLanguage(code, numerals)
                                    },
                                    onToggleBanglaNumerals = { viewModel.setUseBanglaNumerals(it) },
                                    onContinue = {
                                        viewModel.setLanguage(
                                            state.preferences.languageCode,
                                            state.preferences.useBanglaNumerals
                                        )
                                        showOnboardingAfterLang = true
                                    }
                                )
                            }

                            !state.preferences.hasCompletedOnboarding -> {
                                OnboardingScreen(
                                    currencySymbol = state.preferences.currencySymbol,
                                    useBanglaNumerals = state.preferences.useBanglaNumerals,
                                    onFinish = { initialBudget, salaryDay, monthEndDay ->
                                        viewModel.completeOnboarding(initialBudget, salaryDay, monthEndDay)
                                    }
                                )
                            }

                            else -> {
                                DailyExpenseJarMainApp(
                                    viewModel = viewModel,
                                    quickAddRequested = quickAddRequested,
                                    onQuickAddConsumed = { openQuickAddSignal.value = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshCurrentDate()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)) {
            openQuickAddSignal.value = true
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
    }
}

@Composable
private fun DailyExpenseJarMainApp(
    viewModel: ExpenseJarViewModel,
    quickAddRequested: Boolean,
    onQuickAddConsumed: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    // Add / Edit Expense Sheet State
    var showAddSheet by remember { mutableStateOf(false) }
    var sheetCategoryId by remember { mutableLongStateOf(0L) }
    var sheetDateInt by remember { mutableIntStateOf(DateUtil.todayInt()) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    LaunchedEffect(quickAddRequested, state.visibleCategories) {
        if (quickAddRequested) {
            editingExpense = null
            sheetCategoryId = state.lastLoggedCategoryId
                ?: state.visibleCategories.firstOrNull()?.id
                ?: 1L
            sheetDateInt = DateUtil.todayInt()
            showAddSheet = true
            onQuickAddConsumed()
        }
    }

    // SAF Launchers (Zero broad storage permissions - Play Policy compliant)
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.generateCsvForSelectedMonth()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }
                snackbarHostState.showSnackbar(strings.exportSuccessMsg)
            }
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.generateBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                snackbarHostState.showSnackbar(strings.backupSuccessMsg)
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!text.isNullOrBlank()) {
                    val ok = viewModel.restoreBackupJson(text)
                    if (ok) {
                        snackbarHostState.showSnackbar(strings.restoreSuccessMsg)
                    }
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
    val mainTabs = listOf(
        MainTabItem(Routes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        MainTabItem(Routes.MONTHLY, strings.navMonthly, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
        MainTabItem(Routes.BUDGET, strings.navBudget, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        MainTabItem(Routes.REPORTS, strings.navReports, Icons.Rounded.BarChart, Icons.Outlined.BarChart)
    )
    val isTopLevelRoute = mainTabs.any { it.route == currentRoute }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        val systemDark = isSystemInDarkTheme()
                        HomeScreen(
                            state = state,
                            onCategoryTap = { cat ->
                                editingExpense = null
                                sheetCategoryId = cat.id
                                sheetDateInt = DateUtil.todayInt()
                                showAddSheet = true
                            },
                            onQuickAddTap = {
                                editingExpense = null
                                sheetCategoryId = state.lastLoggedCategoryId
                                    ?: state.visibleCategories.firstOrNull()?.id
                                    ?: 1L
                                sheetDateInt = DateUtil.todayInt()
                                showAddSheet = true
                            },
                            onOpenDailyList = {
                                viewModel.selectDate(DateUtil.todayInt())
                                navController.navigate(Routes.DAILY)
                            },
                            onOpenBudget = { navigateToTab(Routes.BUDGET) },
                            onOpenReports = { navigateToTab(Routes.REPORTS) },
                            onToggleTheme = {
                                val currentlyDark = when (state.preferences.themeMode) {
                                    "dark" -> true
                                    "light" -> false
                                    else -> systemDark
                                }
                                viewModel.setThemeMode(if (currentlyDark) "light" else "dark")
                            },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onEditExpense = { expense ->
                                editingExpense = expense
                                sheetCategoryId = expense.categoryId
                                sheetDateInt = expense.dateInt
                                showAddSheet = true
                            },
                            onUndoLatestExpense = { expense ->
                                viewModel.deleteExpense(expense)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = strings.expenseDeletedMsg,
                                        actionLabel = strings.undoBtn,
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoDeleteExpense()
                                    }
                                }
                            }
                        )
                    }

                    composable(Routes.DAILY) {
                        DailyListScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSelectDate = { viewModel.selectDate(it) },
                            onAddForDate = { d ->
                                editingExpense = null
                                sheetCategoryId = state.lastLoggedCategoryId
                                    ?: state.visibleCategories.firstOrNull()?.id
                                    ?: 1L
                                sheetDateInt = d
                                showAddSheet = true
                            },
                            onEditExpense = { expense ->
                                editingExpense = expense
                                sheetCategoryId = expense.categoryId
                                sheetDateInt = expense.dateInt
                                showAddSheet = true
                            },
                            onDeleteExpense = { viewModel.deleteExpense(it) },
                            onUndoDelete = { viewModel.undoDeleteExpense() }
                        )
                    }

                    composable(Routes.MONTHLY) {
                        MonthlySummaryScreen(
                            state = state,
                            onShiftMonth = { viewModel.shiftSelectedMonth(it) },
                            onDayTap = { dateInt ->
                                viewModel.selectDate(dateInt)
                                navController.navigate(Routes.DAILY)
                            }
                        )
                    }

                    composable(Routes.BUDGET) {
                        BudgetScreen(
                            state = state,
                            onShiftMonth = { viewModel.shiftSelectedMonth(it) },
                            onSaveMonthlyBudget = { key, overall, salaryStart, monthEnd, cats ->
                                viewModel.saveMonthlyBudget(
                                    monthKey = key,
                                    overallBudget = overall,
                                    salaryStartDateInt = salaryStart,
                                    categoryAmounts = cats,
                                    monthEndDateInt = monthEnd
                                )
                            },
                            onUpdateSalaryStartDate = { key, startInt ->
                                viewModel.updateMonthSalaryStartDate(key, startInt)
                            },
                            onUpdateMonthEndDate = { key, endInt ->
                                viewModel.updateMonthEndDate(key, endInt)
                            },
                            onCopyLastMonth = { key, cb ->
                                viewModel.copyLastMonthBudget(key, cb)
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(Routes.REPORTS) {
                        ReportsScreen(
                            state = state,
                            onShiftMonth = { viewModel.shiftSelectedMonth(it) },
                            onRequestExportCsv = {
                                csvExportLauncher.launch("DailyExpenseJar_${state.selectedMonthKey}.csv")
                            }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            categories = state.allCategories,
                            isBangla = state.preferences.isBangla,
                            onBack = { navController.popBackStack() },
                            onSaveCategory = { id, en, bn, icon, color, order, hidden, isDef, isFixed ->
                                viewModel.saveCategory(id, en, bn, icon, color, order, hidden, isDef, isFixed)
                            },
                            onToggleHidden = { viewModel.toggleCategoryHidden(it) },
                            onMoveCategory = { id, up -> viewModel.moveCategory(id, up) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            prefs = state.preferences,
                            onBack = { navController.popBackStack() },
                            onSetLanguage = { code ->
                                viewModel.setLanguage(code, if (code == "bn") true else null)
                            },
                            onSetBanglaNumerals = { viewModel.setUseBanglaNumerals(it) },
                            onSetCurrency = { viewModel.setCurrencySymbol(it) },
                            onSetThemeMode = { viewModel.setThemeMode(it) },
                            onSetDefaultSalaryDay = { viewModel.setDefaultSalaryDay(it) },
                            onSetDefaultMonthEndDay = { viewModel.setDefaultMonthEndDay(it) },
                            onSetDailyReminder = { en, h, m -> viewModel.setDailyReminder(en, h, m) },
                            onSetWeeklySummary = { viewModel.setWeeklySummary(it) },
                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                            onRequestBackupJson = {
                                backupJsonLauncher.launch("DailyExpenseJar_Backup_${DateUtil.todayInt()}.json")
                            },
                            onRequestRestoreJson = {
                                restoreJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet && state.visibleCategories.isNotEmpty()) {
        AddExpenseSheet(
            categories = state.visibleCategories,
            initialCategoryId = sheetCategoryId,
            initialDateInt = sheetDateInt,
            editingExpense = editingExpense,
            currencySymbol = state.preferences.currencySymbol,
            useBanglaNumerals = state.preferences.useBanglaNumerals,
            onDismiss = {
                showAddSheet = false
                editingExpense = null
            },
            onSave = { id, catId, amount, note, dateInt, timeMinutes ->
                val wasEditing = id != 0L
                viewModel.saveExpense(
                    id = id,
                    categoryId = catId,
                    amount = amount,
                    note = note,
                    dateInt = dateInt,
                    timeMinutes = timeMinutes
                ) {
                    showAddSheet = false
                    editingExpense = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (wasEditing) strings.expenseUpdatedMsg else strings.expenseSavedMsg
                        )
                    }
                }
            }
        )
    }
}
