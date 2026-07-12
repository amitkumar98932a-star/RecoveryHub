package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VisitRecord(
    val date: String, // ISO String or formatted date
    val status: String,
    val collection: Double = 0.0,
    val ptpAmount: Double = 0.0,
    val ptpDate: String = "",
    val followupDate: String = "",
    val remark: String = ""
)
