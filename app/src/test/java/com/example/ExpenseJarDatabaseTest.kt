package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BudgetMonthEntity
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseJarDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpenseJarDatabaseTest {

    private lateinit var db: ExpenseJarDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ExpenseJarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun categoryDao_fullCrudLifecycle() = runTest {
        val dao = db.categoryDao()
        val id = dao.insertCategory(
            CategoryEntity(
                nameEn = "Tea",
                nameBn = "চা",
                iconKey = "tea",
                colorHex = 0xFFD4921A,
                sortOrder = 0
            )
        )
        val fetched = dao.getCategoryById(id)
        assertNotNull(fetched)
        assertEquals("Tea", fetched?.nameEn)

        dao.updateCategory(fetched!!.copy(nameEn = "Tea & Coffee"))
        assertEquals("Tea & Coffee", dao.getCategoryById(id)?.nameEn)

        dao.setCategoryHidden(id, true)
        assertTrue(dao.observeVisibleCategories().first().isEmpty())

        dao.deleteCategoryById(id)
        assertNull(dao.getCategoryById(id))
    }

    @Test
    fun expenseDao_fullCrudAndRelationalQuery() = runTest {
        val catId = db.categoryDao().insertCategory(
            CategoryEntity(
                nameEn = "Food",
                nameBn = "খাবার",
                iconKey = "food",
                colorHex = 0xFFE06A4B,
                sortOrder = 0
            )
        )
        val expenseDao = db.expenseDao()
        val expId = expenseDao.insertExpense(
            ExpenseEntity(
                categoryId = catId,
                amount = 240.0,
                note = "Lunch",
                dateInt = 20261128,
                timeMinutes = 810
            )
        )

        val fetched = expenseDao.getExpenseById(expId)
        assertNotNull(fetched)
        assertEquals(240.0, fetched!!.amount, 0.001)

        expenseDao.updateExpense(fetched.copy(amount = 280.0, note = "Lunch + Drink"))
        assertEquals(280.0, expenseDao.getTotalForDateOnce(20261128), 0.001)

        val joined = expenseDao.observeExpensesWithCategory().first()
        assertEquals(1, joined.size)
        assertEquals("Food", joined.first().category?.nameEn)

        expenseDao.deleteExpenseById(expId)
        assertEquals(0.0, expenseDao.getTotalForDateOnce(20261128), 0.001)
    }

    @Test
    fun budgetDao_crudAndCascadeDelete() = runTest {
        val catId = db.categoryDao().insertCategory(
            CategoryEntity(
                nameEn = "Groceries",
                nameBn = "বাজার",
                iconKey = "groceries",
                colorHex = 0xFF3E8E5A,
                sortOrder = 0
            )
        )
        val budgetDao = db.budgetDao()
        budgetDao.upsertBudgetMonth(
            BudgetMonthEntity(
                monthKey = "2026-12",
                overallBudget = 15000.0,
                salaryStartDateInt = 20261128
            )
        )
        budgetDao.upsertCategoryBudget(
            CategoryBudgetEntity(
                monthKey = "2026-12",
                categoryId = catId,
                amount = 4500.0
            )
        )

        val joined = budgetDao.observeBudgetMonthWithCategories("2026-12").first()
        assertNotNull(joined)
        assertEquals(15000.0, joined!!.budgetMonth.overallBudget, 0.001)
        assertEquals(1, joined.categoryBudgets.size)
        assertEquals(4500.0, joined.categoryBudgets.first().amount, 0.001)

        // Updating overall budget
        budgetDao.updateBudgetMonth(joined.budgetMonth.copy(overallBudget = 16500.0))
        assertEquals(16500.0, budgetDao.getBudgetMonthOnce("2026-12")?.overallBudget ?: 0.0, 0.001)

        // Deleting parent month cascades category budgets
        budgetDao.deleteBudgetMonth("2026-12")
        assertNull(budgetDao.getBudgetMonthOnce("2026-12"))
        assertTrue(budgetDao.getCategoryBudgetsForMonthOnce("2026-12").isEmpty())
    }
}
