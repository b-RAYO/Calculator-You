package com.forz.calculator.history

// old import java.time.LocalDate
//new
import java.time.LocalDateTime

data class HistoryData(
    val id: Int,
    val expression: String,
    val result: String,
    //old val date: LocalDate
    //new
    val dateTime: LocalDateTime
)
