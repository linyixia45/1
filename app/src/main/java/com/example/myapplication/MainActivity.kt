package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var transactionAdapter: TransactionAdapter
    private val transactions = mutableListOf<Transaction>()
    private val filteredTransactions = mutableListOf<Transaction>()
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var fabSmart: FloatingActionButton
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpense: TextView
    private lateinit var tvBalance: TextView
    private lateinit var btnSettings: android.widget.ImageView
    private lateinit var btnStatistics: android.widget.ImageView
    private lateinit var tvEmptyState: TextView
    private lateinit var tvTransactionCount: TextView
    
    private var newTransactionReceiver: BroadcastReceiver? = null
    private var dataManager: TransactionDataManager? = null
    
    private var isInitialized = false
    private var currentFilter: FilterType = FilterType.ALL

    private enum class FilterType {
        ALL, INCOME, EXPENSE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            setContentView(R.layout.activity_main)
            initViews()
            dataManager = TransactionDataManager(this)
            setupRecyclerView()
            setupFloatingActionButtons()
            loadTransactions()
            updateStatistics()
            addMockDataIfNeeded()
            updateUIForSimpleMode()
            isInitialized = true
            
            Toast.makeText(this, "应用启动成功", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "初始化失败: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        fabSmart = findViewById(R.id.fabSmart)
        fabAdd = findViewById(R.id.fabAdd)
        tvTotalIncome = findViewById(R.id.tvTotalIncome)
        tvTotalExpense = findViewById(R.id.tvTotalExpense)
        tvBalance = findViewById(R.id.tvBalance)
        btnSettings = findViewById(R.id.btnSettings)
        btnStatistics = findViewById(R.id.btnStatistics)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        tvTransactionCount = findViewById(R.id.tvTransactionCount)
    }

    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter { transaction ->
            showDeleteConfirmation(transaction)
        }
        recyclerView.adapter = transactionAdapter
        recyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun setupFloatingActionButtons() {
        fabSmart.setOnClickListener {
            showSmartOptions()
        }

        fabAdd.setOnClickListener {
            if (!isInitialized) {
                Toast.makeText(this, "应用正在初始化，请稍后再试", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AddTransactionDialog.show(this) { transaction ->
                transactions.add(0, transaction)
                applyFilter()
                saveTransactions()
                updateStatistics()
                updateEmptyState()
                Toast.makeText(this, "记账成功", Toast.LENGTH_SHORT).show()
            }
        }
        
        btnSettings.setOnClickListener {
            if (!isInitialized) {
                Toast.makeText(this, "应用正在初始化，请稍后再试", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            try {
                startActivity(Intent(this, SettingsActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "无法打开设置页面: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
        
        btnStatistics.setOnClickListener {
            if (!isInitialized) {
                Toast.makeText(this, "应用正在初始化，请稍后再试", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            try {
                startActivity(Intent(this, StatisticsActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "无法打开统计页面: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }

    private fun showSmartOptions() {
        val options = arrayOf("智能识别（消费凭证）", "批量导入")
        MaterialAlertDialogBuilder(this)
            .setTitle("智能记账")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showSmartRecognize()
                    1 -> showSmartImport()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showSmartRecognize() {
        SmartRecognizeDialog.show(this) { transaction ->
            transactions.add(0, transaction)
            applyFilter()
            saveTransactions()
            updateStatistics()
            updateEmptyState()
            Toast.makeText(this, "智能识别成功，已添加记录", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showSmartImport() {
        SmartImportDialog.show(this) { importedTransactions ->
            transactions.addAll(0, importedTransactions)
            applyFilter()
            saveTransactions()
            updateStatistics()
            updateEmptyState()
            Toast.makeText(this, "成功添加 ${importedTransactions.size} 笔记录", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem?.actionView as? SearchView
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterTransactions(newText ?: "")
                return true
            }
        })
        
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_filter_all -> {
                currentFilter = FilterType.ALL
                applyFilter()
                true
            }
            R.id.action_filter_income -> {
                currentFilter = FilterType.INCOME
                applyFilter()
                true
            }
            R.id.action_filter_expense -> {
                currentFilter = FilterType.EXPENSE
                applyFilter()
                true
            }
            R.id.action_export -> {
                showExportDialog()
                true
            }
            R.id.action_clear -> {
                showClearDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadTransactions() {
        dataManager?.let { manager ->
            val loaded = manager.loadTransactions()
            transactions.clear()
            transactions.addAll(loaded)
            applyFilter()
            updateEmptyState()
        }
    }

    private fun saveTransactions() {
        dataManager?.saveTransactions(transactions)
    }

    private fun applyFilter() {
        filteredTransactions.clear()
        
        when (currentFilter) {
            FilterType.ALL -> filteredTransactions.addAll(transactions)
            FilterType.INCOME -> filteredTransactions.addAll(transactions.filter { it.type == TransactionType.INCOME })
            FilterType.EXPENSE -> filteredTransactions.addAll(transactions.filter { it.type == TransactionType.EXPENSE })
        }
        
        transactionAdapter.submitList(filteredTransactions)
    }

    private fun filterTransactions(query: String) {
        val lowercaseQuery = query.lowercase()
        
        val filtered = when (currentFilter) {
            FilterType.ALL -> transactions
            FilterType.INCOME -> transactions.filter { it.type == TransactionType.INCOME }
            FilterType.EXPENSE -> transactions.filter { it.type == TransactionType.EXPENSE }
        }
        
        filteredTransactions.clear()
        filteredTransactions.addAll(filtered.filter { transaction ->
            transaction.category.lowercase().contains(lowercaseQuery) ||
            transaction.note.lowercase().contains(lowercaseQuery) ||
            transaction.amount.toString().contains(lowercaseQuery)
        })
        
        transactionAdapter.submitList(filteredTransactions)
        updateEmptyState()
    }

    private fun updateEmptyState() {
        if (filteredTransactions.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    override fun onStart() {
        super.onStart()
        registerNewTransactionReceiver()
    }

    override fun onStop() {
        super.onStop()
        unregisterNewTransactionReceiver()
    }

    private fun registerNewTransactionReceiver() {
        if (newTransactionReceiver != null) return
        newTransactionReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != PaymentNotificationListener.ACTION_NEW_TRANSACTION) return
                val id = intent.getStringExtra("id") ?: System.currentTimeMillis().toString()
                val typeStr = intent.getStringExtra("type") ?: "expense"
                val type = if (typeStr == "income") TransactionType.INCOME else TransactionType.EXPENSE
                val amount = intent.getDoubleExtra("amount", 0.0)
                val category = intent.getStringExtra("category") ?: "支付"
                val date = intent.getStringExtra("date") ?: ""
                val note = intent.getStringExtra("note") ?: ""

                val t = Transaction(id, type, amount, category, date, note)
                transactions.add(0, t)
                applyFilter()
                saveTransactions()
                updateStatistics()
                updateEmptyState()
                Toast.makeText(this@MainActivity, "已自动识别并加入一笔记录", Toast.LENGTH_SHORT).show()
            }
        }
        val filter = IntentFilter(PaymentNotificationListener.ACTION_NEW_TRANSACTION)
        ContextCompat.registerReceiver(this, newTransactionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun unregisterNewTransactionReceiver() {
        newTransactionReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        newTransactionReceiver = null
    }

    private fun showDeleteConfirmation(transaction: Transaction) {
        MaterialAlertDialogBuilder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除这笔记录吗？")
            .setPositiveButton("删除") { _, _ ->
                val position = filteredTransactions.indexOf(transaction)
                if (position != -1) {
                    filteredTransactions.removeAt(position)
                    transactions.remove(transaction)
                    applyFilter()
                    saveTransactions()
                    updateStatistics()
                    updateEmptyState()
                    Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showExportDialog() {
        val exportData = dataManager?.exportTransactions()
        if (exportData == null) {
            Toast.makeText(this, "没有数据可导出", Toast.LENGTH_SHORT).show()
            return
        }
        
        MaterialAlertDialogBuilder(this)
            .setTitle("导出数据")
            .setMessage("已生成导出数据，请选择操作：")
            .setPositiveButton("复制到剪贴板") { _, _ ->
                copyToClipboard(exportData)
            }
            .setNegativeButton("分享") { _, _ ->
                shareData(exportData)
            }
            .setNeutralButton("取消", null)
            .show()
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("记账数据", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "已复制到剪贴板", Toast.LENGTH_SHORT).show()
    }

    private fun shareData(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "分享记账数据"))
    }

    private fun showClearDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("清空数据")
            .setMessage("确定要清空所有记账数据吗？此操作不可恢复！")
            .setPositiveButton("确定清空") { _, _ ->
                transactions.clear()
                applyFilter()
                saveTransactions()
                updateStatistics()
                updateEmptyState()
                Toast.makeText(this, "数据已清空", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateStatistics() {
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val balance = totalIncome - totalExpense

        tvTotalIncome.text = "¥${totalIncome.format(2)}"
        tvTotalExpense.text = "¥${totalExpense.format(2)}"
        tvBalance.text = "¥${balance.format(2)}"
        tvTransactionCount.text = "${filteredTransactions.size} 笔"
    }

    private fun addMockDataIfNeeded() {
        if (transactions.isEmpty()) {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val now = LocalDateTime.now()

            transactions.add(
                Transaction(
                    id = "1",
                    type = TransactionType.EXPENSE,
                    amount = 35.50,
                    category = "餐饮",
                    date = now.format(formatter),
                    note = "午餐"
                )
            )

            transactions.add(
                Transaction(
                    id = "2",
                    type = TransactionType.EXPENSE,
                    amount = 12.00,
                    category = "交通",
                    date = now.minusHours(1).format(formatter),
                    note = "地铁"
                )
            )

            transactions.add(
                Transaction(
                    id = "3",
                    type = TransactionType.INCOME,
                    amount = 5000.00,
                    category = "工资",
                    date = now.minusDays(1).format(formatter),
                    note = "月薪"
                )
            )

            saveTransactions()
            applyFilter()
        }
    }

    override fun onResume() {
        super.onResume()
        updateUIForSimpleMode()
    }

    private fun updateUIForSimpleMode() {
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        val isSimpleMode = prefs.getBoolean("simple_mode", false)
        
        fabSmart.visibility = if (isSimpleMode) View.GONE else View.VISIBLE
    }

    private fun Double.format(decimals: Int): String {
        return String.format("%.${decimals}f", this)
    }
}
