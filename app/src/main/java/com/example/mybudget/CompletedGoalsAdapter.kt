package com.example.mybudget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CompletedGoalsAdapter(private var completedList: List<SavingsGoal>) :
    RecyclerView.Adapter<CompletedGoalsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvCompletedTitle)
        val amount: TextView = view.findViewById(R.id.tvCompletedAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_completed_goal, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val goal = completedList[position]
        holder.title.text = goal.title
        holder.amount.text = "Success: ₹${String.format("%,d", goal.targetAmount)} Saved"
    }

    override fun getItemCount() = completedList.size

    fun updateData(newList: List<SavingsGoal>) {
        completedList = newList
        notifyDataSetChanged()
    }
}