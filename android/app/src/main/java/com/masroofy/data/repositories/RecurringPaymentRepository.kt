package com.masroofy.data.repositories

import com.masroofy.data.dao.RecurringPaymentDao
import com.masroofy.data.models.RecurringPayment
import kotlinx.coroutines.flow.Flow

class RecurringPaymentRepository(private val recurringPaymentDao: RecurringPaymentDao) {
    val activeRecurring: Flow<List<RecurringPayment>> = recurringPaymentDao.getActiveRecurring()

    suspend fun insertRecurring(recurring: RecurringPayment) =
        recurringPaymentDao.insertRecurring(recurring)

    suspend fun updateRecurring(recurring: RecurringPayment) =
        recurringPaymentDao.updateRecurring(recurring)

    suspend fun deleteRecurring(id: Int) =
        recurringPaymentDao.deleteRecurring(id)
}
