package com.example.mybudget

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SavingsAdapter(
    private var goals: List<SavingsGoal>,
    private val onGoalClick: (SavingsGoal) -> Unit // Added callback
) : RecyclerView.Adapter<SavingsAdapter.GoalViewHolder>() {

    class GoalViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvGoalTitle)
        val target: TextView = view.findViewById(R.id.tvGoalTarget)
        val progressText: TextView = view.findViewById(R.id.tvGoalProgress)
        val progressBar: ProgressBar = view.findViewById(R.id.pbGoal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_goal, parent, false)
        return GoalViewHolder(view)
    }

    override fun onBindViewHolder(holder: GoalViewHolder, position: Int) {
        val goal = goals[position]
        holder.title.text = goal.title
        holder.target.text = "₹${goal.targetAmount}"
        holder.progressText.text = "₹${goal.currentSaved} saved so far"

        val percent = if (goal.targetAmount > 0) (goal.currentSaved * 100) / goal.targetAmount else 0
        holder.progressBar.progress = percent

        // Trigger the deposit dialog on click
        holder.itemView.setOnClickListener { onGoalClick(goal) }
    }

    override fun getItemCount() = goals.size

    fun updateData(newList: List<SavingsGoal>) {
        goals = newList
        notifyDataSetChanged()
    }
}