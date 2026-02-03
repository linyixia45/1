package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class StatisticsActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var tvMonthlyIncome: TextView
    private lateinit var tvMonthlyExpense: TextView
    private lateinit var tvBudget: TextView
    private lateinit var btnSetBudget: Button
    private lateinit var progressBudget: LinearProgressIndicator
    private lateinit var tvBudgetStatus: TextView
    private lateinit var btnCheckIn: MaterialButton
    private lateinit var cardCheckIn: MaterialCardView
    private lateinit var tvCheckInStatus: TextView
    private lateinit var tvCheckInCount: TextView
    private lateinit var tvTotalTransactions: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvPaymentRecognized: TextView
    private lateinit var chartCategories: PieChart
    private lateinit var chartTrend: LineChart

    private lateinit var dataManager: TransactionDataManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)

        initViews()
        setupToolbar()
        dataManager = TransactionDataManager(this)
        loadStatistics()
        setupBudget()
        setupCharts()
        checkCheckInStatus()
        setupListeners()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        tvMonthlyIncome = findViewById(R.id.tvMonthlyIncome)
        tvMonthlyExpense = findViewById(R.id.tvMonthlyExpense)
        tvBudget = findViewById(R.id.tvBudget)
        btnSetBudget = findViewById(R.id.btnSetBudget)
        progressBudget = findViewById(R.id.progressBudget)
        tvBudgetStatus = findViewById(R.id.tvBudgetStatus)
        btnCheckIn = findViewById(R.id.btnCheckIn)
        cardCheckIn = findViewById(R.id.cardCheckIn)
        tvCheckInStatus = findViewById(R.id.tvCheckInStatus)
        tvCheckInCount = findViewById(R.id.tvCheckInCount)
        tvTotalTransactions = findViewById(R.id.tvTotalTransactions)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        tvPaymentRecognized = findViewById(R.id.tvPaymentRecognized)
        chartCategories = findViewById(R.id.chartCategories)
        chartTrend = findViewById(R.id.chartTrend)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun loadStatistics() {
        val prefs = getSharedPreferences("statistics", Context.MODE_PRIVATE)
        val totalTransactions = prefs.getInt("total_transactions", 0)
        val totalAmount = prefs.getFloat("total_amount", 0f)
        val paymentRecognized = prefs.getInt("payment_recognized", 0)

        tvTotalTransactions.text = "自动记账：$totalTransactions 笔"
        tvTotalAmount.text = "总交易金额：¥${String.format("%.2f", totalAmount)}"
        tvPaymentRecognized.text = "支付识别：$paymentRecognized 笔"

        updateMonthlyStatistics()
    }

    private fun updateMonthlyStatistics() {
        val transactions = dataManager.loadTransactions()
        val currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))

        val monthlyIncome = transactions
            .filter { it.type == TransactionType.INCOME && it.date.startsWith(currentMonth) }
            .sumOf { it.amount }

        val monthlyExpense = transactions
            .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonth) }
            .sumOf { it.amount }

        tvMonthlyIncome.text = "¥${String.format("%.2f", monthlyIncome)}"
        tvMonthlyExpense.text = "¥${String.format("%.2f", monthlyExpense)}"
    }

    private fun setupBudget() {
        val prefs = getSharedPreferences("budget", Context.MODE_PRIVATE)
        val budget = prefs.getFloat("monthly_budget", 2000f)
        tvBudget.text = "¥${String.format("%.0f", budget)}"

        val transactions = dataManager.loadTransactions()
        val currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val monthlyExpense = transactions
            .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonth) }
            .sumOf { it.amount }

        val progress = minOf((monthlyExpense / budget * 100).toInt(), 100)
        progressBudget.progress = progress
        tvBudgetStatus.text = "已使用: ¥${String.format("%.2f", monthlyExpense)} / ¥${String.format("%.0f", budget)}"
    }

    private fun setupCharts() {
        setupCategoryChart()
        setupTrendChart()
    }

    private fun setupCategoryChart() {
        val transactions = dataManager.loadTransactions()
        val currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        
        val categoryMap = transactions
            .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonth) }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val entries = categoryMap.map { (category, amount) ->
            PieEntry(amount.toFloat(), category)
        }

        if (entries.isNotEmpty()) {
            val dataSet = PieDataSet(entries, "")
            dataSet.colors = listOf(
                R.color.food_color, R.color.transport_color, R.color.shopping_color,
                R.color.entertainment_color, R.color.primary_500, R.color.secondary_500,
                R.color.income, R.color.expense
            ).map { resources.getColor(it, theme) }
            dataSet.valueTextSize = 12f
            dataSet.valueTextColor = resources.getColor(R.color.text_white, theme)
            dataSet.valueFormatter = PercentFormatter()

            val data = PieData(dataSet)
            chartCategories.data = data
            chartCategories.setUsePercentValues(true)
            chartCategories.description.isEnabled = false
            chartCategories.legend.isEnabled = true
            chartCategories.centerText = "支出分类"
            chartCategories.setCenterTextSize(16f)
            chartCategories.setCenterTextColor(resources.getColor(R.color.text_primary, theme))
        }

        chartCategories.invalidate()
    }

    private fun setupTrendChart() {
        val transactions = dataManager.loadTransactions()
        val last30Days = (0 until 30).reversed().map { days ->
            LocalDate.now().minusDays(days.toLong())
        }

        val incomeEntries = mutableListOf<Entry>()
        val expenseEntries = mutableListOf<Entry>()

        last30Days.forEachIndexed { index, date ->
            val dateStr = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            
            val dayIncome = transactions
                .filter { it.type == TransactionType.INCOME && it.date.startsWith(dateStr) }
                .sumOf { it.amount }

            val dayExpense = transactions
                .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(dateStr) }
                .sumOf { it.amount }

            incomeEntries.add(Entry(index.toFloat(), dayIncome.toFloat()))
            expenseEntries.add(Entry(index.toFloat(), dayExpense.toFloat()))
        }

        val incomeSet = LineDataSet(incomeEntries, "收入")
        incomeSet.color = resources.getColor(R.color.income, theme)
        incomeSet.lineWidth = 2f
        incomeSet.circleHoleColor = resources.getColor(R.color.income, theme)
        incomeSet.circleRadius = 4f
        incomeSet.fillColor = resources.getColor(R.color.income, theme)
        incomeSet.fillAlpha = 100
        incomeSet.setDrawFilled(true)
        incomeSet.valueTextSize = 10f

        val expenseSet = LineDataSet(expenseEntries, "支出")
        expenseSet.color = resources.getColor(R.color.expense, theme)
        expenseSet.lineWidth = 2f
        expenseSet.circleHoleColor = resources.getColor(R.color.expense, theme)
        expenseSet.circleRadius = 4f
        expenseSet.fillColor = resources.getColor(R.color.expense, theme)
        expenseSet.fillAlpha = 100
        expenseSet.setDrawFilled(true)
        expenseSet.valueTextSize = 10f

        val data = LineData(incomeSet, expenseSet)
        chartTrend.data = data
        chartTrend.description.isEnabled = false
        chartTrend.legend.isEnabled = true

        val xAxis = chartTrend.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setLabelCount(7, true)
        xAxis.valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val index = value.toInt()
                if (index in last30Days.indices) {
                    return last30Days[index].format(DateTimeFormatter.ofPattern("dd"))
                }
                return ""
            }
        }

        val leftAxis = chartTrend.axisLeft
        leftAxis.setDrawGridLines(true)
        leftAxis.granularity = 1f

        val rightAxis = chartTrend.axisRight
        rightAxis.isEnabled = false

        chartTrend.invalidate()
    }

    private fun checkCheckInStatus() {
        val prefs = getSharedPreferences("check_in", Context.MODE_PRIVATE)
        val lastCheckInDate = prefs.getString("last_check_in_date", "")
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val checkInCount = prefs.getInt("check_in_count", 0)

        tvCheckInCount.text = "累计打卡：$checkInCount 天"

        if (lastCheckInDate == today) {
            tvCheckInStatus.text = "今日已打卡"
            btnCheckIn.isEnabled = false
            btnCheckIn.text = "已打卡"
        } else {
            tvCheckInStatus.text = "今日未打卡"
            btnCheckIn.isEnabled = true
            btnCheckIn.text = "打卡"
        }
    }

    private fun setupListeners() {
        btnSetBudget.setOnClickListener {
            showSetBudgetDialog()
        }

        btnCheckIn.setOnClickListener {
            performCheckIn()
        }
    }

    private fun showSetBudgetDialog() {
        val input = EditText(this)
        input.hint = "输入月度预算"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.setText(tvBudget.text.toString().replace("¥", ""))

        MaterialAlertDialogBuilder(this)
            .setTitle("设置月度预算")
            .setView(input)
            .setPositiveButton("确定") { _, _ ->
                val budgetStr = input.text.toString()
                if (budgetStr.isNotEmpty()) {
                    val budget = budgetStr.toFloatOrNull()
                    if (budget != null && budget > 0) {
                        getSharedPreferences("budget", Context.MODE_PRIVATE)
                            .edit()
                            .putFloat("monthly_budget", budget)
                            .apply()
                        setupBudget()
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun performCheckIn() {
        val prefs = getSharedPreferences("check_in", Context.MODE_PRIVATE)
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        
        prefs.edit()
            .putString("last_check_in_date", today)
            .putInt("check_in_count", prefs.getInt("check_in_count", 0) + 1)
            .apply()

        tvCheckInStatus.text = "今日已打卡"
        btnCheckIn.isEnabled = false
        btnCheckIn.text = "已打卡"
        
        val checkInCount = prefs.getInt("check_in_count", 0)
        tvCheckInCount.text = "累计打卡：$checkInCount 天"

        android.widget.Toast.makeText(this, "打卡成功！", android.widget.Toast.LENGTH_SHORT).show()
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, StatisticsActivity::class.java))
        }
    }
}
