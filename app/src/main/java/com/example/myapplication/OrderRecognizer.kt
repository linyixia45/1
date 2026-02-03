package com.example.myapplication

import java.util.regex.Pattern

class RecognizedOrder(
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val merchant: String? = null,
    val date: String? = null,
    val note: String? = null,
    val confidence: Double // 识别置信度 0-1
)

class OrderRecognizer {

    // 关键词映射表
    private val categoryKeywords = mapOf(
        "餐饮" to listOf("外卖", "餐厅", "火锅", "烧烤", "奶茶", "咖啡", "肯德基", "麦当劳", "星巴克", "必胜客", "美团", "饿了么", "就餐", "餐费", "午餐", "晚餐", "早餐"),
        "交通" to listOf("地铁", "公交", "出租车", "滴滴", "高铁", "火车", "机票", "加油", "停车", "高速费", "打车"),
        "购物" to listOf("淘宝", "京东", "天猫", "拼多多", "超市", "便利店", "商场", "购物", "衣服", "鞋子", "化妆品", "日用品"),
        "娱乐" to listOf("电影", "游戏", "KTV", "演唱会", "门票", "会员", "视频", "音乐", "Netflix", "腾讯视频", "爱奇艺"),
        "医疗" to listOf("医院", "药店", "药品", "体检", "挂号", "诊疗", "医保"),
        "住房" to listOf("房租", "房贷", "物业", "水电", "燃气", "宽带", "装修", "家具"),
        "教育" to listOf("学费", "培训", "课程", "书籍", "考试", "教材", "辅导班"),
        "通讯" to listOf("话费", "流量", "手机", "宽带", "电信", "移动", "联通"),
        "工资" to listOf("工资", "薪资", "薪水", "收入", "发工资"),
        "奖金" to listOf("奖金", "年终奖", "绩效", "分红"),
        "投资" to listOf("理财", "基金", "股票", "收益", "利息", "分红"),
        "兼职" to listOf("兼职", "freelance", "稿费", "劳务")
    )

    // 金额匹配正则表达式
    private val amountPatterns = listOf(
        Pattern.compile("""(?:金额|总价|合计|实付|支付|付款|消费|收入|到账|工资).*?([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:元|块)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:共|总计|合计)\s*[:：]?\s*([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(\d+(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:元|块|RMB|CNY)""", Pattern.CASE_INSENSITIVE)
    )

    // 日期匹配正则表达式
    private val datePatterns = listOf(
        Pattern.compile("""(\d{4}[-/年]\d{1,2}[-/月]\d{1,2}日?)"""),
        Pattern.compile("""(\d{1,2}[-/月]\d{1,2}日?)"""),
        Pattern.compile("""(\d{4}\d{2}\d{2}""")
    )

    // 商家/来源匹配
    private val merchantPatterns = listOf(
        Pattern.compile("""(?:商家|店铺|门店|来自| via |@)\s*[:：]?\s*([^\s,，.。;；]+)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(美团|饿了么|淘宝|京东|天猫|滴滴|支付宝|微信)""", Pattern.CASE_INSENSITIVE)
    )

    /**
     * 提取金额
     */
    private fun extractAmount(text: String): Pair<Double, Double>? {
        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val amountStr = matcher.group(2) ?: matcher.group(1)
                val amount = amountStr?.replace(",", "")?.toDoubleOrNull()
                if (amount != null && amount > 0) {
                    return Pair(amount, 0.9)
                }
            }
        }
        return null
    }

    /**
     * 识别交易类型（收入/支出）
     */
    private fun recognizeType(text: String): Pair<TransactionType, Double> {
        val incomeKeywords = listOf("收入", "到账", "入账", "收款", "工资", "奖金", "收益", "退款", "红包", "转账收入")
        val expenseKeywords = listOf("支付", "付款", "消费", "支出", "扣款", "购买", "订单", "外卖", "实付", "花费")
        
        val textLower = text.lowercase()
        
        var incomeScore = 0
        var expenseScore = 0
        
        for (keyword in incomeKeywords) {
            if (textLower.contains(keyword.lowercase())) {
                incomeScore++
            }
        }
        
        for (keyword in expenseKeywords) {
            if (textLower.contains(keyword.lowercase())) {
                expenseScore++
            }
        }
        
        // 特殊规则
        if (text.contains(Regex("退款|退回|返还"))) {
            incomeScore += 2
        }
        
        if (incomeScore > expenseScore) {
            return Pair(TransactionType.INCOME, minOf(0.5 + incomeScore * 0.1, 0.95))
        }
        
        return Pair(TransactionType.EXPENSE, minOf(0.5 + expenseScore * 0.1, 0.95))
    }

    /**
     * 识别分类
     */
    private fun recognizeCategory(text: String, type: TransactionType): Pair<String, Double> {
        val scores = mutableMapOf<String, Double>()
        val textLower = text.lowercase()
        
        // 根据类型筛选可能的分类
        val relevantCategories = when (type) {
            TransactionType.INCOME -> listOf("工资", "奖金", "投资", "兼职", "其他")
            TransactionType.EXPENSE -> listOf("餐饮", "交通", "购物", "娱乐", "医疗", "住房", "教育", "通讯", "其他")
        }
        
        for (category in relevantCategories) {
            scores[category] = 0.0
            val keywords = categoryKeywords[category] ?: emptyList()
            
            for (keyword in keywords) {
                if (textLower.contains(keyword.lowercase())) {
                    scores[category] = scores[category]!! + 1.0
                    // 完全匹配给更高分
                    if (textLower.contains(keyword)) {
                        scores[category] = scores[category]!! + 0.5
                    }
                }
            }
        }
        
        // 找到最高分
        var bestCategory = "其他"
        var maxScore = 0.0
        
        for ((category, score) in scores) {
            if (score > maxScore) {
                maxScore = score
                bestCategory = category
            }
        }
        
        val confidence = if (maxScore > 0) minOf(0.5 + maxScore * 0.15, 0.9) else 0.3
        
        return Pair(bestCategory, confidence)
    }

    /**
     * 提取商家信息
     */
    private fun extractMerchant(text: String): String? {
        for (pattern in merchantPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.group(1) != null) {
                return matcher.group(1)?.trim()
            }
        }
        return null
    }

    /**
     * 提取日期
     */
    private fun extractDate(text: String): String? {
        for (pattern in datePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.group(1) != null) {
                val dateStr = matcher.group(1)!!
                    .replace("年", "-")
                    .replace("月", "-")
                    .replace("日", "")
                    .replace("/", "-")
                
                // 尝试解析日期
                return dateStr
            }
        }
        return null
    }

    /**
     * 生成备注
     */
    private fun generateNote(text: String, merchant: String?): String {
        // 清理文本，移除金额和日期等已提取的信息
        var note = text
            .replace(Regex("\\d+(?:\\.\\d{1,2})?\\s*(?:元|块)"), "")
            .replace(Regex("[¥￥$]\\s*\\d+(?:\\.\\d{1,2})?"), "")
            .replace(Regex("\\d{4}[-/年]\\d{1,2}[-/月]\\d{1,2}日?"), "")
            .replace(Regex("订单号[:：]\\s*\\w+"), "")
            .replace(Regex("交易号[:：]\\s*\\w+"), "")
            .trim()
        
        // 限制长度
        if (note.length > 50) {
            note = note.substring(0, 50) + "..."
        }
        
        return note.ifEmpty { merchant?.let { "来自$it" } ?: "自动识别" }
    }

    /**
     * 主识别函数
     */
    fun recognizeOrder(text: String): RecognizedOrder? {
        if (text.trim().length < 3) {
            return null
        }
        
        val trimmedText = text.trim()
        
        // 提取金额
        val amountResult = extractAmount(trimmedText)
        if (amountResult == null) {
            return null
        }
        
        // 识别类型
        val typeResult = recognizeType(trimmedText)
        
        // 识别分类
        val categoryResult = recognizeCategory(trimmedText, typeResult.first)
        
        // 提取商家
        val merchant = extractMerchant(trimmedText)
        
        // 提取日期
        val date = extractDate(trimmedText)
        
        // 生成备注
        val note = generateNote(trimmedText, merchant)
        
        // 计算总体置信度
        val confidence = (amountResult.second + typeResult.second + categoryResult.second) / 3
        
        return RecognizedOrder(
            amount = amountResult.first,
            type = typeResult.first,
            category = categoryResult.first,
            merchant = merchant,
            date = date,
            note = note,
            confidence = Math.round(confidence * 100.0) / 100.0
        )
    }

    /**
     * 从长文本中提取多个订单
     */
    fun extractOrdersFromText(text: String): List<RecognizedOrder> {
        val lines = text.split(Regex("\n|\r\n"))
        val results = mutableListOf<RecognizedOrder>()
        
        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.length > 5) {
                val result = recognizeOrder(trimmedLine)
                if (result != null && result.confidence > 0.5) {
                    results.add(result)
                }
            }
        }
        
        return results
    }
}