package com.example.mybudget

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry

class AnalyticsActivity : AppCompatActivity() {

    private lateinit var dbHelper: ExpenseDatabaseHelper
    private lateinit var totalSpendText: TextView
    private lateinit var listView: ListView
    private lateinit var pieChart: PieChart
    private lateinit var btnToday: Button
    private lateinit var btnWeek: Button
    private lateinit var btnMonth: Button

    private val repository = DataRepository()
    private var allExpenses: List<Expense> = emptyList()
    private var currentFilter = "today"

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)
        val currentTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getString("theme_mode", "dark")

        if (currentTheme == "light") {
            findViewById<TextView>(R.id.tv_total_spend)
                .setTextColor(getColor(R.color.light_text))
        }
        totalSpendText = findViewById(R.id.tv_total_spend)
        listView = findViewById(R.id.category_list_view)
        pieChart = findViewById(R.id.pie_chart)
        btnToday = findViewById(R.id.btnToday)
        btnWeek = findViewById(R.id.btnWeek)
        btnMonth = findViewById(R.id.btnMonth)

        dbHelper = ExpenseDatabaseHelper(this)

        btnToday.setOnClickListener {
            currentFilter = "today"
            updateTabSelection(btnToday)
            loadFilteredAnalytics("today")
        }

        btnWeek.setOnClickListener {
            currentFilter = "week"
            updateTabSelection(btnWeek)
            loadFilteredAnalytics("week")
        }

        btnMonth.setOnClickListener {
            currentFilter = "month"
            updateTabSelection(btnMonth)
            loadFilteredAnalytics("month")
        }

        // Default startup = Today tab + Today data
        updateTabSelection(btnToday)
        
        AuthManager.signInAnonymously {
            startExpenseListener()
        }
    }

    private fun startExpenseListener() {
        repository.listenToExpenses { expenses ->
            runOnUiThread {
                allExpenses = expenses
                loadFilteredAnalytics(currentFilter)
            }
        }
    }

    private fun loadFilteredAnalytics(type: String) {
        val expenses = if (allExpenses.isNotEmpty()) allExpenses else dbHelper.getAllExpenses()

        val now = System.currentTimeMillis()

        val filtered = when (type) {
            "today" -> expenses.filter {
                now - it.timestamp < 24 * 60 * 60 * 1000
            }

            "week" -> expenses.filter {
                now - it.timestamp < 7 * 24 * 60 * 60 * 1000
            }

            "month" -> expenses.filter {
                now - it.timestamp < 30 * 24 * 60 * 60 * 1000
            }

            else -> expenses
        }

        updateAnalyticsChart(filtered)
    }

    override fun onResume() {
        super.onResume()
        // Fallback to local data if cloud hasn't loaded yet
        if (allExpenses.isEmpty()) {
            loadFilteredAnalytics(currentFilter)
        }
    }

    private fun updateAnalyticsChart(expenses: List<Expense>) {
        val categoryTotals = expenses.groupBy { it.category }
            .mapValues { it.value.sumOf { item -> item.amount } }

        val pieEntries = ArrayList<PieEntry>()
        val listItems = ArrayList<String>()
        var totalSpend = 0f

        categoryTotals.forEach { (category, amount) ->
            totalSpend += amount
            pieEntries.add(PieEntry(amount.toFloat(), category))
            listItems.add("$category: ₹$amount")
        }

        totalSpendText.text = "₹${totalSpend.toInt()}"
        listView.adapter =
            ArrayAdapter(this, android.R.layout.simple_list_item_1, listItems)

        applyPremiumPieStyle(pieEntries)
    }

    private fun applyPremiumPieStyle(entries: ArrayList<PieEntry>) {
        val currentTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getString("theme_mode", "dark")

        val pieDataSet = PieDataSet(entries, "Category-wise Spending")
        pieDataSet.colors = listOf(
            getColor(R.color.premium_accent_start),
            getColor(R.color.premium_primary),
            getColor(R.color.accentGreen),
            getColor(R.color.accentOrange)
        )

        pieDataSet.valueTextSize = 13f
        pieDataSet.valueTextColor = getColor(R.color.theme_text_primary)

        pieChart.data = PieData(pieDataSet)
        pieChart.setUsePercentValues(false)

        pieChart.setEntryLabelColor(getColor(R.color.theme_text_primary))
        pieChart.setEntryLabelTextSize(13f)

        pieChart.centerText = "Spending"
        pieChart.setCenterTextColor(getColor(R.color.theme_text_primary))
        pieChart.setCenterTextSize(18f)

        // ✅ FIXED hole color
        pieChart.isDrawHoleEnabled = true
        pieChart.holeRadius = 58f
        pieChart.transparentCircleRadius = 62f
        pieChart.setHoleColor(getColor(R.color.theme_card_bg))

        // ✅ chart background card blend
        pieChart.setBackgroundColor(getColor(R.color.theme_card_bg))

        // ✅ legend
        pieChart.legend.textColor = getColor(R.color.theme_text_primary)
        pieChart.legend.textSize = 13f

        pieChart.description.isEnabled = false
        pieChart.animateY(900)
        pieChart.invalidate()
    }

    private fun updateTabSelection(selected: Button) {
        val buttons = listOf(btnToday, btnWeek, btnMonth)

        buttons.forEach { button ->
            button.background =
                ContextCompat.getDrawable(this, R.drawable.tab_unselected)

            button.setTextColor(
                ContextCompat.getColor(this, R.color.theme_text_primary)
            )
        }

        selected.background =
            ContextCompat.getDrawable(this, R.drawable.tab_selected)

        selected.setTextColor(
            ContextCompat.getColor(this, android.R.color.white)
        )
    }
}