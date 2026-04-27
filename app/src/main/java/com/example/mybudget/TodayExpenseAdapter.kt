package com.example.mybudget

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class TodayExpenseAdapter :
    RecyclerView.Adapter<TodayExpenseAdapter.TodayViewHolder>() {
    private var isPrivacyMode = false
    private var expenses: List<Expense> = emptyList()
    private val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())

    fun setData(newExpenses: List<Expense>) {
        this.expenses = newExpenses
        notifyDataSetChanged()
    }

    fun setPrivacyMode(enabled: Boolean) {
        isPrivacyMode = enabled
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodayViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_today_expense, parent, false)
        return TodayViewHolder(view)
    }

    override fun onBindViewHolder(holder: TodayViewHolder, position: Int) {
        val expense = expenses[position]

        holder.category.text = expense.category
        holder.amount.text = if (isPrivacyMode) "₹****" else "₹${expense.amount}"

        // Use the actual timestamp from the database
        val dateString = sdf.format(Date(expense.timestamp))
        holder.time.text = dateString
    }

    override fun getItemCount(): Int = expenses.size

    class TodayViewHolder(view: android.view.View) :
        RecyclerView.ViewHolder(view) {
        val category: TextView = view.findViewById(R.id.todayCategory)
        val amount: TextView = view.findViewById(R.id.todayAmount)
        val time: TextView = view.findViewById(R.id.todayTime)
    }
}