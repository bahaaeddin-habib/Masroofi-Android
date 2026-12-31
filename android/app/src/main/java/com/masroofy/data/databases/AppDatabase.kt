package com.masroofy.data.databases

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.masroofy.data.dao.AccountDao
import com.masroofy.data.dao.BudgetDao
import com.masroofy.data.dao.CategoryDao
import com.masroofy.data.dao.ExchangeRateDao
import com.masroofy.data.dao.RecurringPaymentDao
import com.masroofy.data.dao.SavingsGoalDao
import com.masroofy.data.dao.TransactionDao
import com.masroofy.data.models.Account
import com.masroofy.data.models.Budget
import com.masroofy.data.models.Category
import com.masroofy.data.models.ExchangeRate
import com.masroofy.data.models.RecurringPayment
import com.masroofy.data.models.SavingsGoal
import com.masroofy.data.models.Transaction

@Database(
    entities = [
        Account::class,
        Transaction::class,
        Category::class,
        Budget::class,
        SavingsGoal::class,
        RecurringPayment::class,
        ExchangeRate::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun recurringPaymentDao(): RecurringPaymentDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Migrate exchange_rates from single primary key (from_currency)
         * to composite primary key (from_currency, to_currency) without
         * losing existing user data.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exchange_rates_new (
                        from_currency TEXT NOT NULL,
                        to_currency TEXT NOT NULL,
                        rate REAL NOT NULL,
                        last_updated TEXT NOT NULL,
                        PRIMARY KEY(from_currency, to_currency)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO exchange_rates_new (from_currency, to_currency, rate, last_updated)
                    SELECT from_currency, to_currency, rate, last_updated FROM exchange_rates
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE exchange_rates")
                db.execSQL("ALTER TABLE exchange_rates_new RENAME TO exchange_rates")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN subtype TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "masroofy_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
