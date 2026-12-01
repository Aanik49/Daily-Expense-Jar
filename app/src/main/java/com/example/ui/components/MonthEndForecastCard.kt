package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MonthEndForecast
import com.example.domain.MonthEndForecastStatus
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalBudgetColors
import com.example.util.DateUtil
import kotlin.math.abs
import kotlin.math.max

@Composable
fun MonthEndForecastCard(
    forecast: MonthEndForecast,
    currencySymbol: String,
    useBanglaNumerals: Boolean,
    modifier: Modifier = Modifier
) {
    if (forecast.status == MonthEndForecastStatus.NO_BUDGET || forecast.overallBudget <= 0.0) return

    val strings = LocalStrings.current
    val budgetColors = LocalBudgetColors.current

    val statusColor = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> budgetColors.safe
        MonthEndForecastStatus.DEFICIT -> budgetColors.alert
        MonthEndForecastStatus.ON_TARGET -> MaterialTheme.colorScheme.primary
        MonthEndForecastStatus.NO_BUDGET -> MaterialTheme.colorScheme.primary
    }
    val statusIcon = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> Icons.Rounded.TrendingUp
        MonthEndForecastStatus.DEFICIT -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.CheckCircle
    }
    val statusLabel = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> if (forecast.isCycleCompleted) strings.finalSurplusLabel else strings.predictedSurplusLabel
        MonthEndForecastStatus.DEFICIT -> if (forecast.isCycleCompleted) strings.finalDeficitLabel else strings.predictedDeficitLabel
        else -> strings.predictedOnTargetLabel
    }

    val absBalanceFormatted = DateUtil.formatCurrency(
        abs(forecast.predictedBalance),
        currencySymbol,
        useBanglaNumerals
    )
    val signedBalanceText = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> "+$absBalanceFormatted"
        MonthEndForecastStatus.DEFICIT -> "-$absBalanceFormatted"
        else -> absBalanceFormatted
    }

    val burnFormatted = DateUtil.formatCurrency(
        forecast.flexibleDailyBurnRate,
        currencySymbol,
        useBanglaNumerals
    )
    val targetPaceFormatted = DateUtil.formatCurrency(
        forecast.targetDailyFlexibleRate,
        currencySymbol,
        useBanglaNumerals
    )
    val projectedTotalFormatted = DateUtil.formatCurrency(
        forecast.projectedTotalMonthEnd,
        currencySymbol,
        useBanglaNumerals
    )
    val budgetFormatted = DateUtil.formatCurrency(
        forecast.overallBudget,
        currencySymbol,
        useBanglaNumerals
    )
    val fixedExpectedFormatted = DateUtil.formatCurrency(
        forecast.expectedFixedTotal,
        currencySymbol,
        useBanglaNumerals
    )

    val scaleMax = max(forecast.overallBudget, forecast.projectedTotalMonthEnd).coerceAtLeast(1.0)
    val rawProjectedRatio = (forecast.projectedTotalMonthEnd / scaleMax).toFloat().coerceIn(0f, 1f)
    val budgetMarkerRatio = (forecast.overallBudget / scaleMax).toFloat().coerceIn(0.05f, 1f)
    val animatedProjectedRatio by animateFloatAsState(
        targetValue = rawProjectedRatio,
        animationSpec = tween(550),
        label = "monthEndProjectedGauge"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("month_end_forecast_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            statusColor.copy(alpha = 0.09f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header Row: Title + Day Progress Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusLabel,
                                tint = statusColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.monthEndForecastTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (forecast.isCycleCompleted) strings.finalResultBadge else strings.dailyForecastBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = strings.dayProgressBadge(
                                elapsedDays = forecast.elapsedDays,
                                totalDays = forecast.totalDays,
                                useBanglaNumerals = useBanglaNumerals
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hero Surplus / Deficit Amount + Status Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = signedBalanceText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.testTag("forecast_balance_amount")
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Visual Projected Spend vs Monthly Budget Gauge
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val markerColor = MaterialTheme.colorScheme.onSurface
                val baseFillColor = if (forecast.status == MonthEndForecastStatus.DEFICIT) {
                    budgetColors.caution.copy(alpha = 0.78f)
                } else {
                    statusColor
                }
                val overshootColor = budgetColors.alert

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                ) {
                    val barHeight = 11.dp.toPx()
                    val barTop = (size.height - barHeight) / 2f
                    val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

                    // Track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, barTop),
                        size = Size(size.width, barHeight),
                        cornerRadius = radius
                    )

                    val projectedW = size.width * animatedProjectedRatio
                    val budgetX = size.width * budgetMarkerRatio

                    if (projectedW > 0f) {
                        if (forecast.status == MonthEndForecastStatus.DEFICIT && projectedW > budgetX) {
                            // Full projected bar in overshoot red, then safe base segment up to budget marker
                            drawRoundRect(
                                color = overshootColor,
                                topLeft = Offset(0f, barTop),
                                size = Size(projectedW, barHeight),
                                cornerRadius = radius
                            )
                            drawRoundRect(
                                color = baseFillColor,
                                topLeft = Offset(0f, barTop),
                                size = Size(budgetX, barHeight),
                                cornerRadius = radius
                            )
                        } else {
                            drawRoundRect(
                                color = statusColor,
                                topLeft = Offset(0f, barTop),
                                size = Size(projectedW.coerceAtLeast(barHeight), barHeight),
                                cornerRadius = radius
                            )
                        }
                    }

                    // Budget marker vertical tick
                    val tickX = budgetX.coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                    drawLine(
                        color = markerColor,
                        start = Offset(tickX, 1.dp.toPx()),
                        end = Offset(tickX, size.height - 1.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.projectedTotalLabel}: $projectedTotalFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.budgetTargetMarkerLabel}: $budgetFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3-Metric Breakdown Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ForecastMetricPill(
                        label = strings.flexBurnRateLabel,
                        value = strings.perDayShort(burnFormatted),
                        valueColor = if (forecast.status == MonthEndForecastStatus.DEFICIT &&
                            forecast.flexibleDailyBurnRate > forecast.targetDailyFlexibleRate
                        ) {
                            budgetColors.alert
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ForecastMetricPill(
                        label = strings.targetPaceLabel,
                        value = strings.perDayShort(targetPaceFormatted),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    ForecastMetricPill(
                        label = strings.projectedTotalLabel,
                        value = projectedTotalFormatted,
                        valueColor = statusColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strings.forecastSummaryLine(
                        burnFormatted = burnFormatted,
                        fixedFormatted = fixedExpectedFormatted,
                        hasFixed = forecast.expectedFixedTotal > 0.0,
                        isCompleted = forecast.isCycleCompleted
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ForecastMetricPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactMonthEndForecastRow(
    forecast: MonthEndForecast,
    currencySymbol: String,
    useBanglaNumerals: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (forecast.status == MonthEndForecastStatus.NO_BUDGET || forecast.overallBudget <= 0.0) return

    val strings = LocalStrings.current
    val budgetColors = LocalBudgetColors.current

    val statusColor = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> budgetColors.safe
        MonthEndForecastStatus.DEFICIT -> budgetColors.alert
        else -> MaterialTheme.colorScheme.primary
    }
    val statusIcon = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> Icons.Rounded.TrendingUp
        MonthEndForecastStatus.DEFICIT -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.CheckCircle
    }
    val shortStatus = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> strings.predictedSurplusLabel
        MonthEndForecastStatus.DEFICIT -> strings.predictedDeficitLabel
        else -> strings.predictedOnTargetLabel
    }

    val absBalanceFormatted = DateUtil.formatCurrency(
        abs(forecast.predictedBalance),
        currencySymbol,
        useBanglaNumerals
    )
    val signedBalanceText = when (forecast.status) {
        MonthEndForecastStatus.SURPLUS -> "+$absBalanceFormatted"
        MonthEndForecastStatus.DEFICIT -> "-$absBalanceFormatted"
        else -> absBalanceFormatted
    }
    val burnFormatted = DateUtil.formatCurrency(
        forecast.flexibleDailyBurnRate,
        currencySymbol,
        useBanglaNumerals
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("home_month_end_forecast_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = shortStatus,
                    tint = statusColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = shortStatus,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.compactFlexBurnLine(burnFormatted),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = signedBalanceText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
