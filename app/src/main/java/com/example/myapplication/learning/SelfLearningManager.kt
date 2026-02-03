package com.example.myapplication.learning

import android.content.Context
import android.graphics.Rect
import android.util.Log
import com.example.myapplication.rule.AdSkipRule
import com.google.gson.Gson
import java.io.File

/**
 * 自学习管理器
 * 负责收集用户反馈，生成新的跳过规则
 */
class SelfLearningManager(private val context: Context) {

    companion object {
        private const val TAG = "SelfLearningManager"
        private const val RULES_FILE_NAME = "user_learning_rules.json"
    }

    private val gson = Gson()
    private val learnedRules = mutableMapOf<String, MutableList<AdSkipRule>>()

    init {
        loadRules()
    }

    /**
     * 记录用户点击位置，学习规则
     */
    fun learnFromUserClick(
        packageName: String, 
        activityName: String, 
        clickX: Int, 
        clickY: Int, 
        screenWidth: Int, 
        screenHeight: Int,
        viewId: String? = null
    ) {
        Log.d(TAG, "学习用户点击: pkg=$packageName, act=$activityName, x=$clickX, y=$clickY, id=$viewId")

        // 简单的规则生成逻辑：基于位置的规则
        // 假设点击区域是一个以点击点为中心的小矩形
        val regionSize = 100 // 100x100的区域
        val bounds = Rect(
            clickX - regionSize / 2,
            clickY - regionSize / 2,
            clickX + regionSize / 2,
            clickY + regionSize / 2
        )

        // 生成规则ID
        val ruleId = "learned_${packageName}_${System.currentTimeMillis()}"

        // 创建新规则
        val newRule = AdSkipRule(
            id = ruleId,
            packageName = packageName,
            activityName = activityName,
            keywords = emptyList(), 
            bounds = bounds,
            viewIds = if (viewId != null) listOf(viewId) else emptyList(), // 如果有ID，优先记录ID
            minDuration = 0,
            maxDuration = 10000 // 延长到10秒，有些广告比较长
        )

        // 保存规则
        addRule(packageName, newRule)
        saveRules()
        
        Log.d(TAG, "已学习并保存新规则: $ruleId")
    }

    /**
     * 获取针对该应用的学习规则
     */
    fun getRules(packageName: String): List<AdSkipRule> {
        return learnedRules[packageName] ?: emptyList()
    }

    private fun addRule(packageName: String, rule: AdSkipRule) {
        if (!learnedRules.containsKey(packageName)) {
            learnedRules[packageName] = mutableListOf()
        }
        learnedRules[packageName]?.add(rule)
    }

    private fun loadRules() {
        try {
            val file = File(context.filesDir, RULES_FILE_NAME)
            if (file.exists()) {
                val json = file.readText()
                if (json.isNotEmpty()) {
                    val type = object : com.google.gson.reflect.TypeToken<Map<String, List<AdSkipRule>>>() {}.type
                    val loaded: Map<String, List<AdSkipRule>>? = gson.fromJson(json, type)
                    
                    if (loaded != null) {
                        learnedRules.clear()
                        // Convert List to MutableList
                        loaded.forEach { (pkg, rules) ->
                            learnedRules[pkg] = rules.toMutableList()
                        }
                        Log.d(TAG, "加载了 ${learnedRules.size} 个应用的自定义规则")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "加载规则失败", e)
        }
    }

    private fun saveRules() {
        try {
            val json = gson.toJson(learnedRules)
            val file = File(context.filesDir, RULES_FILE_NAME)
            file.writeText(json)
        } catch (e: Exception) {
            Log.e(TAG, "保存规则失败", e)
        }
    }
}
