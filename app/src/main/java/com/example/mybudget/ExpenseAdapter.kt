package com.example.mybudget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseAdapter(
    private val onDeleteRequested: (Expense) -> Unit
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    private var expenses: MutableList<Expense> = mutableListOf()
    private var originalExpenses: List<Expense> = listOf()
    private var isPrivacyMode = false

    fun setData(newExpenses: List<Expense>) {
        originalExpenses = newExpenses
        expenses = newExpenses.toMutableList()
        notifyDataSetChanged()
    }

    fun setPrivacyMode(enabled: Boolean) {
        isPrivacyMode = enabled
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        expenses = if (query.isEmpty()) {
            originalExpenses.toMutableList()
        } else {
            originalExpenses.filter {
                it.category.contains(query, ignoreCase = true) ||
                        it.amount.toString().contains(query)
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)
        return ExpenseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val expense = expenses[position]

        holder.tvCategory.text = expense.category

        holder.tvAmount.text = if (isPrivacyMode) {
            "₹****"
        } else {
            "₹${expense.amount}"
        }

        holder.itemView.setOnLongClickListener {
            showPopupMenu(holder.itemView, expense)
            true
        }
    }

    private fun showPopupMenu(view: View, expense: Expense) {
        val popup = PopupMenu(view.context, view)
        popup.inflate(R.menu.expense_item_menu)
        popup.setOnMenuItemClickListener {
            if (it.itemId == R.id.menu_delete) {
                onDeleteRequested(expense)
                true
            } else false
        }
        popup.show()
    }

    override fun getItemCount(): Int = expenses.size

    class ExpenseViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCategory: TextView = view.findViewById(R.id.tvCategory)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val ivCategoryIcon: ImageView = view.findViewById(R.id.ivCategoryIcon)

        fun bind(expense: Expense, isPrivacyMode: Boolean) {
            tvCategory.text = expense.category
            tvAmount.text = if (isPrivacyMode) "₹****" else "₹${expense.amount}"

            // Basic date display - you can enhance this with actual timestamps later
            val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
            val date = Date(expense.timestamp)
            tvDate.text = sdf.format(date)

            // Premium Touch: Change icon based on category
            when (expense.category) {
                "Food" -> ivCategoryIcon.setImageResource(R.drawable.stats) // Replace with food icon if you have one
                "Shopping" -> ivCategoryIcon.setImageResource(R.drawable.user)
                else -> ivCategoryIcon.setImageResource(R.drawable.stats)
            }
        }
    }
}