package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.ExpenseJarUiState
import com.example.ui.MonthlyTrendPointUi
import com.example.ui.components.MonthEndForecastCard
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalBudgetColors
import com.example.util.DateUtil
import com.example.util.WrapUpImageSharer
import com.example.util.WrapUpShareData

@Composable
fun ReportsScreen(
    state: ExpenseJarUiState,
    onShiftMonth: (Int) -> Unit,
    onRequestExportCsv: () -> Unit
) {
    val strings = LocalStrings.current
    val prefs = state.preferences
    val budgetColors = LocalBudgetColors.current
    val context = LocalContext.current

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

            // Predicted Month-End Surplus / Deficit Forecast Card
            if (state.selectedMonthOverallBudget > 0.0) {
                item {
                    MonthEndForecastCard(
                        forecast = state.selectedMonthEndForecast,
                        currencySymbol = prefs.currencySymbol,
                        useBanglaNumerals = prefs.useBanglaNumerals
                    )
                }
            }

            // Month-over-Month Comparison Card
            item {
                val delta = state.monthOverMonthDeltaPercent
                val isLower = delta <= 0.0
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    (if (isLower) budgetColors.safe else budgetColors.caution).copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLower) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = if (isLower) budgetColors.safe else budgetColors.caution
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.vsLastMonth,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.monthComparisonLine(delta, prefs.useBanglaNumerals),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 6-Month Spending Trend Bar Chart
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.sixMonthTrend,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        SixMonthBarChart(
                            points = state.sixMonthTrends,
                            isBangla = prefs.isBangla,
                            useBanglaNumerals = prefs.useBanglaNumerals,
                            selectedMonthKey = state.selectedMonthKey
                        )
                    }
                }
            }

            // Logging Streak & Badges (7, 30, 100 days)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.streakAndBadges,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${DateUtil.toLocalizedDigits(state.streakInfo.currentStreak.toString(), prefs.useBanglaNumerals)} ${strings.daysLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = strings.currentStreakLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${DateUtil.toLocalizedDigits(state.streakInfo.longestStreak.toString(), prefs.useBanglaNumerals)} ${strings.daysLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = strings.longestStreakLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MilestoneBadgeTile(
                                label = strings.badge7Days,
                                unlocked = state.streakInfo.has7DayBadge,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            MilestoneBadgeTile(
                                label = strings.badge30Days,
                                unlocked = state.streakInfo.has30DayBadge,
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            MilestoneBadgeTile(
                                label = strings.badge100Days,
                                unlocked = state.streakInfo.has100DayBadge,
                                accent = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Monthly Wrap-Up Card (Share as Image + Export CSV)
            item {
                val monthTitle = DateUtil.monthLabel(state.selectedMonthKey, prefs.isBangla, prefs.useBanglaNumerals)
                val rangeText = DateUtil.formatDateRange(
                    state.selectedCycle.startDateInt,
                    state.selectedCycle.endDateInt,
                    prefs.isBangla,
                    prefs.useBanglaNumerals
                )
                val totalSpentStr = DateUtil.formatCurrency(
                    state.selectedMonthTotalSpent,
                    prefs.currencySymbol,
                    prefs.useBanglaNumerals
                )
                val dailyAvgStr = DateUtil.formatCurrency(
                    state.selectedMonthDailyAverage,
                    prefs.currencySymbol,
                    prefs.useBanglaNumerals
                )
                val topCat = state.selectedMonthCategoryBreakdown.firstOrNull()
                val budgetStatusLabel = when {
                    state.selectedMonthOverallBudget <= 0.0 -> strings.monthlyWrapUpTitle
                    state.selectedMonthTotalSpent <= state.selectedMonthOverallBudget -> strings.withinBudget
                    else -> strings.overLimitFriendly
                }

                Card(
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = strings.monthlyWrapUpTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                                    )
                                    Text(
                                        text = monthTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = budgetStatusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Text(
                                text = totalSpentStr,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = strings.topCategoryLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = topCat?.category?.displayName(prefs.isBangla) ?: "—",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = strings.transactionsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = DateUtil.toLocalizedDigits(
                                            state.selectedMonthExpenses.size.toString(),
                                            prefs.useBanglaNumerals
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val shareData = WrapUpShareData(
                                            appName = strings.appName,
                                            monthTitle = monthTitle,
                                            cycleRangeText = rangeText,
                                            totalSpentText = totalSpentStr,
                                            budgetStatusText = budgetStatusLabel,
                                            dailyAverageText = dailyAvgStr,
                                            entriesCountText = DateUtil.toLocalizedDigits(
                                                state.selectedMonthExpenses.size.toString(),
                                                prefs.useBanglaNumerals
                                            ),
                                            streakText = "${DateUtil.toLocalizedDigits(state.streakInfo.currentStreak.toString(), prefs.useBanglaNumerals)}d",
                                            topCategories = state.selectedMonthCategoryBreakdown.take(3).map {
                                                it.category.displayName(prefs.isBangla) to DateUtil.formatCurrency(
                                                    it.spent,
                                                    prefs.currencySymbol,
                                                    prefs.useBanglaNumerals
                                                )
                                            },
                                            privacyFooter = strings.privacyMessage
                                        )
                                        WrapUpImageSharer.shareWrapUpCard(context, shareData)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.onPrimary,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reports_share_wrapup_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.shareAsImageBtn, style = MaterialTheme.typography.labelLarge)
                                }

                                OutlinedButton(
                                    onClick = onRequestExportCsv,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f)),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reports_export_csv_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.exportCsvBtn, style = MaterialTheme.typography.labelLarge)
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
private fun SixMonthBarChart(
    points: List<MonthlyTrendPointUi>,
    isBangla: Boolean,
    useBanglaNumerals: Boolean,
    selectedMonthKey: String
) {
    val maxVal = points.maxOfOrNull { maxOf(it.spent, it.budget) }?.coerceAtLeast(1.0) ?: 1.0
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val budgetTickColor = MaterialTheme.colorScheme.secondary

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val slotW = size.width / points.size
            val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = idx * slotW + slotW / 2f
                val barHeight = ((pt.spent / maxVal).toFloat() * (size.height - 16.dp.toPx())).coerceAtLeast(4.dp.toPx())
                val isCurrent = pt.monthKey == selectedMonthKey

                drawRoundRect(
                    color = if (isCurrent) primaryColor else mutedColor,
                    topLeft = Offset(centerX - barW / 2f, size.height - barHeight),
                    size = Size(barW, barHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )

                if (pt.budget > 0.0) {
                    val budgetY = size.height - ((pt.budget / maxVal).toFloat() * (size.height - 16.dp.toPx()))
                    drawLine(
                        color = budgetTickColor,
                        start = Offset(centerX - barW * 0.65f, budgetY),
                        end = Offset(centerX + barW * 0.65f, budgetY),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = DateUtil.shortMonthLabel(pt.monthKey, isBangla),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (pt.monthKey == selectedMonthKey) FontWeight.Bold else FontWeight.Normal,
                        color = if (pt.monthKey == selectedMonthKey) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DateUtil.formatCompactAmount(pt.spent, useBanglaNumerals),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    label: String,
    unlocked: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val bg = if (unlocked) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val content = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, if (unlocked) accent.copy(alpha = 0.4f) else Color.Transparent),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = label,
                tint = content,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium,
                color = content,
                textAlign = TextAlign.Center
            )
        }
    }
}
