package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.components.CategoryIconRegistry
import com.example.ui.i18n.LocalStrings
import com.example.util.DateUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseSheet(
    categories: List<CategoryEntity>,
    initialCategoryId: Long,
    initialDateInt: Int,
    editingExpense: ExpenseEntity?,
    currencySymbol: String,
    useBanglaNumerals: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        categoryId: Long,
        amount: Double,
        note: String,
        dateInt: Int,
        timeMinutes: Int
    ) -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val fallbackCatId = categories.firstOrNull()?.id ?: 1L
    var selectedCategoryId by remember(editingExpense, initialCategoryId) {
        mutableLongStateOf(
            editingExpense?.categoryId
                ?: if (initialCategoryId > 0L) initialCategoryId else fallbackCatId
        )
    }
    var amountExpression by remember(editingExpense) {
        mutableStateOf(
            if (editingExpense != null) {
                val amt = editingExpense.amount
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } else ""
        )
    }
    var note by remember(editingExpense) { mutableStateOf(editingExpense?.note ?: "") }
    var dateInt by remember(editingExpense, initialDateInt) {
        mutableIntStateOf(editingExpense?.dateInt ?: initialDateInt)
    }
    var timeMinutes by remember(editingExpense) {
        mutableIntStateOf(editingExpense?.timeMinutes ?: DateUtil.nowTimeMinutes())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val evaluatedAmount = remember(amountExpression) { evaluateSimpleSum(amountExpression) }
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.firstOrNull()
    val accentColor = selectedCategory?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingExpense != null) strings.editExpenseTitle else strings.addExpenseTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Date & Time quick pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val todayInt = DateUtil.todayInt()
                    val dateLabel = when (dateInt) {
                        todayInt -> strings.todayLabel
                        DateUtil.addDays(todayInt, -1) -> strings.yesterdayLabel
                        else -> DateUtil.formatShortDate(dateInt, strings.isBangla, useBanglaNumerals)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                            .testTag("expense_date_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(dateLabel, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTimePicker = true }
                            .testTag("expense_time_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = DateUtil.formatTime(timeMinutes, strings.isBangla, useBanglaNumerals),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Pill Strip
            val categoryRowState = rememberLazyListState()
            LaunchedEffect(initialCategoryId, editingExpense) {
                val targetIndex = categories.indexOfFirst { it.id == selectedCategoryId }
                if (targetIndex > 0) {
                    categoryRowState.scrollToItem(targetIndex)
                }
            }
            LazyRow(
                state = categoryRowState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val isSelected = cat.id == selectedCategoryId
                    val catColor = Color(cat.colorHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) catColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) catColor else Color.Transparent
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedCategoryId = cat.id }
                            .testTag("sheet_cat_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIconRegistry.iconFor(cat.iconKey),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cat.displayName(strings.isBangla),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) catColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount Display Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = accentColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    val displayExpr = if (amountExpression.isEmpty()) {
                        DateUtil.toLocalizedDigits("0", useBanglaNumerals)
                    } else {
                        DateUtil.toLocalizedDigits(amountExpression, useBanglaNumerals)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currencySymbol,
                            style = MaterialTheme.typography.headlineMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = displayExpr,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (amountExpression.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("amount_display_text")
                        )
                    }
                    if (amountExpression.contains("+") && evaluatedAmount > 0.0) {
                        Text(
                            text = "= ${DateUtil.formatCurrency(evaluatedAmount, currencySymbol, useBanglaNumerals)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Optional Note Input
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 80) note = it },
                placeholder = { Text(strings.notePlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Custom Fast Tactile Number Pad
            val padRows = listOf(
                listOf("1", "2", "3", "+"),
                listOf("4", "5", "6", "C"),
                listOf("7", "8", "9", "DEL"),
                listOf(".", "0", "00", "SAVE")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                padRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            if (key == "SAVE") {
                                Button(
                                    onClick = {
                                        if (evaluatedAmount > 0.0) {
                                            onSave(
                                                editingExpense?.id ?: 0L,
                                                selectedCategoryId,
                                                evaluatedAmount,
                                                note,
                                                dateInt,
                                                timeMinutes
                                            )
                                        }
                                    },
                                    enabled = evaluatedAmount > 0.0,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("save_expense_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = strings.saveBtn,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                val isActionKey = key in listOf("+", "C", "DEL")
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isActionKey) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            amountExpression = applyKeyToExpression(amountExpression, key)
                                        }
                                        .testTag("numpad_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "Backspace",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = DateUtil.toLocalizedDigits(key, useBanglaNumerals),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActionKey) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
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

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.toMillis(DateUtil.fromDateInt(dateInt))
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dateInt = DateUtil.fromMillis(millis).toDateInt()
                    }
                    showDatePicker = false
                }) {
                    Text(strings.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelBtn)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = timeMinutes / 60,
            initialMinute = timeMinutes % 60
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timePickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimePicker = false }) {
                            Text(strings.cancelBtn)
                        }
                        TextButton(onClick = {
                            timeMinutes = timePickerState.hour * 60 + timePickerState.minute
                            showTimePicker = false
                        }) {
                            Text(strings.saveBtn)
                        }
                    }
                }
            }
        }
    }
}

private fun applyKeyToExpression(current: String, key: String): String {
    return when (key) {
        "C" -> ""
        "DEL" -> if (current.isNotEmpty()) current.dropLast(1) else ""
        "+" -> {
            if (current.isEmpty() || current.endsWith("+") || current.endsWith(".")) current
            else "$current+"
        }
        "." -> {
            val lastPart = current.substringAfterLast('+')
            if (lastPart.contains('.')) current
            else if (lastPart.isEmpty()) "${current}0."
            else "$current."
        }
        "00" -> {
            val lastPart = current.substringAfterLast('+')
            if (lastPart.isEmpty() || current.length >= 14) current else "${current}00"
        }
        else -> {
            if (current.length >= 15) current else current + key
        }
    }
}

private fun evaluateSimpleSum(expr: String): Double {
    if (expr.isBlank()) return 0.0
    return expr.split("+")
        .mapNotNull { it.trim().toDoubleOrNull() }
        .sum()
}
