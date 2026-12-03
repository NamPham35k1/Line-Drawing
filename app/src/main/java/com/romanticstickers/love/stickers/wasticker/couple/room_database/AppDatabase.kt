package com.romanticstickers.love.stickers.wasticker.couple.room_database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.romanticstickers.love.stickers.wasticker.couple.model.AutoLoanModel
import com.romanticstickers.love.stickers.wasticker.couple.model.BusinessLoanModel
import com.romanticstickers.love.stickers.wasticker.couple.model.FixedDepositModel
import com.romanticstickers.love.stickers.wasticker.couple.model.LoanModel
import com.romanticstickers.love.stickers.wasticker.couple.model.MortgageModel
import com.romanticstickers.love.stickers.wasticker.couple.model.RecurringDepositModel
import com.romanticstickers.love.stickers.wasticker.couple.model.TypeWallpaperConverter

@Database(
    entities = [LoanModel::class, MortgageModel::class, BusinessLoanModel::class, AutoLoanModel::class, FixedDepositModel::class, RecurringDepositModel::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(TypeWallpaperConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): LoanDao
    abstract fun daoMortgage(): MortgageDao
    abstract fun daoBusiness(): BusinessLoanDao
    abstract fun daoAutoLoan(): AutoLoanDao
    abstract fun daoFixDeposit(): FixedDepositDao
    abstract fun daoRecurring(): RecurringDepositDao

}