package com.example.myapplication.rule

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Paths

/**
 * 规则管理器
 * 参考李跳跳模式
 */
class RuleManager(private val context: Context) {

    companion object {
        private const val TAG = "RuleManager"
        private const val RULES_DIR = "ad_skip_rules"
        private const val DEFAULT_RULES_FILE = "default_rules.json"
    }

    private val rules = mutableListOf<AdSkipRule>()

    /**
     * 初始化规则
     */
    fun initialize() {
        // 加载默认规则
        loadDefaultRules()
        // 尝试加载自定义规则
        loadCustomRules()
        Log.d(TAG, "规则初始化完成，共加载 ${rules.size} 条规则")
    }

    /**
     * 加载默认规则
     */
    private fun loadDefaultRules() {
        val defaultRules = listOf(
            // 通用规则
            AdSkipRule(
                packageName = "*",
                name = "通用跳过按钮",
                skipKeywords = listOf("跳过", "Skip", "关闭", "Close", "X"),
                viewIds = listOf(
                    "skip", "skip_button", "skip_ad", "close", "close_button",
                    "tv_skip", "btn_skip", "iv_close", "img_close"
                ),
                position = PositionRule(
                    region = "top_right",
                    xRatio = 0.75f,
                    yRatio = 0.15f
                ),
                size = SizeRule(
                    minWidth = 80,
                    maxWidth = 400,
                    minHeight = 40,
                    maxHeight = 200
                )
            ),
            // 抖音规则
            AdSkipRule(
                packageName = "com.ss.android.ugc.aweme",
                name = "抖音跳过",
                skipKeywords = listOf("跳过", "Skip"),
                viewIds = listOf("skip_ad", "skip", "close"),
                position = PositionRule(
                    region = "top_right",
                    xRatio = 0.8f,
                    yRatio = 0.1f
                ),
                size = SizeRule(
                    minWidth = 100,
                    maxWidth = 200,
                    minHeight = 50,
                    maxHeight = 100
                )
            ),
            // 微信规则
            AdSkipRule(
                packageName = "com.tencent.mm",
                name = "微信跳过",
                skipKeywords = listOf("跳过", "Skip", "我知道了"),
                viewIds = listOf(),
                position = PositionRule(
                    region = "top_right",
                    xRatio = 0.85f,
                    yRatio = 0.15f
                ),
                size = SizeRule(
                    minWidth = 60,
                    maxWidth = 150,
                    minHeight = 40,
                    maxHeight = 80
                )
            ),
            // 淘宝规则
            AdSkipRule(
                packageName = "com.taobao.taobao",
                name = "淘宝跳过",
                skipKeywords = listOf("跳过", "Skip"),
                viewIds = listOf("skip_ad", "skip"),
                position = PositionRule(
                    region = "top_right",
                    xRatio = 0.8f,
                    yRatio = 0.1f
                ),
                size = SizeRule(
                    minWidth = 80,
                    maxWidth = 180,
                    minHeight = 40,
                    maxHeight = 80
                )
            )
        )
        rules.addAll(defaultRules)
    }

    /**
     * 加载自定义规则
     */
    private fun loadCustomRules() {
        try {
            val rulesDir = File(context.filesDir, RULES_DIR)
            if (!rulesDir.exists()) {
                rulesDir.mkdirs()
            }

            val rulesFile = File(rulesDir, DEFAULT_RULES_FILE)
            if (rulesFile.exists()) {
                // 这里可以实现从JSON文件加载规则
                // 暂时跳过
            }
        } catch (e: Exception) {
            Log.e(TAG, "加载自定义规则失败", e)
        }
    }

    /**
     * 获取匹配的规则
     */
    fun getMatchingRules(packageName: String): List<AdSkipRule> {
        val matchingRules = mutableListOf<AdSkipRule>()
        
        // 先匹配精确包名
        matchingRules.addAll(rules.filter { 
            it.enabled && it.packageName == packageName 
        })
        
        // 再匹配通用规则
        matchingRules.addAll(rules.filter { 
            it.enabled && it.packageName == "*" 
        })
        
        return matchingRules
    }

    /**
     * 获取所有规则
     */
    fun getAllRules(): List<AdSkipRule> {
        return rules
    }

    /**
     * 添加规则
     */
    fun addRule(rule: AdSkipRule) {
        rules.add(rule)
    }

    /**
     * 移除规则
     */
    fun removeRule(rule: AdSkipRule) {
        rules.remove(rule)
    }

    /**
     * 更新规则
     */
    fun updateRule(rule: AdSkipRule) {
        val index = rules.indexOfFirst { it.name == rule.name }
        if (index != -1) {
            rules[index] = rule
        }
    }

    /**
     * 保存规则
     */
    fun saveRules() {
        try {
            val rulesDir = File(context.filesDir, RULES_DIR)
            if (!rulesDir.exists()) {
                rulesDir.mkdirs()
            }

            val rulesFile = File(rulesDir, DEFAULT_RULES_FILE)
            // 这里可以实现将规则保存为JSON文件
            // 暂时跳过
        } catch (e: Exception) {
            Log.e(TAG, "保存规则失败", e)
        }
    }
}
