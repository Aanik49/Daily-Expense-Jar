package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.ui.ExpenseJarUiState
import com.example.ui.i18n.LocalStrings
import com.example.util.DateUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyListScreen(
    state: ExpenseJarUiState,
    onBack: () -> Unit,
    onSelectDate: (Int) -> Unit,
    onAddForDate: (Int) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onUndoDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val prefs = state.preferences
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val expandedGroups = remember(state.selectedDateInt) { mutableStateMapOf<Long, Boolean>() }

    val dateHeading = when (state.selectedDateInt) {
        state.todayDateInt -> "${strings.todayLabel} • ${DateUtil.formatShortDate(state.selectedDateInt, prefs.isBangla, prefs.useBanglaNumerals)}"
        DateUtil.addDays(state.todayDateInt, -1) -> "${strings.yesterdayLabel} • ${DateUtil.formatShortDate(state.selectedDateInt, prefs.isBangla, prefs.useBanglaNumerals)}"
        else -> DateUtil.formatFullDate(state.selectedDateInt, prefs.isBangla, prefs.useBanglaNumerals)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.dailyTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("daily_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddForDate(state.selectedDateInt) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("daily_add_fab")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addExpenseTitle)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Date Switcher + Day Total Header Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { onSelectDate(DateUtil.addDays(state.selectedDateInt, -1)) },
                                    modifier = Modifier.testTag("daily_prev_day_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Previous day"
                                    )
                                }
                                Text(
                                    text = dateHeading,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = { onSelectDate(DateUtil.addDays(state.selectedDateInt, 1)) },
                                    modifier = Modifier.testTag("daily_next_day_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Next day"
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DateUtil.formatCurrency(
                                    state.selectedDateTotal,
                                    prefs.currencySymbol,
                                    prefs.useBanglaNumerals
                                ),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.selectedDateExpenses.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.swipeToDeleteHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (state.selectedDateExpenses.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.noExpensesOnDay,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    state.selectedDateGroupedExpenses.forEach { group ->
                        if (group.entries.size == 1) {
                            val singleItem = group.entries.first()
                            item(key = "daily_single_${singleItem.expense.id}") {
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            onDeleteExpense(singleItem.expense)
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val res = snackbarHostState.showSnackbar(
                                                    message = strings.expenseDeletedMsg,
                                                    actionLabel = strings.undoBtn,
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    onUndoDelete()
                                                }
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )

                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(MaterialTheme.colorScheme.errorContainer)
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = strings.deleteBtn,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    },
                                    content = {
                                        GroupedExpenseRowCard(
                                            group = group,
                                            isBangla = prefs.isBangla,
                                            currencySymbol = prefs.currencySymbol,
                                            useBanglaNumerals = prefs.useBanglaNumerals,
                                            expanded = false,
                                            onHeaderClick = { onEditExpense(singleItem.expense) },
                                            onEditEntry = onEditExpense,
                                            showInlineChildren = false,
                                            modifier = Modifier.testTag("daily_expense_${singleItem.expense.id}")
                                        )
                                    }
                                )
                            }
                        } else {
                            val isExpanded = expandedGroups[group.categoryId] == true
                            item(key = "daily_group_${group.categoryId}") {
                                GroupedExpenseRowCard(
                                    group = group,
                                    isBangla = prefs.isBangla,
                                    currencySymbol = prefs.currencySymbol,
                                    useBanglaNumerals = prefs.useBanglaNumerals,
                                    expanded = isExpanded,
                                    onHeaderClick = {
                                        expandedGroups[group.categoryId] = !isExpanded
                                    },
                                    onEditEntry = onEditExpense,
                                    showInlineChildren = false,
                                    modifier = Modifier.testTag("daily_group_${group.categoryId}")
                                )
                            }
                            if (isExpanded) {
                                items(group.entries, key = { "daily_child_${it.expense.id}" }) { childItem ->
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                onDeleteExpense(childItem.expense)
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = strings.expenseDeletedMsg,
                                                        actionLabel = strings.undoBtn,
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        onUndoDelete()
                                                    }
                                                }
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    )

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        modifier = Modifier.padding(start = 18.dp),
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(MaterialTheme.colorScheme.errorContainer)
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = strings.deleteBtn,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        },
                                        content = {
                                            ExpenseRowCard(
                                                item = childItem,
                                                isBangla = prefs.isBangla,
                                                currencySymbol = prefs.currencySymbol,
                                                useBanglaNumerals = prefs.useBanglaNumerals,
                                                onClick = { onEditExpense(childItem.expense) },
                                                modifier = Modifier.testTag("daily_expense_${childItem.expense.id}")
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }
}
