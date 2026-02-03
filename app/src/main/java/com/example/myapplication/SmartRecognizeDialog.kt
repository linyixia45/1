package com.example.myapplication

import android.app.Dialog
import android.content.Context
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object SmartRecognizeDialog {

    private const val REQUEST_IMAGE_CAPTURE = 1
    private const val REQUEST_IMAGE_PICK = 2

    private var lastResult: PaymentParser.Result? = null

    fun show(context: Context, onSuccess: (Transaction) -> Unit) {
        val dialog = Dialog(context, android.R.style.Theme_Material_Light_Dialog_NoActionBar_MinWidth)
        dialog.setContentView(R.layout.dialog_smart_recognize)
        dialog.window?.setLayout(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        val etInput = dialog.findViewById<EditText>(R.id.etInput)
        val cardResult = dialog.findViewById<MaterialCardView>(R.id.cardResult)
        val tvType = dialog.findViewById<TextView>(R.id.tvType)
        val tvAmount = dialog.findViewById<TextView>(R.id.tvAmount)
        val tvCategory = dialog.findViewById<TextView>(R.id.tvCategory)
        val tvNote = dialog.findViewById<TextView>(R.id.tvNote)
        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)
        val btnRecognize = dialog.findViewById<Button>(R.id.btnRecognize)
        val btnSave = dialog.findViewById<Button>(R.id.btnSave)
        val btnImage = dialog.findViewById<Button>(R.id.btnImage)

        btnRecognize?.setOnClickListener {
            val input = etInput?.text?.toString()?.trim()
            if (input.isNullOrEmpty()) {
                Toast.makeText(context, "请输入订单信息", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val result = PaymentParser.parseFromText(input)
            if (result == null) {
                Toast.makeText(context, "无法识别，请检查输入格式", Toast.LENGTH_SHORT).show()
                cardResult?.visibility = View.GONE
                btnSave?.visibility = View.GONE
                btnRecognize?.visibility = View.VISIBLE
                return@setOnClickListener
            }

            lastResult = result
            showResult(context, cardResult, tvType, tvAmount, tvCategory, tvNote, btnRecognize, btnSave, result)
        }

        btnImage?.setOnClickListener {
            // 显示图片选择选项
            val options = arrayOf("拍照", "从相册选择", "取消")
            val builder = android.app.AlertDialog.Builder(context)
            builder.setTitle("选择图片来源")
            builder.setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        // 拍照
                        val takePictureIntent = android.content.Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                        if (takePictureIntent.resolveActivity(context.packageManager) != null) {
                            (context as? android.app.Activity)?.startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
                        }
                    }
                    1 -> {
                        // 从相册选择
                        val pickImageIntent = android.content.Intent(android.content.Intent.ACTION_PICK)
                        pickImageIntent.type = "image/*"
                        if (pickImageIntent.resolveActivity(context.packageManager) != null) {
                            (context as? android.app.Activity)?.startActivityForResult(pickImageIntent, REQUEST_IMAGE_PICK)
                        }
                    }
                }
            }
            builder.show()
        }

        btnSave?.setOnClickListener {
            val result = lastResult
            if (result == null) {
                Toast.makeText(context, "请先识别", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val transaction = Transaction(
                id = "smart_${System.currentTimeMillis()}",
                type = result.type,
                amount = result.amount,
                category = result.category,
                date = LocalDateTime.now().format(formatter),
                note = result.note
            )

            onSuccess(transaction)
            dialog.dismiss()
            lastResult = null
        }

        btnCancel?.setOnClickListener {
            dialog.dismiss()
            lastResult = null
        }

        dialog.show()
    }

    // 处理图片识别结果
    fun handleImageResult(context: Context, data: android.content.Intent?, onSuccess: (Transaction) -> Unit) {
        val bitmap = when {
            data?.extras?.get("data") is android.graphics.Bitmap -> {
                data.extras?.get("data") as android.graphics.Bitmap
            }
            data?.data != null -> {
                try {
                    android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, data.data)
                } catch (e: Exception) {
                    Toast.makeText(context, "图片加载失败", Toast.LENGTH_SHORT).show()
                    return
                }
            }
            else -> {
                Toast.makeText(context, "未获取到图片", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // 使用Firebase ML Kit识别图片中的文本
        val textRecognitionUtil = com.example.myapplication.util.TextRecognitionUtil(context)
        textRecognitionUtil.recognizeTextFromBitmap(bitmap) {
            it.onSuccess {
                val recognizedText = it
                if (recognizedText.isNotEmpty()) {
                    // 解析识别到的文本
                    val billInfo = textRecognitionUtil.parseBillText(recognizedText)
                    if (billInfo.amount != null) {
                        // 转换为PaymentParser.Result
                        val result = PaymentParser.Result(
                            type = com.example.myapplication.TransactionType.EXPENSE,
                            amount = billInfo.amount,
                            category = billInfo.category ?: "其他支出",
                            note = billInfo.merchant ?: "图片识别",
                            merchant = billInfo.merchant
                        )
                        lastResult = result
                        
                        // 显示识别结果
                        val dialog = Dialog(context, android.R.style.Theme_Material_Light_Dialog_NoActionBar_MinWidth)
                        dialog.setContentView(R.layout.dialog_smart_recognize)
                        dialog.window?.setLayout(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )

                        val cardResult = dialog.findViewById<MaterialCardView>(R.id.cardResult)
                        val tvType = dialog.findViewById<TextView>(R.id.tvType)
                        val tvAmount = dialog.findViewById<TextView>(R.id.tvAmount)
                        val tvCategory = dialog.findViewById<TextView>(R.id.tvCategory)
                        val tvNote = dialog.findViewById<TextView>(R.id.tvNote)
                        val btnRecognize = dialog.findViewById<Button>(R.id.btnRecognize)
                        val btnSave = dialog.findViewById<Button>(R.id.btnSave)
                        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)

                        showResult(context, cardResult, tvType, tvAmount, tvCategory, tvNote, btnRecognize, btnSave, result)

                        btnSave?.setOnClickListener {
                            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                            val transaction = Transaction(
                                id = "smart_${System.currentTimeMillis()}",
                                type = result.type,
                                amount = result.amount,
                                category = result.category,
                                date = LocalDateTime.now().format(formatter),
                                note = result.note
                            )

                            onSuccess(transaction)
                            dialog.dismiss()
                            lastResult = null
                        }

                        btnCancel?.setOnClickListener {
                            dialog.dismiss()
                            lastResult = null
                        }

                        dialog.show()
                    } else {
                        Toast.makeText(context, "未能从图片中识别出金额", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "未能从图片中识别出文本", Toast.LENGTH_SHORT).show()
                }
            }
            it.onFailure {
                Toast.makeText(context, "图片识别失败: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showResult(
        context: Context,
        cardResult: MaterialCardView?,
        tvType: TextView?,
        tvAmount: TextView?,
        tvCategory: TextView?,
        tvNote: TextView?,
        btnRecognize: Button?,
        btnSave: Button?,
        result: PaymentParser.Result
    ) {
        // 显示识别结果
        cardResult?.visibility = View.VISIBLE
        
        tvType?.text = when (result.type) {
            com.example.myapplication.TransactionType.INCOME -> "收入"
            com.example.myapplication.TransactionType.EXPENSE -> "支出"
        }
        tvType?.setTextColor(ContextCompat.getColor(context, 
            when (result.type) {
                com.example.myapplication.TransactionType.INCOME -> R.color.income
                com.example.myapplication.TransactionType.EXPENSE -> R.color.expense
            }
        ))
        
        tvAmount?.text = "¥${result.amount}"
        tvCategory?.text = result.category
        tvNote?.text = result.note

        // 切换按钮
        btnRecognize?.visibility = View.GONE
        btnSave?.visibility = View.VISIBLE
    }
}
