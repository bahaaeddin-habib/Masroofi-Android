package com.masroofy.di

import android.app.Application
import androidx.room.Room
import com.masroofy.data.dao.AccountDao
import com.masroofy.data.dao.BudgetDao
import com.masroofy.data.dao.CategoryDao
import com.masroofy.data.dao.ExchangeRateDao
import com.masroofy.data.dao.RecurringPaymentDao
import com.masroofy.data.dao.SavingsGoalDao
import com.masroofy.data.dao.TransactionDao
import com.masroofy.data.databases.AppDatabase
import com.masroofy.data.repositories.AccountRepository
import com.masroofy.data.repositories.BudgetRepository
import com.masroofy.data.repositories.CategoryRepository
import com.masroofy.data.repositories.RecurringPaymentRepository
import com.masroofy.data.repositories.SavingsGoalRepository
import com.masroofy.data.repositories.TransactionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(application: Application): AppDatabase {
        return AppDatabase.getDatabase(application)
    }

    @Provides
    @Singleton
    fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()

    @Provides
    @Singleton
    fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()

    @Provides
    @Singleton
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    @Singleton
    fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()

    @Provides
    @Singleton
    fun provideSavingsGoalDao(db: AppDatabase): SavingsGoalDao = db.savingsGoalDao()

    @Provides
    @Singleton
    fun provideRecurringPaymentDao(db: AppDatabase): RecurringPaymentDao = db.recurringPaymentDao()

    @Provides
    @Singleton
    fun provideExchangeRateDao(db: AppDatabase): ExchangeRateDao = db.exchangeRateDao()

    @Provides
    @Singleton
    fun provideAccountRepository(dao: AccountDao): AccountRepository = AccountRepository(dao)

    @Provides
    @Singleton
    fun provideTransactionRepository(dao: TransactionDao): TransactionRepository = TransactionRepository(dao)

    @Provides
    @Singleton
    fun provideCategoryRepository(dao: CategoryDao): CategoryRepository = CategoryRepository(dao)

    @Provides
    @Singleton
    fun provideBudgetRepository(dao: BudgetDao): BudgetRepository = BudgetRepository(dao)

    @Provides
    @Singleton
    fun provideSavingsGoalRepository(dao: SavingsGoalDao): SavingsGoalRepository = SavingsGoalRepository(dao)

    @Provides
    @Singleton
    fun provideRecurringPaymentRepository(dao: RecurringPaymentDao): RecurringPaymentRepository =
        RecurringPaymentRepository(dao)

    @Provides
    @Singleton
    fun provideCurrencyConverter(): com.masroofy.domain.CurrencyConverter =
        com.masroofy.domain.CurrencyConverter()
}
