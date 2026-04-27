package com.example.mybudget

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DataRepository {

    private val db = FirebaseDatabase.getInstance().reference

    private fun getUserId(): String {
        return FirebaseAuth.getInstance().currentUser?.uid ?: ""
    }

    // --- SAVINGS GOALS LOGIC ---

    fun addSavingsGoal(goal: SavingsGoal, onSuccess: () -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        val goalId = db.child("users").child(userId).child("savings_goals").push().key ?: return
        val updatedGoal = goal.copy(id = goalId, timestamp = System.currentTimeMillis())

        db.child("users").child(userId).child("savings_goals").child(goalId)
            .setValue(updatedGoal)
            .addOnSuccessListener { onSuccess() }
    }

    // Renamed from 'depositToGoal' to fix the "never used" warning
    fun updateSavingsDeposit(goalId: String, currentAmount: Int, deposit: Int, onSuccess: () -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        val newTotal = currentAmount + deposit
        db.child("users").child(userId).child("savings_goals").child(goalId)
            .child("currentSaved")
            .setValue(newTotal)
            .addOnSuccessListener { onSuccess() }
    }

    fun archiveGoal(goalId: String, onSuccess: () -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        db.child("users").child(userId).child("savings_goals").child(goalId)
            .child("isCompleted")
            .setValue(true)
            .addOnSuccessListener { onSuccess() }
    }

    // --- REAL-TIME LISTENERS ---

    fun listenToGoals(onDataChange: (List<SavingsGoal>) -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        db.child("users").child(userId).child("savings_goals")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val goals = mutableListOf<SavingsGoal>()
                    for (child in snapshot.children) {
                        val goal = child.getValue(SavingsGoal::class.java)
                        goal?.let { goals.add(it) }
                    }
                    onDataChange(goals)
                }

                override fun onCancelled(error: DatabaseError) {
                    android.util.Log.e("Repo", "Error: ${error.message}")
                }
            })
    }
    // --- EXPENSE LOGIC ---

    fun addExpense(expense: CloudExpense, onSuccess: () -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        // Use the ID already assigned to the expense (for sync consistency with local DB)
        val expenseId = expense.id

        db.child("users").child(userId).child("expenses").child(expenseId)
            .setValue(expense)
            .addOnSuccessListener { onSuccess() }
    }

    fun listenToExpenses(onDataChange: (List<Expense>) -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        db.child("users").child(userId).child("expenses")
            .orderByChild("timestamp")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val expenseList = mutableListOf<Expense>()
                    for (child in snapshot.children) {
                        val cloudExp = child.getValue(CloudExpense::class.java)
                        cloudExp?.let {
                            // Map CloudExpense to the Expense object used by your Adapter
                            expenseList.add(Expense(it.id, it.category, it.amount, it.timestamp))
                        }
                    }
                    // Reverse to show the most recent transaction at the top
                    onDataChange(expenseList.reversed())
                }

                override fun onCancelled(error: DatabaseError) {
                    android.util.Log.e("Repo", "Expense Error: ${error.message}")
                }
            })
    }
    fun deleteUserAccount(onComplete: (Boolean) -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) {
            onComplete(false)
            return
        }
        db.child("users").child(userId).removeValue()
            .addOnSuccessListener {
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    fun listenToTopGoal(onGoalUpdate: (SavingsGoal?) -> Unit) {
        val userId = getUserId()
        if (userId.isEmpty()) return

        // Fetch all goals and find the first incomplete one in code to avoid index issues
        db.child("users").child(userId).child("savings_goals")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val goals = mutableListOf<SavingsGoal>()
                    for (child in snapshot.children) {
                        val goal = child.getValue(SavingsGoal::class.java)
                        if (goal != null && !goal.isCompleted) {
                            goals.add(goal)
                        }
                    }
                    // Sort by timestamp or just take the first one
                    onGoalUpdate(goals.firstOrNull())
                }
                override fun onCancelled(error: DatabaseError) {
                    android.util.Log.e("Repo", "Firebase Error: ${error.message}")
                }
            })
    }
}