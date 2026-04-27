package com.example.mybudget

import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class SavingsActivity : AppCompatActivity() {

    private lateinit var adapter: SavingsAdapter
    private val goalsList = mutableListOf<SavingsGoal>()

    // Using the Repository pattern for Realtime Database
    private val repository = DataRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_savings)

        setupRecyclerView()

        findViewById<View>(R.id.btnAddGoal).setOnClickListener {
            showAddGoalDialog()
        }

        // Initialize real-time listener for the list
        loadSavingsGoals()
    }

    private fun setupRecyclerView() {
        val rvGoals = findViewById<RecyclerView>(R.id.rvGoals)
        adapter = SavingsAdapter(goalsList) { goal ->
            showDepositDialog(goal)
        }

        rvGoals.layoutManager = LinearLayoutManager(this)
        rvGoals.adapter = adapter

        // Swipe to Archive Logic
        val swipeHandler = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val goalToArchive = goalsList[position]

                // Archive via Repository
                repository.archiveGoal(goalToArchive.id) {
                    Toast.makeText(this@SavingsActivity, "Goal moved to History! 🏆", Toast.LENGTH_SHORT).show()
                }
            }
        }
        ItemTouchHelper(swipeHandler).attachToRecyclerView(rvGoals)
    }

    private fun showAddGoalDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 40, 60, 20)
        }

        val nameInput = EditText(this).apply {
            hint = "Goal Name (e.g., New Laptop)"
            background = ContextCompat.getDrawable(context, R.drawable.expense_editext)
            setPadding(40, 40, 40, 40)
        }

        val targetInput = EditText(this).apply {
            hint = "Target Amount (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
            background = ContextCompat.getDrawable(context, R.drawable.expense_editext)
            setPadding(40, 40, 40, 40)
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            params.setMargins(0, 30, 0, 0)
            layoutParams = params
        }

        layout.addView(nameInput)
        layout.addView(targetInput)

        AlertDialog.Builder(this)
            .setTitle("New Savings Goal")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val name = nameInput.text.toString()
                val target = targetInput.text.toString().toIntOrNull() ?: 0

                if (name.isNotEmpty() && target > 0) {
                    val newGoal = SavingsGoal(
                        title = name,
                        targetAmount = target,
                        currentSaved = 0,
                        isCompleted = false
                    )

                    repository.addSavingsGoal(newGoal) {
                        Toast.makeText(this, "Goal synced to cloud! ☁️", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Please enter valid details", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDepositDialog(goal: SavingsGoal) {
        val input = EditText(this).apply {
            hint = "Amount to add (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
            background = ContextCompat.getDrawable(context, R.drawable.expense_editext)
            setPadding(40, 40, 40, 40)
        }

        val container = LinearLayout(this).apply {
            setPadding(60, 20, 60, 0)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Deposit to ${goal.title}")
            .setView(container)
            .setPositiveButton("Add") { _, _ ->
                val amountToAdd = input.text.toString().toIntOrNull() ?: 0
                if (amountToAdd > 0) {
                    // Updated to use updateSavingsDeposit to match DataRepository
                    // Ensure you pass all 4 required arguments to the repository
                    repository.updateSavingsDeposit(
                        goal.id,           // String
                        goal.currentSaved, // Int (currentAmount)
                        amountToAdd
                    )       // Int (deposit)
                    {                  // () -> Unit (onSuccess callback)
                        val total = goal.currentSaved + amountToAdd
                        val remaining = maxOf(0, goal.targetAmount - total)

                        if (remaining <= 0) {
                            showCompletionDialog(goal.title)
                        } else {
                            Toast.makeText(this, "₹$remaining left!", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadSavingsGoals() {
        // Explicitly naming the type inside the curly braces fixes inference issues
        repository.listenToGoals { allGoals: List<SavingsGoal> ->
            // Filter only active goals
            val activeGoals = allGoals.filter { !it.isCompleted }

            goalsList.clear()
            goalsList.addAll(activeGoals)

            // Notify the adapter to refresh the UI
            adapter.updateData(activeGoals)

            if (activeGoals.isEmpty()) {
                Toast.makeText(this@SavingsActivity, "No active goals yet", Toast.LENGTH_SHORT).show()
            }

            // Update the top header sum
            updateTotalSavingsHeader(activeGoals)

            Log.d("Savings", "Active goals count: ${activeGoals.size}")
        }
    }

    private fun updateTotalSavingsHeader(goals: List<SavingsGoal>) {
        val total = goals.sumOf { it.currentSaved }
        val tvTotalSaved = findViewById<TextView>(R.id.tvTotalSaved)
        // Cleaned up formatting to avoid localization warnings
        tvTotalSaved.text = String.format(Locale.US, "₹%,d", total)
    }

    private fun showCompletionDialog(goalTitle: String) {
        AlertDialog.Builder(this)
            .setTitle("🎉 Goal Achieved!")
            .setMessage("Congratulations! You've fully funded your goal: $goalTitle")
            .setPositiveButton("Awesome") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}