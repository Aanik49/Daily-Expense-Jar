package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.BudgetMonthEntity
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseJarDatabase
import com.example.util.DateUtil
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class ExpenseRepository(private val db: ExpenseJarDatabase) {

    private val categoryDao = db.categoryDao()
    private val expenseDao = db.expenseDao()
    private val budgetDao = db.budgetDao()

    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val visibleCategories: Flow<List<CategoryEntity>> = categoryDao.observeVisibleCategories()
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val allBudgetMonths: Flow<List<BudgetMonthEntity>> = budgetDao.observeAllBudgetMonths()
    val allCategoryBudgets: Flow<List<CategoryBudgetEntity>> = budgetDao.observeAllCategoryBudgets()

    suspend fun ensureDefaultCategories() {
        if (categoryDao.countCategories() == 0) {
            categoryDao.insertCategories(ExpenseJarDatabase.defaultCategories)
        }
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return if (expense.id == 0L) {
            expenseDao.insertExpense(expense)
        } else {
            expenseDao.updateExpense(expense)
            expense.id
        }
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.deleteExpenseById(id)
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            val all = categoryDao.getAllCategoriesOnce()
            val nextOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1
            categoryDao.insertCategory(category.copy(sortOrder = nextOrder))
        } else {
            categoryDao.updateCategory(category)
            category.id
        }
    }

    suspend fun toggleCategoryHidden(category: CategoryEntity) {
        categoryDao.updateCategory(category.copy(isHidden = !category.isHidden))
    }

    suspend fun moveCategory(categoryId: Long, moveUp: Boolean) {
        val current = categoryDao.getAllCategoriesOnce().sortedBy { it.sortOrder }.toMutableList()
        val index = current.indexOfFirst { it.id == categoryId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in current.indices) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        val updated = current.mapIndexed { idx, cat -> cat.copy(sortOrder = idx) }
        categoryDao.updateCategories(updated)
    }

    suspend fun saveMonthlyBudget(
        monthKey: String,
        overallBudget: Double,
        salaryStartDateInt: Int,
        monthEndDateInt: Int = 0,
        categoryAmounts: Map<Long, Double>
    ) {
        db.withTransaction {
            budgetDao.upsertBudgetMonth(
                BudgetMonthEntity(
                    monthKey = monthKey,
                    overallBudget = overallBudget.coerceAtLeast(0.0),
                    salaryStartDateInt = salaryStartDateInt,
                    monthEndDateInt = monthEndDateInt
                )
            )
            budgetDao.deleteCategoryBudgetsForMonth(monthKey)
            val rows = categoryAmounts
                .filterValues { it > 0.0 }
                .map { (catId, amt) ->
                    CategoryBudgetEntity(
                        monthKey = monthKey,
                        categoryId = catId,
                        amount = amt
                    )
                }
            if (rows.isNotEmpty()) {
                budgetDao.upsertCategoryBudgets(rows)
            }
        }
    }

    suspend fun updateMonthSalaryStartDate(monthKey: String, salaryStartDateInt: Int) {
        val existing = budgetDao.getBudgetMonthOnce(monthKey)
        val existingEnd = existing?.monthEndDateInt ?: 0
        val safeEnd = if (existingEnd > 0 && salaryStartDateInt > 0 && existingEnd < salaryStartDateInt) {
            0
        } else {
            existingEnd
        }
        budgetDao.upsertBudgetMonth(
            BudgetMonthEntity(
                monthKey = monthKey,
                overallBudget = existing?.overallBudget ?: 0.0,
                salaryStartDateInt = salaryStartDateInt,
                monthEndDateInt = safeEnd
            )
        )
    }

    suspend fun updateMonthEndDate(monthKey: String, monthEndDateInt: Int) {
        val existing = budgetDao.getBudgetMonthOnce(monthKey)
        budgetDao.upsertBudgetMonth(
            BudgetMonthEntity(
                monthKey = monthKey,
                overallBudget = existing?.overallBudget ?: 0.0,
                salaryStartDateInt = existing?.salaryStartDateInt ?: 0,
                monthEndDateInt = monthEndDateInt
            )
        )
    }

    /**
     * Copies overall budget and category budgets from the previous month to [targetMonthKey].
     * Preserves any custom salary start/end dates already set on [targetMonthKey].
     * Returns true if a previous month budget existed and was copied.
     */
    suspend fun copyPreviousMonthBudget(targetMonthKey: String): Boolean {
        val prevKey = DateUtil.shiftMonthKey(targetMonthKey, -1)
        val prevBudget = budgetDao.getBudgetMonthOnce(prevKey) ?: return false
        if (prevBudget.overallBudget <= 0.0) return false
        val prevCats = budgetDao.getCategoryBudgetsForMonthOnce(prevKey)
        val existingTarget = budgetDao.getBudgetMonthOnce(targetMonthKey)

        db.withTransaction {
            budgetDao.upsertBudgetMonth(
                BudgetMonthEntity(
                    monthKey = targetMonthKey,
                    overallBudget = prevBudget.overallBudget,
                    salaryStartDateInt = existingTarget?.salaryStartDateInt ?: 0,
                    monthEndDateInt = existingTarget?.monthEndDateInt ?: 0
                )
            )
            budgetDao.deleteCategoryBudgetsForMonth(targetMonthKey)
            if (prevCats.isNotEmpty()) {
                budgetDao.upsertCategoryBudgets(
                    prevCats.map {
                        CategoryBudgetEntity(
                            monthKey = targetMonthKey,
                            categoryId = it.categoryId,
                            amount = it.amount
                        )
                    }
                )
            }
        }
        return true
    }

    suspend fun getTotalForDateOnce(dateInt: Int): Double = expenseDao.getTotalForDateOnce(dateInt)

    suspend fun getTotalInRangeOnce(startInt: Int, endInt: Int): Double =
        expenseDao.getTotalInRangeOnce(startInt, endInt)

    suspend fun getAllBudgetMonthsOnce(): List<BudgetMonthEntity> = budgetDao.getAllBudgetMonthsOnce()

    suspend fun getAllCategoriesOnce(): List<CategoryEntity> = categoryDao.getAllCategoriesOnce()

    suspend fun getAllExpensesOnce(): List<ExpenseEntity> = expenseDao.getAllExpensesOnce()

    suspend fun getCategoryBudgetsForMonthOnce(monthKey: String): List<CategoryBudgetEntity> =
        budgetDao.getCategoryBudgetsForMonthOnce(monthKey)

    suspend fun exportCsvForRange(
        startDateInt: Int,
        endDateInt: Int,
        isBangla: Boolean
    ): String {
        val categories = categoryDao.getAllCategoriesOnce().associateBy { it.id }
        val expenses = expenseDao.getAllExpensesOnce()
            .filter { it.dateInt in startDateInt..endDateInt }
            .sortedWith(compareBy<ExpenseEntity> { it.dateInt }.thenBy { it.timeMinutes })

        val sb = StringBuilder()
        sb.appendLine("Date,Time,Category,Amount,Note")
        for (e in expenses) {
            val d = DateUtil.fromDateInt(e.dateInt)
            val dateStr = "%04d-%02d-%02d".format(d.year, d.month, d.day)
            val timeStr = "%02d:%02d".format(e.timeMinutes / 60, e.timeMinutes % 60)
            val catName = categories[e.categoryId]?.displayName(isBangla) ?: "Others"
            val safeNote = e.note.replace("\"", "\"\"")
            val safeCat = catName.replace("\"", "\"\"")
            sb.appendLine("$dateStr,$timeStr,\"$safeCat\",${e.amount},\"$safeNote\"")
        }
        return sb.toString()
    }

    suspend fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("app", "DailyExpenseJar")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val catArr = JSONArray()
        for (c in categoryDao.getAllCategoriesOnce()) {
            catArr.put(JSONObject().apply {
                put("id", c.id)
                put("nameEn", c.nameEn)
                put("nameBn", c.nameBn)
                put("iconKey", c.iconKey)
                put("colorHex", c.colorHex)
                put("sortOrder", c.sortOrder)
                put("isHidden", c.isHidden)
                put("isDefault", c.isDefault)
                put("isFixed", c.isFixed)
            })
        }
        root.put("categories", catArr)

        val expArr = JSONArray()
        for (e in expenseDao.getAllExpensesOnce()) {
            expArr.put(JSONObject().apply {
                put("id", e.id)
                put("categoryId", e.categoryId)
                put("amount", e.amount)
                put("note", e.note)
                put("dateInt", e.dateInt)
                put("timeMinutes", e.timeMinutes)
                put("createdAtMillis", e.createdAtMillis)
            })
        }
        root.put("expenses", expArr)

        val bmArr = JSONArray()
        for (b in budgetDao.getAllBudgetMonthsOnce()) {
            bmArr.put(JSONObject().apply {
                put("monthKey", b.monthKey)
                put("overallBudget", b.overallBudget)
                put("salaryStartDateInt", b.salaryStartDateInt)
                put("monthEndDateInt", b.monthEndDateInt)
            })
        }
        root.put("budgetMonths", bmArr)

        val cbArr = JSONArray()
        for (cb in budgetDao.getAllCategoryBudgetsOnce()) {
            cbArr.put(JSONObject().apply {
                put("monthKey", cb.monthKey)
                put("categoryId", cb.categoryId)
                put("amount", cb.amount)
            })
        }
        root.put("categoryBudgets", cbArr)
        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonContent: String): Boolean {
        return try {
            val root = JSONObject(jsonContent)
            if (root.optString("app") != "DailyExpenseJar") return false

            val cats = mutableListOf<CategoryEntity>()
            val catArr = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArr.length()) {
                val o = catArr.getJSONObject(i)
                cats.add(
                    CategoryEntity(
                        id = o.getLong("id"),
                        nameEn = o.getString("nameEn"),
                        nameBn = o.optString("nameBn", ""),
                        iconKey = o.optString("iconKey", "others"),
                        colorHex = o.optLong("colorHex", 0xFF7B766B),
                        sortOrder = o.optInt("sortOrder", i),
                        isHidden = o.optBoolean("isHidden", false),
                        isDefault = o.optBoolean("isDefault", false),
                        isFixed = o.optBoolean("isFixed", false)
                    )
                )
            }

            val expenses = mutableListOf<ExpenseEntity>()
            val expArr = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expArr.length()) {
                val o = expArr.getJSONObject(i)
                expenses.add(
                    ExpenseEntity(
                        id = o.getLong("id"),
                        categoryId = o.getLong("categoryId"),
                        amount = o.getDouble("amount"),
                        note = o.optString("note", ""),
                        dateInt = o.getInt("dateInt"),
                        timeMinutes = o.optInt("timeMinutes", 720),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            val bms = mutableListOf<BudgetMonthEntity>()
            val bmArr = root.optJSONArray("budgetMonths") ?: JSONArray()
            for (i in 0 until bmArr.length()) {
                val o = bmArr.getJSONObject(i)
                bms.add(
                    BudgetMonthEntity(
                        monthKey = o.getString("monthKey"),
                        overallBudget = o.getDouble("overallBudget"),
                        salaryStartDateInt = o.optInt("salaryStartDateInt", 0),
                        monthEndDateInt = o.optInt("monthEndDateInt", 0)
                    )
                )
            }

            val cbs = mutableListOf<CategoryBudgetEntity>()
            val cbArr = root.optJSONArray("categoryBudgets") ?: JSONArray()
            for (i in 0 until cbArr.length()) {
                val o = cbArr.getJSONObject(i)
                cbs.add(
                    CategoryBudgetEntity(
                        monthKey = o.getString("monthKey"),
                        categoryId = o.getLong("categoryId"),
                        amount = o.getDouble("amount")
                    )
                )
            }

            db.withTransaction {
                expenseDao.deleteAll()
                budgetDao.deleteAllCategoryBudgets()
                budgetDao.deleteAllBudgetMonths()
                categoryDao.deleteAll()
                if (cats.isNotEmpty()) categoryDao.insertCategories(cats)
                else categoryDao.insertCategories(ExpenseJarDatabase.defaultCategories)
                if (expenses.isNotEmpty()) expenseDao.insertExpenses(expenses)
                for (b in bms) budgetDao.upsertBudgetMonth(b)
                if (cbs.isNotEmpty()) budgetDao.upsertCategoryBudgets(cbs)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
