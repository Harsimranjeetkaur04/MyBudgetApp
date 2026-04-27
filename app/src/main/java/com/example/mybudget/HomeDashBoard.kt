package com.example.mybudget

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import android.content.Context

import java.util.*

class HomeDashBoard : AppCompatActivity(), android.hardware.SensorEventListener {

    private lateinit var dbHelper: ExpenseDatabaseHelper
    private var isPrivacyMode = false
    private var currentTheme = "dark"
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ExpenseAdapter
    private lateinit var totalExpenseTextView: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvExpenseSplit: TextView
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var privacyPrefs: android.content.SharedPreferences

    private lateinit var micAnimation: LottieAnimationView
    private lateinit var micHint: TextView
    private var speechRecognizer: SpeechRecognizer? = null

    private lateinit var todayRecyclerView: RecyclerView
    private lateinit var todayAdapter: TodayExpenseAdapter

    // Insights Views
    private lateinit var insightText: TextView
    private lateinit var tipText: TextView

    private lateinit var sensorManager: android.hardware.SensorManager
    private var accelerometer: android.hardware.Sensor? = null
    private var lastSensorActionTime = 0L
    private val sensorCooldown = 800L

    private var cachedSpentText = "₹0"
    private val repository = DataRepository()
    private var lastExpenses: List<Expense> = emptyList()

    // Goal Views
    private lateinit var mainGoalCard: View
    private lateinit var tvMainGoalTitle: TextView
    private lateinit var tvMainGoalStatus: TextView
    private lateinit var pbMainGoal: com.mikhaellopez.circularprogressbar.CircularProgressBar

    private val categoryKeywordMap = mapOf(
        "milk" to "Groceries", "rice" to "Groceries", "vegetables" to "Groceries",
        "pizza" to "Food", "burger" to "Food", "coffee" to "Food",
        "uber" to "Transport", "ola" to "Transport", "petrol" to "Transport",
        "movie" to "Entertainment", "netflix" to "Entertainment",
        "shopping" to "Shopping", "clothes" to "Shopping",
        "book" to "Education", "fees" to "Education",
        "rent" to "Bills", "wifi" to "Bills", "medicine" to "Health"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_dash_board)

        currentTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getString("theme_mode", "dark") ?: "dark"

        dbHelper = ExpenseDatabaseHelper(this)
        prefs = getSharedPreferences("user_prefs", MODE_PRIVATE)
        privacyPrefs = getSharedPreferences("privacy_prefs", MODE_PRIVATE)

        initViews()
        setupRecyclerViews()
        setupInsets()

        if (currentTheme == "light") {
            applyLightDashboardTheme()
        }

        checkMonthlyReset()
        setupQuickActions()

        sensorManager = getSystemService(SENSOR_SERVICE) as android.hardware.SensorManager
        accelerometer = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)

        requestNotificationPermission()
        createNotificationChannel()

        isPrivacyMode = privacyPrefs.getBoolean("privacy_enabled", false)
        refreshPrivacyUI()

        setupUsername()
        setupBudgetEdit()
        setupVoiceInput()
        setupBottomNavigation()

        // Start monitoring the top goal
        loadTopGoal()
        startExpenseListener()
    }

    private fun initViews() {
        // 1. Core View Binding
        totalExpenseTextView = findViewById(R.id.totalExpenses)
        tvIncome = findViewById(R.id.tvIncome)
        tvExpenseSplit = findViewById(R.id.tvExpenseSplit)
        recyclerView = findViewById(R.id.transactionRecyclerView)
        todayRecyclerView = findViewById(R.id.todayRecyclerView)
        micAnimation = findViewById(R.id.micAnimation)
        micHint = findViewById(R.id.micHint)
        insightText = findViewById(R.id.insightText)
        tipText = findViewById(R.id.tipText)

        // 1.5 Load cached values to prevent flicker
        val cachedBudget = prefs.getInt("planned_budget", 0)
        val cachedTotal = prefs.getInt("last_total_expense", 0)
        
        cachedSpentText = "₹$cachedTotal"
        tvIncome.text = "₹$cachedBudget"
        totalExpenseTextView.text = cachedSpentText
        tvExpenseSplit.text = cachedSpentText


        // 2. Goal Views (Ensure pbMainGoal is declared as CircularProgressBar)
        mainGoalCard = findViewById(R.id.mainGoalCard)
        tvMainGoalTitle = findViewById(R.id.tvMainGoalTitle)
        tvMainGoalStatus = findViewById(R.id.tvMainGoalStatus)
        pbMainGoal = findViewById(R.id.cpbMainGoal)

        // 3. The Toolbar Setup
        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.topToolbar)

        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_invoice -> { startActivity(Intent(this, Invoice::class.java)); true }
                R.id.menu_learn -> { startActivity(Intent(this, FinanceWebViewActivity::class.java)); true }
                R.id.menu_ai -> { startActivity(Intent(this, BudgetChatActivity::class.java)); true }
                R.id.menu_privacy -> {
                    if (isPrivacyMode) disablePrivacyMode() else enablePrivacyMode()
                    true
                }
                R.id.menu_settings -> { SettingsBottomSheet(this).show(); true }
                R.id.menu_about -> {
                    Toast.makeText(this, "💸 MyBudget v1.0", Toast.LENGTH_LONG).show()
                    true
                }
                else -> false
            }
        }
    }


    fun performFullReset() {
        repository.deleteUserAccount { success ->
            if (success) {
                // 1. Wipe SQLite
                val db = dbHelper.writableDatabase
                db.delete(ExpenseDatabaseHelper.TABLE_NAME, null, null)

                // 2. Clear Auth Session
                FirebaseAuth.getInstance().signOut()

                // 3. Clear Preferences
                getSharedPreferences("MyBudgetPrefs", Context.MODE_PRIVATE).edit().clear().apply()

                // 4. Restart
                Toast.makeText(this, "System Restored to Factory Settings", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, AuthActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }
    }


    private fun startExpenseListener() {
        repository.listenToExpenses { expenses ->
            runOnUiThread {
                updateUIWithExpenses(expenses)
            }
        }
    }

    private fun setupQuickActions() {
        findViewById<Button>(R.id.chipAddExpense).setOnClickListener {
            startActivityForResult(Intent(this, AddExpense::class.java), 101)
        }

        findViewById<Button>(R.id.chipGoal).setOnClickListener {
            startActivity(Intent(this, SavingsActivity::class.java))
        }

        findViewById<Button>(R.id.chipSplit).setOnClickListener {
            showSplitExpenseDialog()
        }
    }

    private fun setupRecyclerViews() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ExpenseAdapter { deleteWithUndo(it) }
        recyclerView.adapter = adapter

        todayRecyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        todayAdapter = TodayExpenseAdapter()
        todayRecyclerView.adapter = todayAdapter
    }

    private fun loadExpenses() {
        val expenses = dbHelper.getAllExpenses()
        updateUI(expenses)
    }

    private fun updateUI(expenses: List<Expense>) {
        if (expenses.isEmpty()) {
            totalExpenseTextView.text = "₹0"
            insightText.text = "👋 Welcome, Simran!"
            tipText.text = "Add your first expense to see smart AI insights."
            mainGoalCard.visibility = View.GONE // Hide until a goal is added
        } else {
            adapter.setData(expenses)
            todayAdapter.setData(expenses.take(5))
            updateHeroBalance(expenses.sumOf { it.amount })
        }
    }
    private fun updateUIWithExpenses(expenses: List<Expense>) {
        lastExpenses = expenses
        val total = expenses.sumOf { it.amount }
        cachedSpentText = "₹$total"
        adapter.setData(expenses)
        
        // Update the horizontal 'Today' bar
        todayAdapter.setData(expenses.take(5))
        
        updateAnalytics(expenses)
        updateHeroBalance(total)
        refreshPrivacyUI()
    }

    private fun updateHeroBalance(total: Int) {
        val budget = prefs.getInt("planned_budget", 0)
        
        // Cache the total to prevent flicker on next start
        prefs.edit().putInt("last_total_expense", total).apply()

        val headerCard = findViewById<View>(R.id.headerCard)

        // Logic: If spent > 80% of budget, turn header a soft red
        if (budget > 0 && total > (budget * 0.8)) {
            headerCard.backgroundTintList = ContextCompat.getColorStateList(this, R.color.danger_red)
        } else {
            headerCard.backgroundTintList = ContextCompat.getColorStateList(this, R.color.primary_blue)
        }

        tvIncome.text = "₹$budget"
        tvExpenseSplit.text = "₹$total"
        totalExpenseTextView.text = "₹$total"
    }

    private fun enablePrivacyMode() {
        isPrivacyMode = true
        privacyPrefs.edit { putBoolean("privacy_enabled", true) }
        totalExpenseTextView.text = "₹****"
        tvIncome.text = "₹****"
        tvExpenseSplit.text = "₹****"
        adapter.setPrivacyMode(true)
        todayAdapter.setPrivacyMode(true)
    }

    private fun disablePrivacyMode() {
        isPrivacyMode = false
        privacyPrefs.edit { putBoolean("privacy_enabled", false) }
        totalExpenseTextView.text = cachedSpentText
        tvIncome.text = "₹${prefs.getInt("planned_budget", 0)}"
        tvExpenseSplit.text = cachedSpentText
        adapter.setPrivacyMode(false)
        todayAdapter.setPrivacyMode(false)
    }

    private fun refreshPrivacyUI() {
        if (isPrivacyMode) enablePrivacyMode() else disablePrivacyMode()
    }

    private fun applyLightDashboardTheme() {
        findViewById<View>(R.id.headerCard).backgroundTintList = ContextCompat.getColorStateList(this, R.color.light_card)
        findViewById<BottomNavigationView>(R.id.bottomNavigation).setBackgroundColor(getColor(R.color.light_card))
        findViewById<TextView>(R.id.totalExpenses).setTextColor(getColor(R.color.light_text))
        val insightCard = findViewById<View>(R.id.insightText).parent as View
        insightCard.backgroundTintList = ContextCompat.getColorStateList(this, R.color.light_card)
    }

    private fun setupUsername() {
        val userName = prefs.getString("username", "User") ?: "User"
        findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.topToolbar).title = "Hello, $userName"
    }

    private fun setupBudgetEdit() {
        findViewById<ImageButton>(R.id.btnEditBudget).setOnClickListener {
            val input = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                hint = "e.g. 20000"
                setPadding(50, 40, 50, 40)
            }

            AlertDialog.Builder(this)
                .setTitle("Target Budget")
                .setMessage("Update your monthly spending limit:")
                .setView(input)
                .setPositiveButton("Set Limit") { _, _ ->
                    val amount = input.text.toString().toIntOrNull() ?: return@setPositiveButton

                    // Save budget
                    prefs.edit().putInt("planned_budget", amount).apply()

                    // Update UI immediately
                    tvIncome.text = "₹$amount"
                    
                    // Refresh budget display and insights instantly
                    updateHeroBalance(lastExpenses.sumOf { it.amount })
                    updateAnalytics(lastExpenses)

                    Toast.makeText(this, "Budget updated to ₹$amount", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Maybe Later", null)
                .show()
        }
    }

    private fun setupVoiceInput() {
        findViewById<FloatingActionButton>(R.id.voiceInputBtn).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            } else {
                startSpeechRecognition()
            }
        }
    }

    private fun startSpeechRecognition() {
        micAnimation.visibility = View.VISIBLE
        micHint.visibility = View.VISIBLE
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                micAnimation.visibility = View.GONE
                micHint.visibility = View.GONE
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.getOrNull(0) ?: return
                processSpokenText(text)
            }
            override fun onError(error: Int) { micAnimation.visibility = View.GONE; micHint.visibility = View.GONE }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer?.startListening(intent)
    }

    private fun processSpokenText(spokenText: String) {
        val lowerText = spokenText.lowercase()
        val amount = Regex("(\\d+)").find(lowerText)?.value?.toIntOrNull() ?: return
        val category = categoryKeywordMap.entries
            .firstOrNull { lowerText.contains(it.key) }?.value ?: "Miscellaneous"

        val cloudExpense = CloudExpense(category = category, amount = amount)

        // ✅ ONLY save to Firebase
        repository.addExpense(cloudExpense) {
            runOnUiThread {
                // Firebase listener will auto-update the UI
            }
        }
    }

    private fun setupBottomNavigation() {
        findViewById<BottomNavigationView>(R.id.bottomNavigation).setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_add -> { startActivity(Intent(this, AddExpense::class.java)); true }
                R.id.nav_profile -> { ProfileBottomSheet(this).show(prefs.getString("username", "User") ?: "User"); true }
                R.id.nav_stats -> { startActivity(Intent(this, AnalyticsActivity::class.java)); true }
                else -> false
            }
        }
    }

    private fun updateAnalytics(expenses: List<Expense>) {
        if (expenses.isEmpty()) {
            insightText.text = "🧠 Awaiting Data..."
            tipText.text = "Start logging your expenses to unlock personalized AI insights."
            return
        }

        val budget = prefs.getInt("planned_budget", 0)
        
        // Filter for current month to match monthly budget logic
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)
        
        val monthlyExpenses = expenses.filter {
            val expCal = Calendar.getInstance().apply { timeInMillis = it.timestamp }
            expCal.get(Calendar.MONTH) == currentMonth && expCal.get(Calendar.YEAR) == currentYear
        }

        val totalMonthly = monthlyExpenses.sumOf { it.amount }
        val topCategory = monthlyExpenses.groupBy { it.category }
            .maxByOrNull { it.value.sumOf { e -> e.amount } }

        insightText.text = "🧠 Smart AI Insight"

        tipText.text = when {
            budget > 0 && totalMonthly > budget -> 
                "Budget Exceeded! You are ₹${totalMonthly - budget} over your limit. 🚨"
            budget > 0 && totalMonthly > (budget * 0.8) -> 
                "Be careful! You've used ${((totalMonthly.toFloat() / budget) * 100).toInt()}% of your budget. ⚠️"
            topCategory != null && topCategory.key == "Food" && totalMonthly > 0 && (topCategory.value.sumOf { it.amount }.toFloat() / totalMonthly) > 0.4 ->
                "You're spending a lot on Food. Try meal prepping to save some cash! 🥗"
            totalMonthly > 0 -> 
                "Your spending is healthy. Keep tracking to stay on top of your goals! ✅"
            else -> 
                "No expenses recorded this month yet. A fresh start! ✨"
        }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 101 && resultCode == RESULT_OK) {
            // No need to reload manually because Firebase listener will auto-update UI
        }
    }

    private fun deleteWithUndo(expense: Expense) {
        // This call must match the function name in your Helper
        val isDeleted = dbHelper.deleteExpenseById(expense.id)

        if (isDeleted) {
            Snackbar.make(recyclerView, "Deleted ${expense.category}", Snackbar.LENGTH_LONG)
                .setAction("UNDO") {
                    // Re-insert if user clicks undo
                    dbHelper.insertExpense(expense.id, expense.category, expense.amount)
                    loadExpenses()
                }.show()
        }

        loadExpenses() // Refresh the UI
    }

    private fun checkMonthlyReset() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val savedMonth = prefs.getInt("saved_month", -1)
        if (savedMonth != -1 && currentMonth != savedMonth) {
            prefs.edit().putInt("saved_month", currentMonth).putInt("planned_budget", 0).apply()
            Toast.makeText(this, "📅 New month started!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkBudgetThreshold(totalSpent: Int) {
        val budget = prefs.getInt("planned_budget", 0)
        if (budget <= 0) return
        val percentage = (totalSpent * 100) / budget
        if (percentage >= 100) sendNotification("🚨 Budget Exceeded!")
        else if (percentage >= 80) sendNotification("⚠️ 80% Budget Reached")
    }

    private fun sendNotification(msg: String) {
        val builder = androidx.core.app.NotificationCompat.Builder(this, "budget_alerts")
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("MyBudget Alert")
            .setContentText(msg)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            try {
                androidx.core.app.NotificationManagerCompat.from(this).notify(101, builder.build())
            } catch (e: SecurityException) { }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel("budget_alerts", "Alerts", android.app.NotificationManager.IMPORTANCE_HIGH)
            getSystemService(android.app.NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 102)
        }
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bottomNavigation)) { v, i ->
            v.setPadding(0, 0, 0, i.getInsets(Type.systemBars()).bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    override fun onSensorChanged(event: android.hardware.SensorEvent?) {
        val z = event?.values?.get(2) ?: return
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastSensorActionTime < sensorCooldown) return
        if (z <= -8 && !isPrivacyMode) { enablePrivacyMode(); lastSensorActionTime = currentTime }
        else if (z > -5 && isPrivacyMode) { disablePrivacyMode(); lastSensorActionTime = currentTime }
    }

    private fun showSplitExpenseDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 40, 60, 20)
        }
        val amountInput = EditText(this).apply {
            hint = "Total amount to split (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER
            background = ContextCompat.getDrawable(context, R.drawable.expense_editext)
            setPadding(40, 40, 40, 40)
        }
        val peopleInput = EditText(this).apply {
            hint = "Number of people"
            inputType = InputType.TYPE_CLASS_NUMBER
            background = ContextCompat.getDrawable(context, R.drawable.expense_editext)
            setPadding(40, 40, 40, 40)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 30, 0, 0)
            }
        }
        layout.addView(amountInput)
        layout.addView(peopleInput)

        AlertDialog.Builder(this)
            .setTitle("🤝 Split Expense")
            .setView(layout)
            .setPositiveButton("Calculate") { _, _ ->
                val total = amountInput.text.toString().toIntOrNull() ?: 0
                val people = peopleInput.text.toString().toIntOrNull() ?: 0
                if (people > 0) {
                    val perPerson = total / people
                    tvExpenseSplit.text = "₹$perPerson/pp"
                    Toast.makeText(this, "Each pays: ₹$perPerson", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Updated loadTopGoal for Realtime Database
    private fun loadTopGoal() {
        repository.listenToTopGoal { goal ->
            runOnUiThread {
                if (goal != null) {
                    mainGoalCard.visibility = View.VISIBLE
                    tvMainGoalTitle.text = goal.title

                    val progress = if (goal.targetAmount > 0) {
                        (goal.currentSaved.toFloat() / goal.targetAmount.toFloat()) * 100
                    } else 0f

                    tvMainGoalStatus.text = "₹${goal.currentSaved} / ₹${goal.targetAmount}"
                    pbMainGoal.setProgressWithAnimation(progress, 1500)

                    // Trigger celebration if goal is reached!
                    if (progress >= 100f && !goal.isCompleted) {
                        triggerCelebration()
                        // Mark as completed in DB so it doesn't fire every time you open the app
                        repository.archiveGoal(goal.id) {
                            Toast.makeText(this, "Goal Achieved! 🏆", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    mainGoalCard.visibility = View.GONE
                }
            }
        }
    }
    override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
    override fun onResume() {
        super.onResume()
        accelerometer?.also { sensorManager.registerListener(this, it, android.hardware.SensorManager.SENSOR_DELAY_NORMAL) }
    }
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }
    private fun triggerCelebration() {
        val konfettiView = findViewById<nl.dionsegijn.konfetti.xml.KonfettiView>(R.id.konfettiView)
        val party = nl.dionsegijn.konfetti.core.Party(
            speed = 0f,
            maxSpeed = 30f,
            damping = 0.9f,
            spread = 360,
            colors = listOf(0xfce18a, 0xff726d, 0xf4306d, 0xb980ff),
            emitter = nl.dionsegijn.konfetti.core.emitter.Emitter(duration = 100, java.util.concurrent.TimeUnit.MILLISECONDS).max(100),
            position = nl.dionsegijn.konfetti.core.Position.Relative(0.5, 0.3)
        )
        konfettiView.start(party)
    }
}