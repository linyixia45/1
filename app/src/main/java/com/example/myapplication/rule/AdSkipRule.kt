package com.example.myapplication.rule

import android.graphics.Rect

/**
 * 广告跳过规则
 * 参考李跳跳模式
 */
data class AdSkipRule(
    val id: String = "",              // 规则唯一ID
    val packageName: String,          // 应用包名
    val activityName: String = "",    // Activity名称
    val name: String = "",            // 规则名称
    val keywords: List<String> = emptyList(), // 关键字
    val skipKeywords: List<String> = emptyList(), // 跳过关键词（旧字段兼容）
    val viewIds: List<String> = emptyList(),      // 跳过按钮ID
    val bounds: Rect? = null,         // 具体位置区域
    val position: PositionRule? = null, // 相对位置规则
    val size: SizeRule? = null,       // 尺寸规则
    val minDuration: Long = 0,        // 最小显示时间
    val maxDuration: Long = 5000,     // 最大显示时间（如仅限前5秒）
    val enabled: Boolean = true       // 是否启用
)

/**
 * 位置规则
 */
data class PositionRule(
    val region: String,               // 区域：top_right, right_middle, bottom_right等
    val xRatio: Float,                // X轴比例 (0-1)
    val yRatio: Float,                // Y轴比例 (0-1)
    val tolerance: Float = 0.1f       // 容差
)

/**
 * 尺寸规则
 */
data class SizeRule(
    val minWidth: Int,                // 最小宽度
    val maxWidth: Int,                // 最大宽度
    val minHeight: Int,               // 最小高度
    val maxHeight: Int                // 最大高度
)

/**
 * 规则匹配结果
 */
data class RuleMatchResult(
    val rule: AdSkipRule,             // 匹配的规则
    val score: Float,                 // 匹配得分
    val bounds: Rect? = null          // 匹配的按钮位置
)