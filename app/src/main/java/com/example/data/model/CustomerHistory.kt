package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customer_history")
data class CustomerHistory(
    @PrimaryKey val loanNo: String,
    val bank: String,
    val customerName: String,
    val status: String,
    val remarks: String,
    val followUpDate: String,
    val ptpAmount: Double,
    val ptpDate: String,
    val paymentDate: String,
    val historyJson: String,
    val lastUpdated: Long = System.currentTimeMillis()
)
