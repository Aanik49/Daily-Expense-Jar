package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.domain.DailySafeSpendStatus
import com.example.ui.ExpenseItemUi
import com.example.ui.ExpenseJarUiState
import com.example.ui.GroupedExpenseUi
import com.example.ui.components.CategoryIconRegistry
import com.example.ui.components.CleanProgressBar
import com.example.ui.components.CompactMonthEndForecastRow
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalBudgetColors
import com.example.util.DateUtil
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: ExpenseJarUiState,
    onCategoryTap: (CategoryEntity) -> Unit,
    onQuickAddTap: () -> Unit,
    onOpenDailyList: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenReports: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onUndoLatestExpense: (ExpenseEntity) -> Unit
) {
    val strings = LocalStrings.current
    val prefs = state.preferences
    val budgetColors = LocalBudgetColors.current
    val expandedTodayGroups = remember { mutableStateMapOf<Long, Boolean>() }

    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..11 -> strings.goodMorning
        in 12..16 -> strings.goodAfternoon
        else -> strings.goodEvening
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = if (maxWidth >= 560.dp) 5 else 3
        val flexibleCategories = state.visibleCategories.filter { !it.isFixed }
        val gridSlots: List<HomeCategorySlot> = flexibleCategories.map { HomeCategorySlot.Category(it) } +
            HomeCategorySlot.AddNew
        val gridRows = gridSlots.chunked(gridColumns)

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Greeting Bar + Streak + Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.streakInfo.currentStreak > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = strings.streakDayLabel,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = DateUtil.toLocalizedDigits(
                                            state.streakInfo.currentStreak.toString(),
                                            prefs.useBanglaNumerals
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("home_theme_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = strings.switchThemeDesc,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Hero Today + Monthly Budget Progress Card
            item {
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
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenDailyList)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("home_today_total_card"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.todayTotal,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.90f)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = DateUtil.formatCurrency(
                                            state.todayTotal,
                                            prefs.currencySymbol,
                                            prefs.useBanglaNumerals
                                        ),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenDailyList)
                                        .testTag("home_daily_list_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.viewAll,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (state.activeOverallBudget > 0.0) {
                                val daily = state.activeDailySafeSpend
                                val barTarget = when (daily.status) {
                                    DailySafeSpendStatus.OVER_TODAY_LIMIT,
                                    DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> 1f
                                    else -> daily.todaySpentRatio.coerceIn(0f, 1f)
                                }
                                val animatedBarProgress by animateFloatAsState(
                                    targetValue = barTarget,
                                    animationSpec = tween(500),
                                    label = "homeDailyLimitProgress"
                                )
                                val statusColor = when (daily.status) {
                                    DailySafeSpendStatus.SAFE -> budgetColors.safe
                                    DailySafeSpendStatus.ORANGE_CAUTION -> budgetColors.caution
                                    DailySafeSpendStatus.RED_LOW_REMAINING,
                                    DailySafeSpendStatus.OVER_TODAY_LIMIT,
                                    DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> budgetColors.alert
                                    DailySafeSpendStatus.NO_BUDGET -> budgetColors.safe
                                }
                                val isOverMonthly = daily.status == DailySafeSpendStatus.OVER_MONTHLY_BUDGET
                                val todayLimitFormatted = DateUtil.formatCurrency(
                                    daily.todayDailyLimit,
                                    prefs.currencySymbol,
                                    prefs.useBanglaNumerals
                                )

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(onClick = onOpenBudget)
                                        .testTag("home_budget_progress_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(15.dp)
                                    ) {
                                        // Explicit "This month" label + total spent (fixed + flexible) / overall budget
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            ) {
                                                Text(
                                                    text = strings.thisMonthLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = "${DateUtil.formatCurrency(state.activeCycleSpent, prefs.currencySymbol, prefs.useBanglaNumerals)} ${strings.ofLabel} ${DateUtil.formatCurrency(state.activeOverallBudget, prefs.currencySymbol, prefs.useBanglaNumerals)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        if (daily.fixedBudget > 0.0) {
                                            Spacer(modifier = Modifier.height(6.dp))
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Thick Today's Flexible Limit progress bar (Green <50%, Orange >=50%, Red >=90% / over)
                                        CleanProgressBar(
                                            progress = animatedBarProgress,
                                            color = statusColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            height = 13.dp
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Prominent status-colored daily limit banner
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = statusColor.copy(alpha = 0.13f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("home_safe_to_spend_banner")
                                        ) {
                                            when (daily.status) {
                                                DailySafeSpendStatus.OVER_MONTHLY_BUDGET -> {
                                                    val overFormatted = DateUtil.formatCurrency(
                                                        daily.overMonthlyBudgetAmount,
                                                        prefs.currencySymbol,
                                                        prefs.useBanglaNumerals
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(statusColor)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = strings.overBudgetAmountLine(overFormatted),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusColor
                                                        )
                                                    }
                                                }

                                                DailySafeSpendStatus.OVER_TODAY_LIMIT -> {
                                                    val tomorrowFormatted = DateUtil.formatCurrency(
                                                        daily.tomorrowLimit,
                                                        prefs.currencySymbol,
                                                        prefs.useBanglaNumerals
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(statusColor)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = strings.tomorrowLimitLine(tomorrowFormatted),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusColor
                                                        )
                                                    }
                                                }

                                                DailySafeSpendStatus.RED_LOW_REMAINING -> {
                                                    val remPct = ((1f - daily.todaySpentRatio.coerceIn(0f, 1f)) * 100f)
                                                        .roundToInt()
                                                        .coerceIn(0, 100)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(10.dp)
                                                                    .clip(CircleShape)
                                                                    .background(statusColor)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Column {
                                                                Text(
                                                                    text = strings.remainForTodayLabel,
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = statusColor
                                                                )
                                                                Text(
                                                                    text = strings.remainForTodayDetail(
                                                                        remainingPercent = remPct,
                                                                        todayLimitFormatted = todayLimitFormatted,
                                                                        useBanglaNumerals = prefs.useBanglaNumerals
                                                                    ),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = statusColor.copy(alpha = 0.85f)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = DateUtil.formatCurrency(
                                                                daily.safeToSpendToday,
                                                                prefs.currencySymbol,
                                                                prefs.useBanglaNumerals
                                                            ),
                                                            style = MaterialTheme.typography.headlineSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusColor
                                                        )
                                                    }
                                                }

                                                else -> {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(10.dp)
                                                                    .clip(CircleShape)
                                                                    .background(statusColor)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = strings.safeTodayLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = statusColor
                                                            )
                                                        }
                                                        Text(
                                                            text = DateUtil.formatCurrency(
                                                                daily.safeToSpendToday,
                                                                prefs.currencySymbol,
                                                                prefs.useBanglaNumerals
                                                            ),
                                                            style = MaterialTheme.typography.headlineSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = statusColor
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = strings.leftForDaysText(
                                                remainingFormatted = DateUtil.formatCurrency(
                                                    daily.flexibleRemainingAfterToday.coerceAtLeast(0.0),
                                                    prefs.currencySymbol,
                                                    prefs.useBanglaNumerals
                                                ),
                                                remainingDays = state.activeRemainingDays,
                                                isOver = isOverMonthly,
                                                overFormatted = DateUtil.formatCurrency(
                                                    daily.overMonthlyBudgetAmount,
                                                    prefs.currencySymbol,
                                                    prefs.useBanglaNumerals
                                                ),
                                                useBanglaNumerals = prefs.useBanglaNumerals
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        CompactMonthEndForecastRow(
                                            forecast = state.activeMonthEndForecast,
                                            currencySymbol = prefs.currencySymbol,
                                            useBanglaNumerals = prefs.useBanglaNumerals,
                                            onClick = onOpenReports
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenBudget)
                                        .testTag("home_set_budget_cta")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.setBudgetCta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // One-line Last Entry Strip with instant Undo
            state.latestExpense?.let { latest ->
                item {
                    val catName = latest.category?.displayName(prefs.isBangla)
                        ?: if (prefs.isBangla) "অন্যান্য" else "Others"
                    val amountText = DateUtil.formatCurrency(
                        latest.expense.amount,
                        prefs.currencySymbol,
                        prefs.useBanglaNumerals
                    )
                    val agoText = DateUtil.formatRelativeAgo(
                        createdAtMillis = latest.expense.createdAtMillis,
                        isBangla = prefs.isBangla,
                        useBanglaNumerals = prefs.useBanglaNumerals
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onEditExpense(latest.expense) }
                            .testTag("home_last_entry_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.lastEntryPrefix}: $catName $amountText, $agoText",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onUndoLatestExpense(latest.expense) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("home_last_entry_undo_btn")
                            ) {
                                Text(
                                    text = strings.undoBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Quick Add Category Grid Header
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.tapToAddTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.tapToAddHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f)
                    )
                }
            }

            // Category Grid + "+ Add" tile
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_category_grid"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gridRows.forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                when (slot) {
                                    is HomeCategorySlot.Category -> {
                                        QuickCategoryTile(
                                            category = slot.category,
                                            isBangla = prefs.isBangla,
                                            onClick = { onCategoryTap(slot.category) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("home_cat_${slot.category.iconKey}")
                                        )
                                    }

                                    HomeCategorySlot.AddNew -> {
                                        AddCategoryTile(
                                            label = strings.addTileLabel,
                                            onClick = onQuickAddTap,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("home_add_expense_tile")
                                        )
                                    }
                                }
                            }
                            repeat(gridColumns - rowSlots.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Today's Entries Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.todayEntries,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.todayExpenses.isNotEmpty()) {
                        TextButton(
                            onClick = onOpenDailyList,
                            modifier = Modifier.testTag("home_view_all_today_btn")
                        ) {
                            Text(strings.viewAll)
                        }
                    }
                }
            }

            if (state.todayExpenses.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.noExpensesToday,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.noExpensesTodaySub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(state.todayGroupedExpenses, key = { "today_group_${it.categoryId}" }) { group ->
                    val isExpanded = expandedTodayGroups[group.categoryId] == true
                    GroupedExpenseRowCard(
                        group = group,
                        isBangla = prefs.isBangla,
                        currencySymbol = prefs.currencySymbol,
                        useBanglaNumerals = prefs.useBanglaNumerals,
                        expanded = isExpanded,
                        onHeaderClick = {
                            if (group.entries.size == 1) {
                                onEditExpense(group.entries.first().expense)
                            } else {
                                expandedTodayGroups[group.categoryId] = !isExpanded
                            }
                        },
                        onEditEntry = onEditExpense,
                        showInlineChildren = true,
                        modifier = Modifier.testTag("today_group_${group.categoryId}")
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun QuickCategoryTile(
    category: CategoryEntity,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = Color(category.colorHex)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryIconRegistry.iconFor(category.iconKey),
                    contentDescription = category.displayName(isBangla),
                    tint = catColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = category.displayName(isBangla),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private sealed interface HomeCategorySlot {
    data class Category(val category: CategoryEntity) : HomeCategorySlot
    data object AddNew : HomeCategorySlot
}

@Composable
private fun AddCategoryTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = label,
                    tint = primary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun GroupedExpenseRowCard(
    group: GroupedExpenseUi,
    isBangla: Boolean,
    currencySymbol: String,
    useBanglaNumerals: Boolean,
    expanded: Boolean,
    onHeaderClick: () -> Unit,
    onEditEntry: (ExpenseEntity) -> Unit,
    showInlineChildren: Boolean = true,
    modifier: Modifier = Modifier
) {
    val catColor = group.category?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary
    val catName = group.category?.displayName(isBangla) ?: if (isBangla) "অন্যান্য" else "Others"
    val isGrouped = group.entries.size > 1
    val singleEntry = group.entries.firstOrNull()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIconRegistry.iconFor(group.category?.iconKey ?: "others"),
                        contentDescription = catName,
                        tint = catColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = catName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isGrouped) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = catColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "×${DateUtil.toLocalizedDigits(group.entries.size.toString(), useBanglaNumerals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = catColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val subtitle = if (isGrouped) {
                        val parts = group.entries.joinToString(" + ") { entry ->
                            DateUtil.formatCurrency(entry.expense.amount, currencySymbol, useBanglaNumerals)
                        }
                        "($parts)"
                    } else if (singleEntry != null) {
                        buildString {
                            if (singleEntry.expense.note.isNotBlank()) {
                                append(singleEntry.expense.note)
                                append(" • ")
                            }
                            append(DateUtil.formatTime(singleEntry.expense.timeMinutes, isBangla, useBanglaNumerals))
                        }
                    } else {
                        ""
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DateUtil.formatCurrency(
                            group.totalAmount,
                            currencySymbol,
                            useBanglaNumerals
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isGrouped) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isGrouped && showInlineChildren) {
                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        group.entries.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onEditEntry(entry.expense) }
                                    .padding(start = 68.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val detailText = buildString {
                                    if (entry.expense.note.isNotBlank()) {
                                        append(entry.expense.note)
                                        append(" • ")
                                    }
                                    append(DateUtil.formatTime(entry.expense.timeMinutes, isBangla, useBanglaNumerals))
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = DateUtil.formatCurrency(
                                        entry.expense.amount,
                                        currencySymbol,
                                        useBanglaNumerals
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (index < group.entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 68.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseRowCard(
    item: ExpenseItemUi,
    isBangla: Boolean,
    currencySymbol: String,
    useBanglaNumerals: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = item.category?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary
    val catName = item.category?.displayName(isBangla) ?: if (isBangla) "অন্যান্য" else "Others"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryIconRegistry.iconFor(item.category?.iconKey ?: "others"),
                    contentDescription = catName,
                    tint = catColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = catName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (item.expense.note.isNotBlank()) {
                        append(item.expense.note)
                        append(" • ")
                    }
                    append(DateUtil.formatTime(item.expense.timeMinutes, isBangla, useBanglaNumerals))
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = DateUtil.formatCurrency(
                    item.expense.amount,
                    currencySymbol,
                    useBanglaNumerals
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
