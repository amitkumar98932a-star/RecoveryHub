package com.example.data.repository

import com.example.data.local.BankDao
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerHistoryDao
import com.example.data.model.Bank
import com.example.data.model.Customer
import com.example.data.model.CustomerHistory
import kotlinx.coroutines.flow.Flow

class RecoveryRepository(
    private val customerDao: CustomerDao,
    private val bankDao: BankDao,
    private val customerHistoryDao: CustomerHistoryDao
) {
    val allCustomers: Flow<List<Customer>> = customerDao.getAllCustomersFlow()
    val allBanks: Flow<List<Bank>> = bankDao.getAllBanksFlow()

    suspend fun getHistoryByLoanNo(loanNo: String): CustomerHistory? {
        return customerHistoryDao.getHistoryByLoanNo(loanNo)
    }

    suspend fun insertCustomerHistory(history: CustomerHistory) {
        customerHistoryDao.insertHistory(history)
    }

    suspend fun insertCustomerHistories(histories: List<CustomerHistory>) {
        customerHistoryDao.insertHistories(histories)
    }

    suspend fun deleteCustomerHistoryByBank(bankName: String) {
        customerHistoryDao.deleteHistoryByBank(bankName)
    }

    suspend fun clearAllCustomerHistory() {
        customerHistoryDao.clearAllHistory()
    }

    suspend fun insertCustomer(customer: Customer) {
        customerDao.insertCustomer(customer)
    }

    suspend fun insertCustomers(customers: List<Customer>) {
        customerDao.insertCustomers(customers)
    }

    suspend fun deleteCustomersByBank(bankName: String) {
        customerDao.deleteCustomersByBank(bankName)
    }

    suspend fun deleteCustomerByLoanNo(loanNo: String) {
        customerDao.deleteCustomerByLoanNo(loanNo)
    }

    suspend fun clearAllCustomers() {
        customerDao.clearAllCustomers()
    }

    suspend fun insertBank(bank: Bank) {
        bankDao.insertBank(bank)
    }

    suspend fun deleteBank(bankName: String) {
        bankDao.deleteBank(bankName)
    }

    suspend fun initializeDefaultBanks() {
        val existing = bankDao.getAllBanks()
        if (existing.isEmpty()) {
            val defaults = listOf(
                "Axis Bank",
                "Mahindra Finance",
                "HDB Financial",
                "HDB Bank",
                "Bajaj Finance",
                "ICICI Bank"
            ).map { Bank(it) }
            bankDao.insertBanks(defaults)
        }
    }
}
