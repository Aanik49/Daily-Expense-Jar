package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        ExpenseEntity::class,
        BudgetMonthEntity::class,
        CategoryBudgetEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class ExpenseJarDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: ExpenseJarDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Rebuild expenses table with foreign key constraint to categories
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `note` TEXT NOT NULL,
                        `dateInt` INTEGER NOT NULL,
                        `timeMinutes` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `expenses_new` (`id`, `categoryId`, `amount`, `note`, `dateInt`, `timeMinutes`, `createdAtMillis`)
                    SELECT `id`, `categoryId`, `amount`, `note`, `dateInt`, `timeMinutes`, `createdAtMillis` FROM `expenses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `expenses`")
                db.execSQL("ALTER TABLE `expenses_new` RENAME TO `expenses`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_dateInt` ON `expenses` (`dateInt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_categoryId` ON `expenses` (`categoryId`)")

                // Rebuild category_budgets table with foreign key constraints and categoryId index
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_budgets_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `monthKey` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        FOREIGN KEY(`monthKey`) REFERENCES `budget_months`(`monthKey`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `category_budgets_new` (`id`, `monthKey`, `categoryId`, `amount`)
                    SELECT `id`, `monthKey`, `categoryId`, `amount` FROM `category_budgets`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `category_budgets`")
                db.execSQL("ALTER TABLE `category_budgets_new` RENAME TO `category_budgets`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_category_budgets_monthKey_categoryId` ON `category_budgets` (`monthKey`, `categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budgets_categoryId` ON `category_budgets` (`categoryId`)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `isFixed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM `categories`
                    WHERE `isDefault` = 1
                      AND `iconKey` IN ('bills', 'education')
                      AND NOT EXISTS (SELECT 1 FROM `expenses` WHERE `expenses`.`categoryId` = `categories`.`id`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `categories`
                    SET `isHidden` = 1
                    WHERE `isDefault` = 1
                      AND `iconKey` IN ('bills', 'education')
                      AND EXISTS (SELECT 1 FROM `expenses` WHERE `expenses`.`categoryId` = `categories`.`id`)
                    """.trimIndent()
                )

                defaultCategories.filter { it.isFixed }.forEach { cat ->
                    db.execSQL(
                        """
                        INSERT INTO `categories` (`nameEn`, `nameBn`, `iconKey`, `colorHex`, `sortOrder`, `isHidden`, `isDefault`, `isFixed`)
                        SELECT ?, ?, ?, ?, ?, 0, 1, 1
                        WHERE NOT EXISTS (
                            SELECT 1 FROM `categories` WHERE LOWER(`nameEn`) = LOWER(?)
                        )
                        """.trimIndent(),
                        arrayOf<Any>(cat.nameEn, cat.nameBn, cat.iconKey, cat.colorHex, cat.sortOrder, cat.nameEn)
                    )
                }
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `budget_months` ADD COLUMN `monthEndDateInt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): ExpenseJarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExpenseJarDatabase::class.java,
                    "daily_expense_jar.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(
                nameEn = "Food",
                nameBn = "খাবার",
                iconKey = "food",
                colorHex = 0xFFE06A4B,
                sortOrder = 0,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Transport",
                nameBn = "যাতায়াত",
                iconKey = "transport",
                colorHex = 0xFF2E7D6B,
                sortOrder = 1,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Tea & Snacks",
                nameBn = "চা ও নাস্তা",
                iconKey = "tea",
                colorHex = 0xFFD4921A,
                sortOrder = 2,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Groceries",
                nameBn = "বাজার",
                iconKey = "groceries",
                colorHex = 0xFF3E8E5A,
                sortOrder = 3,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Health",
                nameBn = "স্বাস্থ্য",
                iconKey = "health",
                colorHex = 0xFFC85A6E,
                sortOrder = 4,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Shopping",
                nameBn = "কেনাকাটা",
                iconKey = "shopping",
                colorHex = 0xFF8C5BA6,
                sortOrder = 5,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Recharge",
                nameBn = "রিচার্জ",
                iconKey = "recharge",
                colorHex = 0xFF2C90A6,
                sortOrder = 6,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Others",
                nameBn = "অন্যান্য",
                iconKey = "others",
                colorHex = 0xFF7B766B,
                sortOrder = 7,
                isDefault = true
            ),
            CategoryEntity(
                nameEn = "Rent",
                nameBn = "বাসা ভাড়া",
                iconKey = "rent",
                colorHex = 0xFF4A78B8,
                sortOrder = 8,
                isDefault = true,
                isFixed = true
            ),
            CategoryEntity(
                nameEn = "Electricity",
                nameBn = "বিদ্যুৎ",
                iconKey = "electricity",
                colorHex = 0xFFD4921A,
                sortOrder = 9,
                isDefault = true,
                isFixed = true
            ),
            CategoryEntity(
                nameEn = "Internet",
                nameBn = "ইন্টারনেট",
                iconKey = "internet",
                colorHex = 0xFF2C90A6,
                sortOrder = 10,
                isDefault = true,
                isFixed = true
            ),
            CategoryEntity(
                nameEn = "Loan",
                nameBn = "ঋণ",
                iconKey = "loan",
                colorHex = 0xFF6A6FB8,
                sortOrder = 11,
                isDefault = true,
                isFixed = true
            ),
            CategoryEntity(
                nameEn = "Family",
                nameBn = "পরিবার",
                iconKey = "family",
                colorHex = 0xFFB56B3D,
                sortOrder = 12,
                isDefault = true,
                isFixed = true
            )
        )
    }
}
