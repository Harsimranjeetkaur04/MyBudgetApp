package com.example.mybudget

import java.util.UUID

data class CloudExpense(
    val id: String = UUID.randomUUID().toString(),
    val category: String = "",
    val amount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)