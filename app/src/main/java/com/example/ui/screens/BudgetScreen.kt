package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.domain.DailySafeSpendStatus
import com.example.ui.ExpenseJarUiState
import com.example.ui.components.CategoryIconRegistry
import com.example.ui.components.CleanProgressBar
import com.example.ui.components.MonthEndForecastCard
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalBudgetColors
import com.example.util.DateUtil
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    state: ExpenseJarUiState,
    onShiftMonth: (Int) -> Unit,
    onSaveMonthlyBudget: (
        monthKey: String,
        overallBudget: Double,
        salaryStartDateInt: Int,
        monthEndDateInt: Int,
        categoryAmounts: Map<Long, Double>
    ) -> Unit,
    onUpdateSalaryStartDate: (monthKey: String, salaryStartDateInt: Int) -> Unit,
    onUpdateMonthEndDate: (monthKey: String, monthEndDateInt: Int) -> Unit,
    onCopyLastMonth: (String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val prefs = state.preferences
    val budgetColors = LocalBudgetColors.current

    var showEditBudgetDialog by remember { mutableStateOf(false) }
    var showCycleDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val overall = state.selectedMonthOverallBudget
    val spent = state.selectedMonthTotalSpent
    val ratio = if (overall > 0.0) (spent / overall).toFloat() else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(650),
        label = "budgetMeterSweep"
    )
    val meterColor = when {
        overall <= 0.0 -> MaterialTheme.colorScheme.primary
        ratio >= 0.90f -> budgetColors.alert
        ratio >= 0.75f -> budgetColors.caution
        else -> budgetColors.safe
    }
    val friendlyStatus = when {
        overall <= 0.0 -> strings.noBudgetSetTitle
        ratio > 1.0f -> strings.overLimitFriendly
        ratio >= 0.90f -> strings.nearLimitFriendly
        else -> strings.onTrackFriendly
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Switcher
            item {
                MonthSwitcherHeader(
                    monthKey = state.selectedMonthKey,
                    cycleStartInt = state.selectedCycle.startDateInt,
                    cycleEndInt = state.selectedCycle.endDateInt,
                    isBangla = prefs.isBangla,
                    useBanglaNumerals = prefs.useBanglaNumerals,
                    onPrev = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
            }

            // Top Big Circular Progress Meter + Safe To Spend Today + Cycle Pill
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Big Circular Progress Meter
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 18.dp.toPx()
                                val inset = strokeWidth / 2f + 4f
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val topLeft = Offset(inset, inset)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = meterColor,
                                    startAngle = 135f,
                                    sweepAngle = 270f * animatedRatio,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = strings.spentLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtil.formatCurrency(
                                        spent,
                                        prefs.currencySymbol,
                                        prefs.useBanglaNumerals
                                    ),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (overall > 0.0) {
                                    Text(
                                        text = "${strings.ofLabel} ${DateUtil.formatCurrency(overall, prefs.currencySymbol, prefs.useBanglaNumerals)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = meterColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = DateUtil.toLocalizedDigits(
                                                "${(ratio * 100f).roundToInt()}%",
                                                prefs.useBanglaNumerals
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = meterColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Friendly Status Text
                        Text(
                            text = friendlyStatus,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = meterColor,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (overall > 0.0) {
                            val daily = state.selectedMonthDailySafeSpend
                            val dailyColor = when (daily.status) {
                                DailySafeSpendStatus.SAFE -> budgetColors.safe
                                DailySafeSpendStatus.ORANGE_CAUTION -> budgetColors.caution
                                DailySafeSpendStatus.RED_LOW_REMAINING,
                                DailySafeSpendStatus.OVER_TODAY_LIMIT,
                                DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> budgetColors.alert
                                DailySafeSpendStatus.NO_BUDGET -> meterColor
                            }
                            val isOverMonthly = daily.status == DailySafeSpendStatus.OVER_MONTHLY_BUDGET
                            val todayLimitFormatted = DateUtil.formatCurrency(
                                daily.todayDailyLimit,
                                prefs.currencySymbol,
                                prefs.useBanglaNumerals
                            )
                            val highlightText = when (daily.status) {
                                DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> strings.overBudgetAmountLine(
                                    DateUtil.formatCurrency(
                                        daily.overMonthlyBudgetAmount,
                                        prefs.currencySymbol,
                                        prefs.useBanglaNumerals
                                    )
                                )
                                DailySafeSpendStatus.OVER_TODAY_LIMIT -> strings.tomorrowLimitLine(
                                    DateUtil.formatCurrency(
                                        daily.tomorrowLimit,
                                        prefs.currencySymbol,
                                        prefs.useBanglaNumerals
                                    )
                                )
                                DailySafeSpendStatus.RED_LOW_REMAINING -> strings.remainForTodayLine(
                                    DateUtil.formatCurrency(
                                        daily.safeToSpendToday,
                                        prefs.currencySymbol,
                                        prefs.useBanglaNumerals
                                    )
                                )
                                else -> strings.safeToSpendLine(
                                    DateUtil.formatCurrency(
                                        daily.safeToSpendToday,
                                        prefs.currencySymbol,
                                        prefs.useBanglaNumerals
                                    )
                                )
                            }
                            val dailyBarProgress = when (daily.status) {
                                DailySafeSpendStatus.OVER_TODAY_LIMIT,
                                DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> 1f
                                else -> daily.todaySpentRatio.coerceIn(0f, 1f)
                            }

                            // Status-tinted daily flexible highlight box
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = dailyColor.copy(alpha = 0.13f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = highlightText,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dailyColor,
                                        textAlign = TextAlign.Center
                                    )
                                    if (daily.status == DailySafeSpendStatus.RED_LOW_REMAINING) {
                                        val remPct = ((1f - daily.todaySpentRatio.coerceIn(0f, 1f)) * 100f)
                                            .roundToInt()
                                            .coerceIn(0, 100)
                                        Text(
                                            text = strings.remainForTodayDetail(
                                                remainingPercent = remPct,
                                                todayLimitFormatted = todayLimitFormatted,
                                                useBanglaNumerals = prefs.useBanglaNumerals
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dailyColor.copy(alpha = 0.88f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    CleanProgressBar(
                                        progress = dailyBarProgress,
                                        color = dailyColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        height = 9.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (daily.fixedBudget > 0.0) {
                                        Text(
                                            text = strings.flexiblePoolLine(
                                                flexibleBudgetFormatted = DateUtil.formatCurrency(
                                                    daily.flexibleBudget,
                                                    prefs.currencySymbol,
                                                    prefs.useBanglaNumerals
                                                ),
                                                fixedBudgetFormatted = DateUtil.formatCurrency(
                                                    daily.fixedBudget,
                                                    prefs.currencySymbol,
                                                    prefs.useBanglaNumerals
                                                )
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    Text(
                                        text = strings.leftForDaysText(
                                            remainingFormatted = DateUtil.formatCurrency(
                                                daily.flexibleRemainingAfterToday.coerceAtLeast(0.0),
                                                prefs.currencySymbol,
                                                prefs.useBanglaNumerals
                                            ),
                                            remainingDays = state.selectedMonthRemainingDays,
                                            isOver = isOverMonthly,
                                            overFormatted = DateUtil.formatCurrency(
                                                daily.overMonthlyBudgetAmount,
                                                prefs.currencySymbol,
                                                prefs.useBanglaNumerals
                                            ),
                                            useBanglaNumerals = prefs.useBanglaNumerals
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = strings.noBudgetSetBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Salary Start Date + Month End Date Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCycleDatePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_change_salary_date_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.changeCycleBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = { showEndDatePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_change_end_date_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.changeMonthEndBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                onCopyLastMonth(state.selectedMonthKey) { copied ->
                                    onShowMessage(
                                        if (copied) strings.copiedLastMonthMsg
                                        else strings.noLastMonthBudgetMsg
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_copy_last_month_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.copyLastMonthBtn,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Predicted Month-End Surplus/Deficit Forecast Card
            if (overall > 0.0) {
                item {
                    MonthEndForecastCard(
                        forecast = state.selectedMonthEndForecast,
                        currencySymbol = prefs.currencySymbol,
                        useBanglaNumerals = prefs.useBanglaNumerals
                    )
                }
            }

            // Category Budgets List with Green / Yellow / Red Progress Bars
            item {
                Text(
                    text = strings.categoryBudgetsLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(state.selectedMonthCategoryBudgets, key = { it.category.id }) { row ->
                val catRatio = if (row.budget > 0.0) (row.spent / row.budget).toFloat() else 0f
                val barColor = when {
                    row.budget <= 0.0 -> Color(row.category.colorHex)
                    catRatio >= 0.90f -> budgetColors.alert
                    catRatio >= 0.75f -> budgetColors.caution
                    else -> budgetColors.safe
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(row.category.colorHex).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryIconRegistry.iconFor(row.category.iconKey),
                                    contentDescription = null,
                                    tint = Color(row.category.colorHex),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = row.category.displayName(prefs.isBangla),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (row.category.isFixed) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = strings.fixedCategoryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (row.budget > 0.0) {
                                    "${DateUtil.formatCurrency(row.spent, prefs.currencySymbol, prefs.useBanglaNumerals)} / ${DateUtil.formatCurrency(row.budget, prefs.currencySymbol, prefs.useBanglaNumerals)}"
                                } else {
                                    DateUtil.formatCurrency(row.spent, prefs.currencySymbol, prefs.useBanglaNumerals)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (row.budget > 0.0 && catRatio >= 0.90f) budgetColors.alert
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (row.budget > 0.0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            CleanProgressBar(
                                progress = catRatio,
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                height = 9.dp
                            )
                        }
                    }
                }
            }

            // Budget History Section
            if (state.budgetHistory.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.budgetHistoryLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(state.budgetHistory, key = { it.monthKey }) { hist ->
                    val ok = hist.isWithinBudget
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (ok) budgetColors.safe else budgetColors.alert,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = DateUtil.monthLabel(hist.monthKey, prefs.isBangla, prefs.useBanglaNumerals),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = DateUtil.formatDateRange(
                                        hist.cycleRange.startDateInt,
                                        hist.cycleRange.endDateInt,
                                        prefs.isBangla,
                                        prefs.useBanglaNumerals
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${DateUtil.formatCurrency(hist.spentAmount, prefs.currencySymbol, prefs.useBanglaNumerals)} / ${DateUtil.formatCurrency(hist.budgetAmount, prefs.currencySymbol, prefs.useBanglaNumerals)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (ok) strings.withinBudget else strings.overLimitFriendly,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ok) budgetColors.safe else budgetColors.alert
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Edit Budget Button
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { showEditBudgetDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_budget_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.editBudgetBtn,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Per-month Salary Start Date Picker
    if (showCycleDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.toMillis(DateUtil.fromDateInt(state.selectedCycle.startDateInt))
        )
        DatePickerDialog(
            onDismissRequest = { showCycleDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val pickedInt = DateUtil.fromMillis(millis).toDateInt()
                        onUpdateSalaryStartDate(state.selectedMonthKey, pickedInt)
                    }
                    showCycleDatePicker = false
                }) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCycleDatePicker = false }) {
                    Text(strings.cancelBtn)
                }
            }
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(
                    state = datePickerState,
                    title = {
                        Text(
                            text = "${strings.editCycleDialogTitle} (${DateUtil.monthLabel(state.selectedMonthKey, prefs.isBangla, prefs.useBanglaNumerals)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                        )
                    }
                )
            }
        }
    }

    // Per-month Month End Date Picker
    if (showEndDatePicker) {
        val hasCustomEnd = (state.selectedMonthBudgetEntity?.monthEndDateInt ?: 0) > 0
        val endDatePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.toMillis(DateUtil.fromDateInt(state.selectedCycle.endDateInt))
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endDatePickerState.selectedDateMillis?.let { millis ->
                        val pickedInt = DateUtil.fromMillis(millis).toDateInt()
                        if (pickedInt < state.selectedCycle.startDateInt) {
                            onShowMessage(strings.invalidEndDateMsg)
                        } else {
                            onUpdateMonthEndDate(state.selectedMonthKey, pickedInt)
                            showEndDatePicker = false
                        }
                    } ?: run {
                        showEndDatePicker = false
                    }
                }) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasCustomEnd) {
                        TextButton(onClick = {
                            onUpdateMonthEndDate(state.selectedMonthKey, 0)
                            showEndDatePicker = false
                        }) {
                            Text(strings.resetToAutoBtn)
                        }
                    }
                    TextButton(onClick = { showEndDatePicker = false }) {
                        Text(strings.cancelBtn)
                    }
                }
            }
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(
                    state = endDatePickerState,
                    title = {
                        Text(
                            text = "${strings.editMonthEndDialogTitle} (${DateUtil.monthLabel(state.selectedMonthKey, prefs.isBangla, prefs.useBanglaNumerals)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                        )
                    }
                )
            }
        }
    }

    if (showEditBudgetDialog) {
        EditBudgetDialog(
            monthKey = state.selectedMonthKey,
            initialOverall = state.selectedMonthOverallBudget,
            initialSalaryStartDateInt = state.selectedMonthBudgetEntity?.salaryStartDateInt ?: 0,
            resolvedStartDateInt = state.selectedCycle.startDateInt,
            initialMonthEndDateInt = state.selectedMonthBudgetEntity?.monthEndDateInt ?: 0,
            resolvedEndDateInt = state.selectedCycle.endDateInt,
            categories = state.visibleCategories,
            initialCategoryBudgets = state.selectedMonthCategoryBudgetMap,
            currencySymbol = prefs.currencySymbol,
            isBangla = prefs.isBangla,
            useBanglaNumerals = prefs.useBanglaNumerals,
            onShowMessage = onShowMessage,
            onDismiss = { showEditBudgetDialog = false },
            onSave = { newOverall, newSalaryStartInt, newMonthEndInt, catMap ->
                onSaveMonthlyBudget(
                    state.selectedMonthKey,
                    newOverall,
                    newSalaryStartInt,
                    newMonthEndInt,
                    catMap
                )
                showEditBudgetDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBudgetDialog(
    monthKey: String,
    initialOverall: Double,
    initialSalaryStartDateInt: Int,
    resolvedStartDateInt: Int,
    initialMonthEndDateInt: Int,
    resolvedEndDateInt: Int,
    categories: List<CategoryEntity>,
    initialCategoryBudgets: Map<Long, Double>,
    currencySymbol: String,
    isBangla: Boolean,
    useBanglaNumerals: Boolean,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Double, Int, Int, Map<Long, Double>) -> Unit
) {
    val strings = LocalStrings.current
    var overallText by remember {
        mutableStateOf(
            if (initialOverall > 0.0) initialOverall.roundToInt().toString() else ""
        )
    }
    var salaryStartInt by remember { mutableIntStateOf(initialSalaryStartDateInt) }
    var monthEndInt by remember { mutableIntStateOf(initialMonthEndDateInt) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val catInputs = remember {
        mutableStateMapOf<Long, String>().apply {
            categories.forEach { cat ->
                val v = initialCategoryBudgets[cat.id] ?: 0.0
                put(cat.id, if (v > 0.0) v.roundToInt().toString() else "")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${strings.editBudgetBtn} • ${DateUtil.monthLabel(monthKey, isBangla, useBanglaNumerals)}")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = overallText,
                    onValueChange = { raw -> overallText = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text(strings.overallBudgetLabel) },
                    prefix = { Text("$currencySymbol ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_overall_budget_input")
                )

                // Month Salary Start Date Row
                val shownStart = if (salaryStartInt > 0) salaryStartInt else resolvedStartDateInt
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showStartPicker = true }
                        .testTag("dialog_cycle_start_date_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.cycleStartDateLabel,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = DateUtil.formatFullDate(shownStart, isBangla, useBanglaNumerals),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Month End Date Row
                val shownEnd = if (monthEndInt > 0) monthEndInt else resolvedEndDateInt
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showEndPicker = true }
                        .testTag("dialog_cycle_end_date_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.cycleEndDateLabel,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = DateUtil.formatFullDate(shownEnd, isBangla, useBanglaNumerals),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.categoryBudgetsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                categories.forEach { cat ->
                    val labelText = if (cat.isFixed) {
                        "${cat.displayName(isBangla)} (${strings.fixedCategoryLabel})"
                    } else {
                        cat.displayName(isBangla)
                    }
                    OutlinedTextField(
                        value = catInputs[cat.id] ?: "",
                        onValueChange = { raw ->
                            catInputs[cat.id] = raw.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text(labelText) },
                        prefix = { Text("$currencySymbol ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val catMap = catInputs.mapValues { (_, v) -> v.toDoubleOrNull() ?: 0.0 }
                    val enteredOverall = overallText.toDoubleOrNull() ?: 0.0
                    val sumCats = catMap.values.sum()
                    val finalOverall = if (enteredOverall > 0.0) enteredOverall else sumCats
                    onSave(finalOverall, salaryStartInt, monthEndInt, catMap)
                },
                modifier = Modifier.testTag("dialog_save_budget_btn")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )

    if (showStartPicker) {
        val currentStart = if (salaryStartInt > 0) salaryStartInt else resolvedStartDateInt
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.toMillis(DateUtil.fromDateInt(currentStart))
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        val pickedStart = DateUtil.fromMillis(it).toDateInt()
                        salaryStartInt = pickedStart
                        if (monthEndInt > 0 && monthEndInt < pickedStart) {
                            monthEndInt = 0
                        }
                    }
                    showStartPicker = false
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text(strings.cancelBtn) }
            }
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = pickerState)
            }
        }
    }

    if (showEndPicker) {
        val effectiveStart = if (salaryStartInt > 0) salaryStartInt else resolvedStartDateInt
        val currentEnd = if (monthEndInt > 0) monthEndInt else resolvedEndDateInt
        val endPickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.toMillis(DateUtil.fromDateInt(currentEnd))
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endPickerState.selectedDateMillis?.let {
                        val pickedEnd = DateUtil.fromMillis(it).toDateInt()
                        if (pickedEnd < effectiveStart) {
                            onShowMessage(strings.invalidEndDateMsg)
                        } else {
                            monthEndInt = pickedEnd
                            showEndPicker = false
                        }
                    } ?: run {
                        showEndPicker = false
                    }
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (monthEndInt > 0) {
                        TextButton(onClick = {
                            monthEndInt = 0
                            showEndPicker = false
                        }) { Text(strings.resetToAutoBtn) }
                    }
                    TextButton(onClick = { showEndPicker = false }) { Text(strings.cancelBtn) }
                }
            }
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = endPickerState)
            }
        }
    }
}
