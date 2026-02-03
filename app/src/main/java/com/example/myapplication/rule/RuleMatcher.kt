package com.example.myapplication.rule

import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo

/**
 * 规则匹配器
 * 参考李跳跳模式
 */
class RuleMatcher(private val ruleManager: RuleManager) {

    companion object {
        private const val TAG = "RuleMatcher"
    }

    /**
     * 匹配跳过按钮
     */
    fun matchSkipButton(
        rootNode: AccessibilityNodeInfo,
        packageName: String,
        screenWidth: Int,
        screenHeight: Int
    ): RuleMatchResult? {
        val matchingRules = ruleManager.getMatchingRules(packageName)
        if (matchingRules.isEmpty()) {
            Log.d(TAG, "没有找到匹配的规则: $packageName")
            return null
        }

        val candidates = mutableListOf<RuleMatchResult>()

        // 遍历所有可点击节点
        val clickableNodes = getAllClickableNodes(rootNode)
        Log.d(TAG, "找到 ${clickableNodes.size} 个可点击节点")

        for (node in clickableNodes) {
            for (rule in matchingRules) {
                val result = matchNode(node, rule, screenWidth, screenHeight)
                if (result != null) {
                    candidates.add(result)
                }
            }
        }

        // 选择得分最高的匹配
        return candidates.maxByOrNull { it.score }
    }

    /**
     * 匹配单个节点
     */
    private fun matchNode(
        node: AccessibilityNodeInfo,
        rule: AdSkipRule,
        screenWidth: Int,
        screenHeight: Int
    ): RuleMatchResult? {
        var score = 0.0f

        // 1. 文本匹配
        val text = node.text?.toString() ?: ""
        if (text.isNotEmpty()) {
            for (keyword in rule.skipKeywords) {
                if (text.contains(keyword)) {
                    score += 0.5f
                    break
                }
            }
        }

        // 2. View ID匹配
        val viewId = node.viewIdResourceName
        if (viewId != null) {
            for (id in rule.viewIds) {
                if (viewId.contains(id)) {
                    score += 0.4f
                    break
                }
            }
        }

        // 3. 位置匹配
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (rule.position != null) {
            val expectedX = screenWidth * rule.position.xRatio
            val expectedY = screenHeight * rule.position.yRatio
            val actualX = bounds.centerX().toFloat()
            val actualY = bounds.centerY().toFloat()

            val xDiff = Math.abs(actualX - expectedX) / screenWidth
            val yDiff = Math.abs(actualY - expectedY) / screenHeight

            if (xDiff <= rule.position.tolerance && yDiff <= rule.position.tolerance) {
                score += 0.3f
            }
        }

        // 4. 尺寸匹配
        if (rule.size != null) {
            val width = bounds.width()
            val height = bounds.height()

            if (width in rule.size.minWidth..rule.size.maxWidth &&
                height in rule.size.minHeight..rule.size.maxHeight) {
                score += 0.2f
            }
        }

        // 5. 综合评分
        if (score >= 0.3f) {
            Log.d(TAG, "匹配到跳过按钮: 文本='$text', 得分=$score, 规则=${rule.name}")
            return RuleMatchResult(rule, score, bounds)
        }

        return null
    }

    /**
     * 获取所有可点击节点
     */
    private fun getAllClickableNodes(rootNode: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectClickableNodes(rootNode, nodes)
        return nodes
    }

    /**
     * 收集可点击节点
     */
    private fun collectClickableNodes(node: AccessibilityNodeInfo, result: MutableList<AccessibilityNodeInfo>) {
        if (isClickable(node)) {
            result.add(node)
        }

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                collectClickableNodes(child, result)
            }
        }
    }

    /**
     * 检查节点是否可点击
     */
    private fun isClickable(node: AccessibilityNodeInfo): Boolean {
        return node.isClickable ||
               node.isFocusable ||
               node.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK }
    }
}
