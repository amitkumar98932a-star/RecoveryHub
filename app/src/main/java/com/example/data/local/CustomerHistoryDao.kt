package com.example.data.local

import androidx.room.*
import com.example.data.model.CustomerHistory

@Dao
interface CustomerHistoryDao {
    @Query("SELECT * FROM customer_history WHERE loanNo = :loanNo")
    suspend fun getHistoryByLoanNo(loanNo: String): CustomerHistory?

    @Query("SELECT * FROM customer_history")
    suspend fun getAllHistory(): List<CustomerHistory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: CustomerHistory)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistories(histories: List<CustomerHistory>)

    @Query("DELETE FROM customer_history WHERE loanNo = :loanNo")
    suspend fun deleteHistoryByLoanNo(loanNo: String)

    @Query("DELETE FROM customer_history WHERE bank = :bankName")
    suspend fun deleteHistoryByBank(bankName: String)

    @Query("DELETE FROM customer_history")
    suspend fun clearAllHistory()
}
