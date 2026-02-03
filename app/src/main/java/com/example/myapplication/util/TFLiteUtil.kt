package com.example.myapplication.util

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.common.TensorProcessor
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.label.TensorLabel
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import org.tensorflow.lite.DataType
import java.io.IOException
import java.nio.MappedByteBuffer

class TFLiteUtil(private val context: Context) {

    companion object {
        private const val TAG = "TFLiteUtil"
        private const val MODEL_PATH = "model.tflite"
        private const val LABEL_PATH = "labels.txt"
    }

    private var interpreter: Interpreter? = null
    private var labels: List<String>? = null

    /**
     * 初始化TensorFlow Lite模型
     */
    fun initialize(): Boolean {
        return try {
            val model = loadModelFile()
            interpreter = Interpreter(model)
            labels = FileUtil.loadLabels(context, LABEL_PATH)
            Log.d(TAG, "TFLite model initialized successfully with ${labels?.size} labels")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TFLite model", e)
            false
        }
    }

    /**
     * 加载模型文件
     */
    private fun loadModelFile(): MappedByteBuffer {
        return FileUtil.loadMappedFile(context, MODEL_PATH)
    }

    /**
     * 分析消费习惯
     */
    fun analyzeSpendingHabits(transactions: List<TransactionData>): SpendingAnalysisResult {
        if (interpreter == null || labels == null) {
            Log.e(TAG, "TFLite model not initialized")
            return SpendingAnalysisResult(emptyMap(), "未知", emptyList())
        }

        try {
            // 准备输入数据
            val inputBuffer = prepareInputData(transactions)
            
            // 准备输出缓冲区
            val labelsList = labels ?: emptyList()
            val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, labelsList.size), DataType.FLOAT32)
            
            // 运行模型
            interpreter?.run(inputBuffer.buffer, outputBuffer.buffer)
            
            // 处理输出
            val tensorProcessor = TensorProcessor.Builder()
                .add(NormalizeOp(0f, 1f))
                .build()
            
            val labeledResults = TensorLabel(labelsList, tensorProcessor.process(outputBuffer))
            val probabilityMap = labeledResults.mapWithFloatValue
            
            // 获取最高概率的类别
            val dominantCategory = probabilityMap.maxByOrNull { it.value }?.key ?: "未知"
            
            // 生成消费建议
            val suggestions = generateSuggestions(dominantCategory, transactions)
            
            return SpendingAnalysisResult(probabilityMap, dominantCategory, suggestions)
        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing spending habits", e)
            return SpendingAnalysisResult(emptyMap(), "未知", emptyList())
        }
    }

    /**
     * 准备输入数据
     */
    private fun prepareInputData(transactions: List<TransactionData>): TensorBuffer {
        // 这里需要根据你的模型输入要求来准备数据
        // 示例：使用最近30天的消费数据，按类别统计
        val inputSize = 10 // 假设模型输入大小为10
        val inputData = FloatArray(inputSize) { 0f }
        
        // 统计各类别的消费金额
        val categoryMap = mutableMapOf<String, Double>()
        transactions.forEach { transaction ->
            val currentAmount = categoryMap.getOrDefault(transaction.category, 0.0)
            categoryMap[transaction.category] = currentAmount + transaction.amount
        }
        
        // 将类别映射到输入数组
        val categoryIndexMap = mapOf(
            "餐饮" to 0,
            "交通" to 1,
            "购物" to 2,
            "娱乐" to 3,
            "医疗" to 4,
            "教育" to 5,
            "居住" to 6,
            "通讯" to 7,
            "生活" to 8,
            "其他" to 9
        )
        
        categoryMap.forEach { (category, amount) ->
            val index = categoryIndexMap[category]
            if (index != null && index < inputSize) {
                inputData[index] = amount.toFloat()
            }
        }
        
        return TensorBuffer.createFixedSize(intArrayOf(1, inputSize), DataType.FLOAT32).apply {
            loadArray(inputData)
        }
    }

    /**
     * 生成消费建议
     */
    private fun generateSuggestions(dominantCategory: String, transactions: List<TransactionData>): List<String> {
        val suggestions = mutableListOf<String>()
        
        // 根据主要消费类别生成建议
        when (dominantCategory) {
            "餐饮" -> {
                suggestions.add("您在餐饮上的消费占比较高，建议适当控制外出就餐频率")
                suggestions.add("可以考虑自己做饭，既健康又省钱")
            }
            "交通" -> {
                suggestions.add("您在交通上的消费较多，建议考虑公共交通或拼车")
                suggestions.add("如果距离不远，可以尝试步行或骑行，既环保又健康")
            }
            "购物" -> {
                suggestions.add("您在购物上的消费占比较高，建议理性消费，避免冲动购物")
                suggestions.add("可以设置购物预算，每月定期检查消费情况")
            }
            "娱乐" -> {
                suggestions.add("您在娱乐上的消费较多，建议寻找一些免费或低成本的娱乐活动")
                suggestions.add("可以尝试利用会员权益或促销活动节省开支")
            }
            else -> {
                suggestions.add("建议保持当前的消费习惯，继续合理规划支出")
                suggestions.add("定期检查消费情况，及时调整不合理的支出")
            }
        }
        
        // 通用建议
        suggestions.add("建议每月设置固定的储蓄目标，培养良好的理财习惯")
        suggestions.add("可以使用记账应用定期分析消费模式，发现优化空间")
        
        return suggestions
    }

    /**
     * 关闭资源
     */
    fun close() {
        interpreter?.close()
        interpreter = null
    }

    /**
     * 交易数据类
     */
    data class TransactionData(
        val amount: Double,
        val category: String,
        val date: String
    )

    /**
     * 消费分析结果
     */
    data class SpendingAnalysisResult(
        val categoryProbabilities: Map<String, Float>,
        val dominantCategory: String,
        val suggestions: List<String>
    )
}
