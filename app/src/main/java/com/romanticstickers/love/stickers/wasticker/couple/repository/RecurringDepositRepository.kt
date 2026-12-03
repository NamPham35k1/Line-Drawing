package com.romanticstickers.love.stickers.wasticker.couple.repository

import com.romanticstickers.love.stickers.wasticker.couple.model.RecurringDepositModel
import com.romanticstickers.love.stickers.wasticker.couple.room_database.RecurringDepositDao
import com.romanticstickers.love.stickers.wasticker.couple.model.FixedDepositModel
import com.romanticstickers.love.stickers.wasticker.couple.room_database.FixedDepositDao
import kotlinx.coroutines.flow.Flow

class RecurringDepositRepository private constructor(
    private val recurringDao: RecurringDepositDao
) {

    suspend fun insertRecurringDeposit(autoLoan: RecurringDepositModel) {
        recurringDao.insertRecurringDeposit(autoLoan)
    }

    fun getAllRecurringDeposit(): Flow<List<RecurringDepositModel>> {
        return recurringDao.getAllRecurringDeposit()
    }

    suspend fun deleteRecurringDepositBYId(id:Int) {
        recurringDao.deleteByIdRecurringDeposit(id)
    }

    companion object {
        @Volatile
        private var INSTANCE: RecurringDepositRepository? = null

        fun getInstance(recurringDao: RecurringDepositDao): RecurringDepositRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RecurringDepositRepository(recurringDao).also { INSTANCE = it }
            }
        }
    }
}