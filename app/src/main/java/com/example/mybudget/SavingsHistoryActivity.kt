package com.example.mybudget

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SavingsHistoryActivity : AppCompatActivity() {

    // Removed Firestore references to avoid billing errors
    private val repository = DataRepository()
    private lateinit var adapter: CompletedGoalsAdapter
    private val historyList = mutableListOf<SavingsGoal>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_savings_history)

        // Initialize Toolbar Back Button
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.historyToolbar)
        toolbar.setNavigationOnClickListener { finish() }

        // Initialize RecyclerView
        val rv = findViewById<RecyclerView>(R.id.rvCompletedGoals)
        adapter = CompletedGoalsAdapter(historyList)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        loadHistory()
    }

    private fun loadHistory() {
        // Fetch goals from RTDB via the repository
        repository.listenToGoals { allGoals ->
            // Filter for only completed goals
            val completedList = allGoals.filter { it.isCompleted }

            historyList.clear()
            historyList.addAll(completedList)
            adapter.updateData(completedList)

            if (completedList.isEmpty()) {
                Toast.makeText(this, "Hall of Fame is empty. Keep saving!", Toast.LENGTH_LONG).show()
            }
        }
    }
}