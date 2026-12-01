package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CategorySpendingUi
import com.example.ui.ExpenseJarUiState
import com.example.ui.components.CategoryIconRegistry
import com.example.ui.components.CleanProgressBar
import com.example.ui.i18n.LocalStrings
import com.example.util.DateUtil
import kotlin.math.roundToInt

@Composable
fun MonthlySummaryScreen(
    state: ExpenseJarUiState,
    onShiftMonth: (Int) -> Unit,
    onDayTap: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val prefs = state.preferences

    val calendarCells = remember(state.selectedCycle) {
        val dates = DateUtil.enumerateDates(state.selectedCycle.startDateInt, state.selectedCycle.endDateInt)
        if (dates.isEmpty()) emptyList<Int?>()
        else {
            val firstDow = DateUtil.dayOfWeekIndex(DateUtil.fromDateInt(dates.first()))
            val padded = MutableList<Int?>(firstDow) { null }
            padded.addAll(dates)
            while (padded.size % 7 != 0) padded.add(null)
            padded.toList()
        }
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
            // Month Switcher Header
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

            // Month Total + Daily Average Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricSummaryCard(
                        label = strings.monthTotal,
                        value = DateUtil.formatCurrency(
                            state.selectedMonthTotalSpent,
                            prefs.currencySymbol,
                            prefs.useBanglaNumerals
                        ),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricSummaryCard(
                        label = strings.dailyAverage,
                        value = DateUtil.formatCurrency(
                            state.selectedMonthDailyAverage,
                            prefs.currencySymbol,
                            prefs.useBanglaNumerals
                        ),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Grid with Daily Spending Amounts
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.calendarTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tapDayToInspect,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Weekday Header Row
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DateUtil.weekdayHeaders(prefs.isBangla).forEach { wd ->
                                Text(
                                    text = wd,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Calendar Weeks
                        val weeks = calendarCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            weeks.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    week.forEach { dateInt ->
                                        if (dateInt == null) {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                            )
                                        } else {
                                            val spent = state.selectedMonthDailyTotals[dateInt] ?: 0.0
                                            val isToday = dateInt == state.todayDateInt
                                            val dayNum = DateUtil.fromDateInt(dateInt).day
                                            val bg = when {
                                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                                spent > 0.0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                else -> Color.Transparent
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(bg)
                                                    .clickable { onDayTap(dateInt) }
                                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                                    .testTag("cal_day_$dateInt"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = DateUtil.toLocalizedDigits(
                                                        dayNum.toString(),
                                                        prefs.useBanglaNumerals
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isToday || spent > 0.0) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isToday) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                if (spent > 0.0) {
                                                    Text(
                                                        text = DateUtil.formatCompactAmount(spent, prefs.useBanglaNumerals),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pie Chart by Category
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.spendingByCategory,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        if (state.selectedMonthCategoryBreakdown.isEmpty()) {
                            Text(
                                text = strings.noExpensesThisMonth,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryPieChart(
                                    slices = state.selectedMonthCategoryBreakdown,
                                    centerLabel = DateUtil.formatCompactAmount(
                                        state.selectedMonthTotalSpent,
                                        prefs.useBanglaNumerals
                                    ),
                                    currencySymbol = prefs.currencySymbol,
                                    modifier = Modifier.size(148.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.selectedMonthCategoryBreakdown.take(5).forEach { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(row.category.colorHex))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = row.category.displayName(prefs.isBangla),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val pct = DateUtil.toLocalizedDigits(
                                                "${(row.percentageOfTotal * 100f).roundToInt()}%",
                                                prefs.useBanglaNumerals
                                            )
                                            Text(
                                                text = pct,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top 3 Categories Card
            if (state.selectedMonthCategoryBreakdown.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.top3Categories,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            state.selectedMonthCategoryBreakdown.take(3).forEachIndexed { index, row ->
                                val catColor = Color(row.category.colorHex)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = catColor.copy(alpha = 0.16f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = CategoryIconRegistry.iconFor(row.category.iconKey),
                                                    contentDescription = null,
                                                    tint = catColor,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${DateUtil.toLocalizedDigits((index + 1).toString(), prefs.useBanglaNumerals)} ${row.category.displayName(prefs.isBangla)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${DateUtil.toLocalizedDigits("${(row.percentageOfTotal * 100).roundToInt()}%", prefs.useBanglaNumerals)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = DateUtil.formatCurrency(
                                                row.spent,
                                                prefs.currencySymbol,
                                                prefs.useBanglaNumerals
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    CleanProgressBar(
                                        progress = row.percentageOfTotal,
                                        color = catColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        height = 8.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
fun MonthSwitcherHeader(
    monthKey: String,
    cycleStartInt: Int,
    cycleEndInt: Int,
    isBangla: Boolean,
    useBanglaNumerals: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier.testTag("month_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous month"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DateUtil.monthLabel(monthKey, isBangla, useBanglaNumerals),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DateUtil.formatDateRange(cycleStartInt, cycleEndInt, isBangla, useBanglaNumerals),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("month_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next month"
                )
            }
        }
    }
}

@Composable
private fun MetricSummaryCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryPieChart(
    slices: List<CategorySpendingUi>,
    centerLabel: String,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 22.dp.toPx()
            val inset = strokePx / 2f + 4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            var startAngle = -90f
            slices.forEach { slice ->
                val sweep = (slice.percentageOfTotal * 360f).coerceAtLeast(1.5f)
                drawArc(
                    color = Color(slice.category.colorHex),
                    startAngle = startAngle,
                    sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
