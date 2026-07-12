package com.example.data.local

import androidx.room.*
import com.example.data.model.Bank
import kotlinx.coroutines.flow.Flow

@Dao
interface BankDao {
    @Query("SELECT * FROM banks ORDER BY name ASC")
    fun getAllBanksFlow(): Flow<List<Bank>>

    @Query("SELECT * FROM banks ORDER BY name ASC")
    suspend fun getAllBanks(): List<Bank>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBanks(banks: List<Bank>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBank(bank: Bank)

    @Query("DELETE FROM banks WHERE name = :name")
    suspend fun deleteBank(name: String)

    @Query("DELETE FROM banks")
    suspend fun clearAllBanks()
}
