package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey val loanNo: String,
    val bank: String,
    val customerName: String,
    val mobile: String,
    val alternateMobile: String = "",
    val outstanding: Double = 0.0,
    val emi: Double = 0.0,
    val stab: Double = 0.0,
    val dueDate: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val bucket: String = "",
    val product: String = "",
    val asset: String = "",
    val assetName: String = "",
    val status: String = "Pending", // Pending, PTP, Paid, Not Contactable, Wrong Number, Refuse to Pay
    val remarks: String = "",
    val followUpDate: String = "",
    val ptpAmount: Double = 0.0,
    val ptpDate: String = "",
    val paymentDate: String = "",
    val historyJson: String = "[]" // JSON representation of List<VisitRecord>
)
