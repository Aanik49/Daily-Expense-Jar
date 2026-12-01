package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isHidden = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeVisibleCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET isHidden = :isHidden WHERE id = :id")
    suspend fun setCategoryHidden(id: Long, isHidden: Boolean)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateInt DESC, timeMinutes DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY dateInt DESC, timeMinutes DESC, id DESC")
    fun observeExpensesWithCategory(): Flow<List<ExpenseWithCategory>>

    @Query("SELECT * FROM expenses WHERE dateInt = :dateInt ORDER BY timeMinutes DESC, id DESC")
    fun observeExpensesForDate(dateInt: Int): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE dateInt >= :startDateInt AND dateInt <= :endDateInt ORDER BY dateInt DESC, timeMinutes DESC, id DESC")
    fun observeExpensesInRange(startDateInt: Int, endDateInt: Int): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE categoryId = :categoryId ORDER BY dateInt DESC, timeMinutes DESC, id DESC")
    fun observeExpensesByCategory(categoryId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Query("SELECT * FROM expenses ORDER BY dateInt DESC, timeMinutes DESC, id DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE dateInt = :dateInt")
    suspend fun getTotalForDateOnce(dateInt: Int): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE dateInt >= :startDateInt AND dateInt <= :endDateInt")
    suspend fun getTotalInRangeOnce(startDateInt: Int, endDateInt: Int): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budget_months ORDER BY monthKey DESC")
    fun observeAllBudgetMonths(): Flow<List<BudgetMonthEntity>>

    @Query("SELECT * FROM budget_months WHERE monthKey = :monthKey LIMIT 1")
    fun observeBudgetMonth(monthKey: String): Flow<BudgetMonthEntity?>

    @Transaction
    @Query("SELECT * FROM budget_months WHERE monthKey = :monthKey LIMIT 1")
    fun observeBudgetMonthWithCategories(monthKey: String): Flow<BudgetMonthWithCategories?>

    @Query("SELECT * FROM category_budgets WHERE monthKey = :monthKey")
    fun observeCategoryBudgetsForMonth(monthKey: String): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets")
    fun observeAllCategoryBudgets(): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM budget_months")
    suspend fun getAllBudgetMonthsOnce(): List<BudgetMonthEntity>

    @Query("SELECT * FROM budget_months WHERE monthKey = :monthKey LIMIT 1")
    suspend fun getBudgetMonthOnce(monthKey: String): BudgetMonthEntity?

    @Query("SELECT * FROM category_budgets WHERE monthKey = :monthKey")
    suspend fun getCategoryBudgetsForMonthOnce(monthKey: String): List<CategoryBudgetEntity>

    @Query("SELECT * FROM category_budgets")
    suspend fun getAllCategoryBudgetsOnce(): List<CategoryBudgetEntity>

    @Upsert
    suspend fun upsertBudgetMonth(budgetMonth: BudgetMonthEntity)

    @Update
    suspend fun updateBudgetMonth(budgetMonth: BudgetMonthEntity)

    @Upsert
    suspend fun upsertCategoryBudget(item: CategoryBudgetEntity): Long

    @Upsert
    suspend fun upsertCategoryBudgets(items: List<CategoryBudgetEntity>)

    @Update
    suspend fun updateCategoryBudget(item: CategoryBudgetEntity)

    @Query("DELETE FROM budget_months WHERE monthKey = :monthKey")
    suspend fun deleteBudgetMonth(monthKey: String)

    @Delete
    suspend fun deleteCategoryBudget(item: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun deleteCategoryBudgetById(id: Long)

    @Query("DELETE FROM category_budgets WHERE monthKey = :monthKey")
    suspend fun deleteCategoryBudgetsForMonth(monthKey: String)

    @Query("DELETE FROM budget_months")
    suspend fun deleteAllBudgetMonths()

    @Query("DELETE FROM category_budgets")
    suspend fun deleteAllCategoryBudgets()
}
