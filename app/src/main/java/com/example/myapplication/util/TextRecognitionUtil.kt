package com.example.myapplication.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.ml.vision.FirebaseVision
import com.google.firebase.ml.vision.common.FirebaseVisionImage
import com.google.firebase.ml.vision.text.FirebaseVisionText
import com.google.firebase.ml.vision.text.FirebaseVisionTextRecognizer
import java.io.IOException

class TextRecognitionUtil(private val context: Context) {

    companion object {
        private const val TAG = "TextRecognitionUtil"
    }

    private val textRecognizer: FirebaseVisionTextRecognizer by lazy {
        FirebaseVision.getInstance().onDeviceTextRecognizer
    }

    /**
     * 从图片URI识别文本
     */
    fun recognizeTextFromUri(uri: Uri, callback: (result: Result<String>) -> Unit) {
        try {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(context.contentResolver, uri)
                )
            } else {
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            recognizeTextFromBitmap(bitmap, callback)
        } catch (e: IOException) {
            Log.e(TAG, "Failed to load image", e)
            callback(Result.failure(e))
        }
    }

    /**
     * 从Bitmap识别文本
     */
    fun recognizeTextFromBitmap(bitmap: Bitmap, callback: (result: Result<String>) -> Unit) {
        try {
            val image = FirebaseVisionImage.fromBitmap(bitmap)
            val resultTask = textRecognizer.processImage(image)
            
            resultTask.addOnSuccessListener {
                val recognizedText = it.text
                Log.d(TAG, "Text recognition successful: $recognizedText")
                callback(Result.success(recognizedText))
            }.addOnFailureListener {
                Log.e(TAG, "Text recognition failed", it)
                callback(Result.failure(it))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during text recognition", e)
            callback(Result.failure(e))
        }
    }

    /**
     * 解析账单文本，提取交易信息
     */
    fun parseBillText(text: String): BillInfo {
        val lines = text.lines().filter { it.isNotEmpty() }
        var amount: Double? = null
        var merchant: String? = null
        var date: String? = null
        var time: String? = null
        var category: String? = null

        // 提取金额
        amount = extractAmount(text)

        // 提取商户
        merchant = extractMerchant(lines)

        // 提取日期和时间
        val dateTime = extractDateTime(text)
        date = dateTime.first
        time = dateTime.second

        // 提取类别
        category = extractCategory(text, merchant)

        return BillInfo(amount, merchant, date, time, category, text)
    }

    /**
     * 提取金额
     */
    private fun extractAmount(text: String): Double? {
        val amountPatterns = listOf(
            Regex("[¥￥]\\s*([0-9]+(?:\\.[0-9]{1,2})?)"),
            Regex("([0-9]+(?:\\.[0-9]{1,2})?)\\s*元"),
            Regex("金额\\s*[:：]\\s*([0-9]+(?:\\.[0-9]{1,2})?)"),
            Regex("交易金额\\s*[:：]\\s*([0-9]+(?:\\.[0-9]{1,2})?)"),
            Regex("支付金额\\s*[:：]\\s*([0-9]+(?:\\.[0-9]{1,2})?)"),
            Regex("消费金额\\s*[:：]\\s*([0-9]+(?:\\.[0-9]{1,2})?)"),
            Regex("¥\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            Regex("([0-9,]+(?:\\.[0-9]{1,2})?)\\s*元")
        )

        for (pattern in amountPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val amountStr = match.groupValues[1].replace(",", "")
                return amountStr.toDoubleOrNull()
            }
        }
        return null
    }

    /**
     * 提取商户
     */
    private fun extractMerchant(lines: List<String>): String? {
        val merchantKeywords = listOf(
            "商户", "商家", "收款方", "付款方", "商户名称", "商家名称",
            "收款单位", "付款单位", "公司", "店铺", "餐厅", "超市"
        )

        for (i in lines.indices) {
            val line = lines[i]
            for (keyword in merchantKeywords) {
                if (line.contains(keyword)) {
                    val idx = line.indexOf(keyword)
                    if (idx >= 0) {
                        val after = line.substring(idx + keyword.length).trim()
                        if (after.isNotEmpty() && !after.matches(Regex("[¥￥]?\\s*[0-9]+(?:\\.[0-9]{1,2})?"))) {
                            return after
                        }
                    }
                    // 查看下一行
                    if (i + 1 < lines.size) {
                        val nextLine = lines[i + 1]
                        if (nextLine.isNotEmpty() && !nextLine.matches(Regex("[¥￥]?\\s*[0-9]+(?:\\.[0-9]{1,2})?"))) {
                            return nextLine
                        }
                    }
                }
            }
        }

        // 尝试从所有行中找可能的商户名
        for (line in lines) {
            if (line.length > 2 && line.length < 20 && 
                !line.contains("¥") && !line.contains("￥") && 
                !line.contains("元") && !line.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
                !line.matches(Regex("\\d{2}:\\d{2}(:\\d{2})?"))
            ) {
                return line
            }
        }

        return null
    }

    /**
     * 提取日期和时间
     */
    private fun extractDateTime(text: String): Pair<String?, String?> {
        var date: String? = null
        var time: String? = null

        // 提取日期
        val datePatterns = listOf(
            Regex("(\\d{4}-\\d{2}-\\d{2})"),
            Regex("(\\d{2}/\\d{2}/\\d{4})"),
            Regex("(\\d{4}/\\d{2}/\\d{2})"),
            Regex("(\\d{2}-\\d{2}-\\d{4})"),
            Regex("日期\\s*[:：]\\s*(\\d{4}-\\d{2}-\\d{2})"),
            Regex("日期\\s*[:：]\\s*(\\d{2}/\\d{2}/\\d{4})"),
            Regex("日期\\s*[:：]\\s*(\\d{4}/\\d{2}/\\d{2})"),
            Regex("日期\\s*[:：]\\s*(\\d{2}-\\d{2}-\\d{4})"
        ))

        for (pattern in datePatterns) {
            val match = pattern.find(text)
            if (match != null) {
                date = match.groupValues[1]
                break
            }
        }

        // 提取时间
        val timePatterns = listOf(
            Regex("(\\d{2}:\\d{2}:\\d{2})"),
            Regex("(\\d{2}:\\d{2})"),
            Regex("时间\\s*[:：]\\s*(\\d{2}:\\d{2}:\\d{2})"),
            Regex("时间\\s*[:：]\\s*(\\d{2}:\\d{2})"),
            Regex("(\\d{2}:\\d{2}:\\d{2})"),
            Regex("(\\d{2}:\\d{2})"
        ))

        for (pattern in timePatterns) {
            val match = pattern.find(text)
            if (match != null) {
                time = match.groupValues[1]
                break
            }
        }

        return Pair(date, time)
    }

    /**
     * 提取类别
     */
    private fun extractCategory(text: String, merchant: String?): String {
        val categoryKeywords = mapOf(
            "餐饮" to listOf("餐", "饭", "吃", "餐厅", "饭店", "食堂", "小吃", "美食", "饮食", "食品"),
            "交通" to listOf("地铁", "公交", "出租车", "打车", "滴滴", "交通", "运输", "出行"),
            "购物" to listOf("超市", "商店", "购物", "商场", "百货", "零售", "服饰", "服装"),
            "娱乐" to listOf("电影", "游戏", "娱乐", "休闲", "旅游", "度假", "景点", "景区"),
            "医疗" to listOf("医院", "医疗", "药店", "药品", "诊所", "卫生"),
            "教育" to listOf("教育", "培训", "学习", "学校", "学院", "大学", "课程"),
            "居住" to listOf("房租", "水电", "物业", "居住", "住房", "住宿"),
            "通讯" to listOf("话费", "流量", "通讯", "移动", "联通", "电信"),
            "生活" to listOf("生活", "日常", "日用", "家居", "家庭"),
            "其他" to listOf()
        )

        // 从文本中提取类别
        for ((category, keywords) in categoryKeywords) {
            for (keyword in keywords) {
                if (text.contains(keyword)) {
                    return category
                }
            }
        }

        // 从商户名中提取类别
        merchant?.let {
            for ((category, keywords) in categoryKeywords) {
                for (keyword in keywords) {
                    if (it.contains(keyword)) {
                        return category
                    }
                }
            }
        }

        return "其他"
    }

    /**
     * 账单信息数据类
     */
    data class BillInfo(
        val amount: Double?,
        val merchant: String?,
        val date: String?,
        val time: String?,
        val category: String?,
        val rawText: String
    )
}
