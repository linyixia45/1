package com.example.myapplication

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object SmartImportDialog {

    fun show(context: Context, onSuccess: (List<Transaction>) -> Unit) {
        val dialog = Dialog(context)
        dialog.setContentView(R.layout.dialog_smart_import)
        dialog.window?.setLayout(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.MATCH_PARENT
        )

        val etInput = dialog.findViewById<EditText>(R.id.etInput)
        val btnRecognize = dialog.findViewById<Button>(R.id.btnRecognize)
        val rvResults = dialog.findViewById<RecyclerView>(R.id.rvResults)
        val tvStatus = dialog.findViewById<TextView>(R.id.tvStatus)
        val btnAdd = dialog.findViewById<Button>(R.id.btnAdd)
        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)
        val progressBar = dialog.findViewById<ProgressBar>(R.id.progressBar)

        val recognizedItems = mutableListOf<RecognizedItem>()
        val adapter = RecognizedItemAdapter(recognizedItems)
        rvResults.adapter = adapter
        rvResults.layoutManager = LinearLayoutManager(context)

        etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                recognizedItems.clear()
                adapter.notifyDataSetChanged()
                tvStatus.text = ""
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnRecognize.setOnClickListener {
            val inputText = etInput.text.toString().trim()
            if (inputText.isEmpty()) {
                Toast.makeText(context, "请输入订单文本", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            progressBar.visibility = View.VISIBLE
            tvStatus.text = "识别中..."

            // 模拟异步识别
            Thread {
                Thread.sleep(500)
                val recognizer = OrderRecognizer()
                val results = recognizer.extractOrdersFromText(inputText)

                (context as? android.app.Activity)?.runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (results.isEmpty()) {
                        // 尝试识别整个文本作为一个订单
                        val singleResult = recognizer.recognizeOrder(inputText)
                        if (singleResult != null) {
                            recognizedItems.add(RecognizedItem(singleResult, true))
                        } else {
                            tvStatus.text = "未能识别出有效的订单信息"
                            return@runOnUiThread
                        }
                    } else {
                        recognizedItems.addAll(results.map { RecognizedItem(it, true) })
                    }

                    adapter.notifyDataSetChanged()
                    tvStatus.text = "成功识别 ${recognizedItems.size} 笔订单"
                }
            }.start()
        }

        btnAdd.setOnClickListener {
            val selectedItems = recognizedItems.filter { it.selected }
            if (selectedItems.isEmpty()) {
                Toast.makeText(context, "请至少选择一笔订单", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val transactions = selectedItems.mapIndexed {
                index, item ->
                Transaction(
                    id = "smart_${System.currentTimeMillis()}_$index",
                    type = item.order.type,
                    amount = item.order.amount,
                    category = item.order.category,
                    date = item.order.date ?: LocalDateTime.now().format(formatter),
                    note = item.order.note ?: item.order.merchant?.let { "来自$it" } ?: "智能识别"
                )
            }

            onSuccess(transactions)
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private data class RecognizedItem(val order: RecognizedOrder, var selected: Boolean)

    private class RecognizedItemAdapter(private val items: List<RecognizedItem>) :
        RecyclerView.Adapter<RecognizedItemAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvType: TextView = itemView.findViewById(R.id.tvType)
            val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
            val tvMerchant: TextView = itemView.findViewById(R.id.tvMerchant)
            val tvNote: TextView = itemView.findViewById(R.id.tvNote)
            val tvConfidence: TextView = itemView.findViewById(R.id.tvConfidence)
            val cbSelect: CheckBox = itemView.findViewById(R.id.cbSelect)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = View.inflate(parent.context, R.layout.item_recognized_order, null)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            val order = item.order

            holder.tvType.text = when (order.type) {
                TransactionType.INCOME -> "收入"
                TransactionType.EXPENSE -> "支出"
            }

            holder.tvAmount.text = when (order.type) {
                TransactionType.INCOME -> "+¥${order.amount.format(2)}"
                TransactionType.EXPENSE -> "-¥${order.amount.format(2)}"
            }

            holder.tvAmount.setTextColor(
                when (order.type) {
                    TransactionType.INCOME -> holder.itemView.context.getColor(R.color.green_500)
                    TransactionType.EXPENSE -> holder.itemView.context.getColor(R.color.red_500)
                }
            )

            holder.tvCategory.text = "分类: ${order.category}"
            holder.tvMerchant.text = order.merchant?.let { "商家: $it" } ?: ""
            holder.tvNote.text = order.note?.let { "备注: $it" } ?: ""

            val confidenceColor = when {
                order.confidence >= 0.8 -> holder.itemView.context.getColor(R.color.green_500)
                order.confidence >= 0.6 -> holder.itemView.context.getColor(R.color.yellow_500)
                else -> holder.itemView.context.getColor(R.color.red_500)
            }
            holder.tvConfidence.text = "置信度: ${(order.confidence * 100).toInt()}%"
            holder.tvConfidence.setTextColor(confidenceColor)

            holder.cbSelect.isChecked = item.selected
            holder.cbSelect.setOnCheckedChangeListener { _, isChecked ->
                item.selected = isChecked
            }
        }

        override fun getItemCount(): Int = items.size
    }

    private fun Double.format(decimals: Int): String {
        return String.format("%.${decimals}f", this)
    }
}
