package com.example.mybudget

data class SavingsGoal(
    val id: String = "",
    val title: String = "",
    val targetAmount: Int = 0,
    val currentSaved: Int = 0,
    val category: String = "General",
    val timestamp: Long = 0L,
    val isCompleted: Boolean = false
)