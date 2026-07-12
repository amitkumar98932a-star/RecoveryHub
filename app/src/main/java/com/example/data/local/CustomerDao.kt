package com.example.data.local

import androidx.room.*
import com.example.data.model.Customer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers")
    fun getAllCustomersFlow(): Flow<List<Customer>>

    @Query("SELECT * FROM customers")
    suspend fun getAllCustomers(): List<Customer>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<Customer>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)

    @Query("DELETE FROM customers WHERE bank = :bankName")
    suspend fun deleteCustomersByBank(bankName: String)

    @Query("DELETE FROM customers WHERE loanNo = :loanNo")
    suspend fun deleteCustomerByLoanNo(loanNo: String)

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()
}
