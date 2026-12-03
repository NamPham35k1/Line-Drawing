package com.romanticstickers.love.stickers.wasticker.couple.repository

import com.romanticstickers.love.stickers.wasticker.couple.model.BusinessLoanModel
import com.romanticstickers.love.stickers.wasticker.couple.room_database.BusinessLoanDao
import com.romanticstickers.love.stickers.wasticker.couple.model.LoanModel
import kotlinx.coroutines.flow.Flow

class BusinessLoanRepository private constructor(
    private val businessDao: BusinessLoanDao
) {
    suspend fun getCompareCount() = businessDao.getCompareCount()

    suspend fun insertBusiness(business: BusinessLoanModel): Long {
        return businessDao.insert(business)
    }
    suspend fun updateCompareLoan(id: Int, name: String, isCompare: Boolean) {
        businessDao.updateNameAndCompareBusiness(id, name, isCompare)
    }
    fun getAllBusiness(): Flow<List<BusinessLoanModel>> {
        return businessDao.getAllHistory()
    }

    suspend fun deleteAllBusiness(id: Int) {
        businessDao.deleteById(id)
    }
    fun getAllCompareBusiness(): Flow<List<BusinessLoanModel>> {
        return businessDao.getCompareListBusinessLoan()
    }
    suspend fun deleteById(id: Int) {
        businessDao.deleteById(id)
    }

    companion object {
        @Volatile
        private var INSTANCE: BusinessLoanRepository? = null

        fun getInstance(businessDao: BusinessLoanDao): BusinessLoanRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BusinessLoanRepository(businessDao).also { INSTANCE = it }
            }
        }
    }
}