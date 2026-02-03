package com.example.myapplication

import android.app.Dialog
import android.content.Context
import android.widget.*
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object AddTransactionDialog {

    fun show(context: Context, onSuccess: (Transaction) -> Unit) {
        val dialog = Dialog(context, android.R.style.Theme_Material_Light_Dialog_NoActionBar_MinWidth)
        dialog.setContentView(R.layout.dialog_add_transaction)
        dialog.window?.setLayout(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        val rgType = dialog.findViewById<RadioGroup>(R.id.rgType)
        val etAmount = dialog.findViewById<EditText>(R.id.etAmount)
        val spinnerCategory = dialog.findViewById<AutoCompleteTextView>(R.id.spinnerCategory)
        val etNote = dialog.findViewById<EditText>(R.id.etNote)
        val btnSave = dialog.findViewById<Button>(R.id.btnSave)
        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)

        var selectedType: TransactionType = TransactionType.EXPENSE
        var selectedCategory = "餐饮"

        // 获取RadioButton的CardView容器
        val rbExpense = dialog.findViewById<RadioButton>(R.id.rbExpense)
        val rbIncome = dialog.findViewById<RadioButton>(R.id.rbIncome)
        val expenseCard = rbExpense?.parent as? MaterialCardView
        val incomeCard = rbIncome?.parent as? MaterialCardView

        // 类型选择
        rgType.setOnCheckedChangeListener { _, checkedId ->
            selectedType = when (checkedId) {
                R.id.rbExpense -> TransactionType.EXPENSE
                R.id.rbIncome -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
            
            // 更新卡片样式
            when (selectedType) {
                TransactionType.EXPENSE -> {
                    expenseCard?.apply {
                        strokeWidth = 4
                        strokeColor = ContextCompat.getColor(context, R.color.expense)
                        setCardBackgroundColor(ContextCompat.getColor(context, R.color.expense_light))
                    }
                    rbExpense?.setTextColor(ContextCompat.getColor(context, R.color.expense))
                    
                    incomeCard?.apply {
                        strokeWidth = 0
                        setCardBackgroundColor(ContextCompat.getColor(context, R.color.background))
                    }
                    rbIncome?.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                }
                TransactionType.INCOME -> {
                    incomeCard?.apply {
                        strokeWidth = 4
                        strokeColor = ContextCompat.getColor(context, R.color.income)
                        setCardBackgroundColor(ContextCompat.getColor(context, R.color.income_light))
                    }
                    rbIncome?.setTextColor(ContextCompat.getColor(context, R.color.income))
                    
                    expenseCard?.apply {
                        strokeWidth = 0
                        setCardBackgroundColor(ContextCompat.getColor(context, R.color.background))
                    }
                    rbExpense?.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                }
            }
            
            updateCategories(spinnerCategory, selectedType, context)
        }

        // 初始化分类
        updateCategories(spinnerCategory, selectedType, context)
        spinnerCategory.setOnItemClickListener { parent, _, position, _ ->
            selectedCategory = parent.getItemAtPosition(position).toString()
        }

        btnSave?.setOnClickListener {
            val amountStr = etAmount?.text?.toString()?.trim()
            if (amountStr.isNullOrEmpty()) {
                Toast.makeText(context, "请输入金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountStr.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(context, "请输入有效的金额", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val note = etNote?.text?.toString()?.trim() ?: ""
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

            val transaction = Transaction(
                id = "manual_${System.currentTimeMillis()}",
                type = selectedType,
                amount = amount,
                category = selectedCategory,
                date = LocalDateTime.now().format(formatter),
                note = note
            )

            onSuccess(transaction)
            dialog.dismiss()
        }

        btnCancel?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateCategories(spinner: AutoCompleteTextView, type: TransactionType, context: Context) {
        val categories = when (type) {
            TransactionType.INCOME -> listOf("工资", "奖金", "投资", "兼职", "红包", "其他")
            TransactionType.EXPENSE -> listOf("餐饮", "交通", "购物", "娱乐", "医疗", "住房", "教育", "通讯", "其他")
        }

        val adapter = ArrayAdapter(
            context,
            android.R.layout.simple_dropdown_item_1line,
            categories
        )
        spinner.setAdapter(adapter)
        spinner.setText(categories[0], false)
    }
}
