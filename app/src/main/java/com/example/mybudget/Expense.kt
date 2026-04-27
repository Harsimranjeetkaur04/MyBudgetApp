package com.example.mybudget

data class Expense(
    val id: String = "",
    val category: String,
    val amount: Int,
    val timestamp: Long = System.currentTimeMillis()
)