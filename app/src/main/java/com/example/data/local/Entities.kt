package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nameEn: String,
    val nameBn: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isHidden: Boolean = false,
    val isDefault: Boolean = false,
    val isFixed: Boolean = false
) {
    fun displayName(isBangla: Boolean): String =
        if (isBangla && nameBn.isNotBlank()) nameBn else nameEn
}

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["dateInt"]),
        Index(value = ["categoryId"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val categoryId: Long,
    val amount: Double,
    val note: String = "",
    val dateInt: Int,
    val timeMinutes: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "budget_months")
data class BudgetMonthEntity(
    @PrimaryKey val monthKey: String, // "YYYY-MM"
    val overallBudget: Double,
    val salaryStartDateInt: Int = 0, // 0 means inherit default salary day
    val monthEndDateInt: Int = 0     // 0 means inherit default month end day / auto
)

@Entity(
    tableName = "category_budgets",
    foreignKeys = [
        ForeignKey(
            entity = BudgetMonthEntity::class,
            parentColumns = ["monthKey"],
            childColumns = ["monthKey"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["monthKey", "categoryId"], unique = true),
        Index(value = ["categoryId"])
    ]
)
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthKey: String,
    val categoryId: Long,
    val amount: Double
)

/**
 * Relational projection joining an expense with its parent category.
 */
data class ExpenseWithCategory(
    @Embedded val expense: ExpenseEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?
)

/**
 * Relational projection joining a monthly budget with all of its per-category limits.
 */
data class BudgetMonthWithCategories(
    @Embedded val budgetMonth: BudgetMonthEntity,
    @Relation(
        parentColumn = "monthKey",
        entityColumn = "monthKey"
    )
    val categoryBudgets: List<CategoryBudgetEntity>
)
