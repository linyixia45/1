package com.example.myapplication.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.myapplication.learning.SelfLearningManager
import com.example.myapplication.rule.AdSkipRule
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 智能无障碍服务
 * 核心功能：
 * 1. 自动跳过广告（基于规则 + 关键词）
 * 2. 自动识别微信支付结果
 * 3. 支持自学习规则应用
 */
class SmartAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "SmartAccessibilityService"
        var instance: SmartAccessibilityService? = null
            private set
            
    // 常见广告跳过关键词
    private val SKIP_KEYWORDS = listOf(
        "跳过", "skip", "关闭", "close", "跳过广告", "点击跳过", "跳过视频", "VIP可关闭"
    )

    // 正则匹配倒计时类广告 (例如: "5s", "5秒", "5 s")
    private val COUNTDOWN_PATTERN = Regex("^\\d+\\s*[s秒]$", RegexOption.IGNORE_CASE)

    // 上次处理的交易hash，用于去重
    private var lastTransactionHash = 0
    private var lastTransactionTime = 0L

    }

    private lateinit var selfLearningManager: SelfLearningManager
    private var currentPackageName: String = ""
    private var currentActivityName: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        selfLearningManager = SelfLearningManager(this)
        Log.d(TAG, "智能无障碍服务已连接")
        android.widget.Toast.makeText(this, "智能记账助手已启动", android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        // 确保 selfLearningManager 已初始化
        if (!::selfLearningManager.isInitialized) {
            selfLearningManager = SelfLearningManager(this)
        }

        // 检查功能开关
        val prefs = getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        val isSkipAdEnabled = prefs.getBoolean("skip_ad", true)
        val isAutoRecordEnabled = prefs.getBoolean("auto_record", true)

        val eventType = event.eventType
        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString()

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            currentPackageName = packageName
            if (className != null) {
                currentActivityName = className
            }
            Log.d(TAG, "窗口切换: $packageName / $className")
        }

        val rootNode = rootInActiveWindow ?: return

        // 1. 处理广告跳过
        if (isSkipAdEnabled) {
            handleAdSkip(rootNode, packageName)
        }

        // 2. 处理支付识别
        if (isAutoRecordEnabled) {
            if (packageName == "com.tencent.mm") {
                handleWeChatPayment(rootNode)
            } else if (packageName == "com.eg.android.AlipayGphone") {
                handleAlipayPayment(rootNode)
            }
        }
    }

    /**
     * 处理广告跳过逻辑
     */
    private fun handleAdSkip(rootNode: AccessibilityNodeInfo, packageName: String) {
        // A. 优先匹配记忆的跳过按钮（快速通道）
        val rememberedSkip = findRememberedSkipButton(packageName, rootNode)
        if (rememberedSkip != null) {
            Log.d(TAG, "使用记忆的跳过按钮")
            performClick(rememberedSkip)
            return
        }

        // B. 优先匹配自学习规则
        val rules = selfLearningManager.getRules(packageName)
        for (rule in rules) {
            if (rule.enabled) {
                // 如果规则有 ViewId，尝试查找 ID
                if (rule.viewIds.isNotEmpty()) {
                    for (viewId in rule.viewIds) {
                        val nodes = rootNode.findAccessibilityNodeInfosByViewId(viewId)
                        if (nodes != null && nodes.isNotEmpty()) {
                            Log.d(TAG, "匹配到自学习规则(ID): ${rule.id}")
                            performClick(nodes[0])
                            return
                        }
                    }
                }
                
                // 如果规则只有坐标（旧版学习数据），或者基于位置的规则
                if (rule.bounds != null) {
                    // 坐标点击需要手势分发，稍微复杂一点，且可能不准确
                    // 这里我们尝试模拟点击坐标
                    Log.d(TAG, "匹配到自学习规则(坐标): ${rule.id}")
                    clickAt(rule.bounds.centerX(), rule.bounds.centerY())
                    return
                }
            }
        }

        // C. 关键词匹配（通用兜底）
        // 优化：不再全量递归搜索，而是使用 findAccessibilityNodeInfosByText 快速查找
        // 只有在可能是广告的页面才进行全面搜索，避免性能损耗
        val skipNode = findAndClickSkipButton(rootNode)
        
        // 如果成功找到跳过按钮，记录到记忆中
        if (skipNode != null) {
            rememberSkipButton(packageName, skipNode)
        }
    }

    /**
     * 查找记忆的跳过按钮
     */
    private fun findRememberedSkipButton(packageName: String, rootNode: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val prefs = getSharedPreferences("ad_skip_memory", MODE_PRIVATE)
        val viewId = prefs.getString("${packageName}_view_id", null) ?: return null
        val text = prefs.getString("${packageName}_text", null)

        // 先尝试通过View ID查找
        val nodes = rootNode.findAccessibilityNodeInfosByViewId(viewId)
        if (nodes != null && nodes.isNotEmpty()) {
            // 二次验证：检查文本是否匹配
            val nodeText = nodes[0].text?.toString()
            val nodeDesc = nodes[0].contentDescription?.toString()
            
            if (text != null && (nodeText?.contains(text) == true || nodeDesc?.contains(text) == true)) {
                return nodes[0]
            }
        }

        // 如果View ID匹配失败，尝试通过文本查找
        if (text != null) {
            val textNodes = rootNode.findAccessibilityNodeInfosByText(text)
            if (textNodes != null && textNodes.isNotEmpty()) {
                return textNodes[0]
            }
        }

        return null
    }

    /**
     * 记忆跳过按钮
     */
    private fun rememberSkipButton(packageName: String, node: AccessibilityNodeInfo) {
        val viewId = node.viewIdResourceName
        val text = node.text?.toString() ?: node.contentDescription?.toString()

        if (viewId != null || text != null) {
            val prefs = getSharedPreferences("ad_skip_memory", MODE_PRIVATE)
            val editor = prefs.edit()
            
            if (viewId != null) {
                editor.putString("${packageName}_view_id", viewId)
            }
            if (text != null && text.length < 20) {
                editor.putString("${packageName}_text", text)
            }
            editor.putLong("${packageName}_timestamp", System.currentTimeMillis())
            editor.apply()
            
            Log.d(TAG, "记忆跳过按钮: $viewId, $text")
        }
    }

    private fun findAndClickSkipButton(rootNode: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (rootNode == null) return null

        // 1. 使用 API 快速查找关键词 (比手动递归快得多)
        for (keyword in SKIP_KEYWORDS) {
            val nodes = rootNode.findAccessibilityNodeInfosByText(keyword)
            if (nodes != null && nodes.isNotEmpty()) {
                for (node in nodes) {
                    // 二次确认：检查文本长度，防止误触长文本
                    val text = node.text?.toString()?.trim()
                    val desc = node.contentDescription?.toString()?.trim()
                    
                    val matchText = text?.lowercase()?.contains(keyword) == true && text.length < 15
                    val matchDesc = desc?.lowercase()?.contains(keyword) == true
                    
                    if (matchText || matchDesc) {
                        Log.d(TAG, "快速发现跳过按钮: ${text ?: desc}")
                        if (performClick(node)) return node
                    }
                }
            }
        }
        
        // 2. 如果没找到，再尝试查找倒计时 (Regex)
        // 倒计时通常是数字+s，文本很短
        // 为了性能，我们只搜索包含数字的节点，或者遍历第一层子节点？
        // 由于 Regex 无法通过 findAccessibilityNodeInfosByText 查找，这里只能做有限的遍历
        // 为了速度，我们暂且跳过全树遍历查找倒计时，除非用户强烈需要
        // 或者我们可以搜索 "s" 或 "秒"
        val nodesS = rootNode.findAccessibilityNodeInfosByText("s")
        val nodesSecond = rootNode.findAccessibilityNodeInfosByText("秒")
        val candidates = (nodesS ?: emptyList()) + (nodesSecond ?: emptyList())
        
        for (node in candidates) {
            val text = node.text?.toString()?.trim()
            if (text != null && COUNTDOWN_PATTERN.matches(text)) {
                 Log.d(TAG, "快速发现倒计时: $text")
                 if (performClick(node)) return node
            }
        }
        
        return null
    }

    private fun performClick(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable) {
            val result = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            if (result) {
                Log.d(TAG, "执行点击成功")
                return true
            }
        }
        
        // 尝试点击父节点
        val parent = node.parent
        if (parent != null) {
            if (performClick(parent)) return true
        }
        
        // 如果都失败了，尝试模拟点击中心坐标
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            Log.d(TAG, "常规点击失败，尝试模拟坐标点击: ${rect.centerX()}, ${rect.centerY()}")
            clickAt(rect.centerX(), rect.centerY())
            return true
        }
        
        return false
    }
    
    private fun clickAt(x: Int, y: Int) {
        val path = Path()
        path.moveTo(x.toFloat(), y.toFloat())
        val builder = GestureDescription.Builder()
        builder.addStroke(GestureDescription.StrokeDescription(path, 0, 50))
        dispatchGesture(builder.build(), null, null)
    }

    /**
     * 处理微信支付识别
     */
    private fun handleWeChatPayment(rootNode: AccessibilityNodeInfo) {
        // 快速预检：页面必须包含"支付成功"或"收款成功"
        val hasSuccess = rootNode.findAccessibilityNodeInfosByText("支付成功")?.isNotEmpty() == true ||
                         rootNode.findAccessibilityNodeInfosByText("收款成功")?.isNotEmpty() == true
        if (!hasSuccess) return

        val textList = mutableListOf<String>()
        traverseNode(rootNode, textList)
        val fullText = textList.joinToString("\n")

        if (fullText.contains("支付成功") || fullText.contains("收款成功")) {
            // 解析金额
            val amountRegex = Regex("￥([0-9]+\\.[0-9]{2})")
            val amountMatch = amountRegex.find(fullText)
            
            if (amountMatch != null) {
                val amountStr = amountMatch.groupValues[1]
                val amount = amountStr.toDoubleOrNull() ?: 0.0
                
                // 优化商户名提取
                var merchant = "未知商户"
                val merchantLabelNodes = rootNode.findAccessibilityNodeInfosByText("收款方")
                if (merchantLabelNodes != null && merchantLabelNodes.isNotEmpty()) {
                     val labelNode = merchantLabelNodes[0]
                     val merchantValue = findValueForLabel(labelNode)
                     if (merchantValue != null) {
                         merchant = merchantValue
                     }
                }

                Log.d(TAG, "识别到微信支付: 金额=$amount, 商户=$merchant")
                broadcastTransaction(amount, merchant, "微信")
            }
        }
    }

    /**
     * 处理支付宝支付识别
     */
    private fun handleAlipayPayment(rootNode: AccessibilityNodeInfo) {
        // 快速预检：页面必须包含"支付成功"或"交易成功"
        val hasSuccess = rootNode.findAccessibilityNodeInfosByText("支付成功")?.isNotEmpty() == true ||
                         rootNode.findAccessibilityNodeInfosByText("交易成功")?.isNotEmpty() == true
        if (!hasSuccess) return

        val textList = mutableListOf<String>()
        traverseNode(rootNode, textList)
        val fullText = textList.joinToString("\n")

        if (fullText.contains("支付成功") || fullText.contains("交易成功")) {
            // 支付宝金额通常是单独的数字，或者带有元
            // 简单匹配： "- 12.00" 或 "12.00"
            // 支付宝支付成功页面的金额通常很大，且带有小数点
            val amountRegex = Regex("([0-9]+\\.[0-9]{2})")
            val amountMatch = amountRegex.find(fullText)
            
            if (amountMatch != null) {
                val amountStr = amountMatch.groupValues[1]
                val amount = amountStr.toDoubleOrNull() ?: 0.0
                
                // 查找商户名
                var merchant = "支付宝商户"
                // 支付宝通常显示 "收款方" 或 "商户"
                var merchantLabelNodes = rootNode.findAccessibilityNodeInfosByText("收款方")
                if (merchantLabelNodes == null || merchantLabelNodes.isEmpty()) {
                    merchantLabelNodes = rootNode.findAccessibilityNodeInfosByText("商户")
                }
                
                if (merchantLabelNodes != null && merchantLabelNodes.isNotEmpty()) {
                     val labelNode = merchantLabelNodes[0]
                     val merchantValue = findValueForLabel(labelNode)
                     if (merchantValue != null) {
                         merchant = merchantValue
                     }
                }

                Log.d(TAG, "识别到支付宝支付: 金额=$amount, 商户=$merchant")
                broadcastTransaction(amount, merchant, "支付宝")
            }
        }
    }

    /**
     * 查找标签对应的数值节点（尝试兄弟节点或父节点的兄弟节点）
     */
    private fun findValueForLabel(labelNode: AccessibilityNodeInfo): String? {
        // 1. 尝试查找后续兄弟节点
        val parent = labelNode.parent ?: return null
        val index = getChildIndex(parent, labelNode)
        if (index != -1 && index + 1 < parent.childCount) {
            val nextSibling = parent.getChild(index + 1)
            if (nextSibling != null && nextSibling.text != null) {
                return nextSibling.text.toString()
            }
        }
        
        // 2. 如果标签在一个容器里（如LinearLayout），数值在另一个容器里
        // 这比较复杂，暂且尝试查找包含标签的父容器的兄弟容器
        // 这里简化处理：如果在同一个父节点下没找到，就不继续找了，防止误判
        
        return null
    }
    
    private fun getChildIndex(parent: AccessibilityNodeInfo, child: AccessibilityNodeInfo): Int {
        for (i in 0 until parent.childCount) {
            if (parent.getChild(i) == child) {
                return i
            }
        }
        return -1
    }

    private fun broadcastTransaction(amount: Double, merchant: String, source: String) {
        // 去重逻辑
        val transactionHash = "$amount$merchant$source".hashCode()
        val now = System.currentTimeMillis()
        if (transactionHash == lastTransactionHash && now - lastTransactionTime < 10000) {
            Log.d(TAG, "检测到重复交易，已忽略")
            return
        }
        
        lastTransactionHash = transactionHash
        lastTransactionTime = now

        val category = determineCategory(merchant)
        
        val dateStr = try {
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        } catch (e: Exception) {
            Log.e(TAG, "获取时间失败", e)
            // Fallback to manual formatting
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            sdf.format(java.util.Date())
        }
        
        val intent = Intent("com.example.myapplication.ACTION_NEW_TRANSACTION").apply {
            putExtra("id", "acc_${System.currentTimeMillis()}")
            putExtra("type", "expense")
            putExtra("amount", amount)
            putExtra("category", category)
            putExtra("date", dateStr)
            putExtra("note", "$source • $merchant")
            setPackage(packageName)
        }
        sendBroadcast(intent)
        
        // 显示反馈
        android.widget.Toast.makeText(this, "已自动记账: $category $amount 元", android.widget.Toast.LENGTH_LONG).show()
    }
    
    private fun determineCategory(merchant: String): String {
        val keywords = mapOf(
            "餐饮" to listOf("餐", "饭", "外卖", "美团", "饿了么", "餐厅", "食堂", "火锅", "烧烤", "奶茶", "咖啡", "麦当劳", "肯德基"),
            "交通" to listOf("地铁", "公交", "打车", "出租", "滴滴", "高德", "车费", "加油", "停车", "铁路", "12306"),
            "购物" to listOf("购物", "超市", "便利店", "淘宝", "京东", "拼多多", "天猫", "商场", "百货", "优衣库", "ZARA"),
            "娱乐" to listOf("电影", "影院", "游戏", "KTV", "酒吧", "演出", "演唱会", "网吧", "大麦"),
            "医疗" to listOf("医院", "诊所", "药店", "药品", "体检"),
            "教育" to listOf("学费", "培训", "课程", "考试", "书籍", "教材"),
            "居住" to listOf("房租", "水电", "物业", "燃气", "宽带", "电费", "水费"),
            "通讯" to listOf("话费", "流量", "宽带", "移动", "联通", "电信"),
            "生活" to listOf("生活", "日常", "日用", "家居", "家庭", "理发", "美容"),
        )

        for ((category, list) in keywords) {
            for (keyword in list) {
                if (merchant.contains(keyword)) {
                    return category
                }
            }
        }
        return "其他"
    }

    private fun traverseNode(node: AccessibilityNodeInfo?, list: MutableList<String>) {
        if (node == null) return
        if (node.text != null && node.text.isNotEmpty()) {
            list.add(node.text.toString())
        }
        for (i in 0 until node.childCount) {
            traverseNode(node.getChild(i), list)
        }
    }

    /**
     * 供 FeedbackService 获取当前应用信息
     */
    fun getCurrentAppInfo(): Pair<String, String> {
        return Pair(currentPackageName, currentActivityName)
    }
    
    /**
     * 供 FeedbackService 获取当前点击位置的 View ID (自学习用)
     */
    fun findViewIdAt(x: Int, y: Int): String? {
        val root = rootInActiveWindow ?: return null
        val targetNode = findNodeAt(root, x, y)
        return targetNode?.viewIdResourceName
    }
    
    private fun findNodeAt(node: AccessibilityNodeInfo, x: Int, y: Int): AccessibilityNodeInfo? {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.contains(x, y)) {
            // 优先查找子节点
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    val result = findNodeAt(child, x, y)
                    if (result != null) return result
                }
            }
            // 如果子节点没找到，且当前节点有ID，则返回当前节点
            if (node.viewIdResourceName != null) {
                return node
            }
        }
        return null
    }

    override fun onInterrupt() {}
    
    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        Log.d(TAG, "智能无障碍服务断开")
        return super.onUnbind(intent)
    }
}
