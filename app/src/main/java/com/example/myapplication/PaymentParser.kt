package com.example.myapplication

import java.util.regex.Pattern

object PaymentParser {
    data class Result(
        val type: TransactionType,
        val amount: Double,
        val category: String,
        val note: String,
        val merchant: String? = null,
        val confidence: Float = 1.0f
    )

    // 支出关键词 - 更全面
    private val EXPENSE_KEYWORDS = listOf(
        "支付", "付款", "消费", "支出", "扣款", "扣费", "交易", "购买", "订单",
        "扫码支付", "转账支出", "快捷支付", "POS消费", "网上支付", "自动扣款",
        "美团", "饿了么", "淘宝", "京东", "拼多多", "滴滴", "高德",
        "星巴克", "麦当劳", "肯德基", "海底捞", "喜茶", "奈雪",
        "微信支付", "支付宝", "花呗", "白条", "信用卡", "借记卡"
    )

    // 收入关键词 - 更全面
    private val INCOME_KEYWORDS = listOf(
        "收款", "到账", "收入", "入账", "转入", "退款", "返款", "红包",
        "工资", "奖金", "报销", "转账收入", "二维码收款", "退款到账",
        "理财收益", "基金收益", "股票收益", "利息", "分红"
    )

    // 分类关键词映射 - 更细致
    private val CATEGORY_KEYWORDS = mapOf(
        "餐饮" to listOf("餐", "饭", "外卖", "美团", "饿了么", "餐厅", "食堂", "火锅", "烧烤", "奶茶", "咖啡", "星巴克", "麦当劳", "肯德基", "海底捞", "喜茶", "奈雪", "美食", "小吃", "快餐", "面馆", "烧烤", "日料", "韩料"),
        "交通" to listOf("地铁", "公交", "打车", "出租", "滴滴", "高德", "车费", "加油", "停车", "高速", "ETC", "火车票", "机票", "出行", "摩拜", "哈啰", "顺风车", "汽车票"),
        "购物" to listOf("购物", "超市", "便利店", "淘宝", "京东", "拼多多", "天猫", "商场", "百货", "优衣库", "ZARA", "H&M", "购买", "网购", "电商", "直播带货", "秒杀", "拼团"),
        "娱乐" to listOf("电影", "影院", "游戏", "KTV", "酒吧", "演出", "演唱会", "网吧", "大麦", "猫眼", "视频", "音乐", "爱奇艺", "腾讯视频", "网易云", "QQ音乐", "B站", "抖音", "快手", "直播", "会员"),
        "医疗" to listOf("医院", "诊所", "药店", "药品", "体检", "挂号", "诊疗", "医保", "买药", "疫苗", "体检"),
        "住房" to listOf("房租", "房贷", "物业", "水电", "燃气", "宽带", "装修", "家具", "家电", "维修", "搬家", "中介费", "水费", "电费", "暖气费"),
        "教育" to listOf("学费", "培训", "课程", "考试", "书籍", "教材", "辅导班", "兴趣班", "网课", "在线教育", "知识付费", "学习"),
        "通讯" to listOf("话费", "流量", "宽带", "移动", "联通", "电信", "手机充值", "WiFi", "网络", "通讯"),
        "工资" to listOf("工资", "薪资", "薪水", "工资到账", "月薪", "年终奖"),
        "奖金" to listOf("奖金", "年终奖", "绩效", "提成", "分红"),
        "投资" to listOf("理财", "基金", "股票", "收益", "分红", "利息", "债券", "保险", "黄金", "白银"),
        "红包" to listOf("红包", "微信红包", "QQ红包", "拼手气红包", "支付宝红包"),
        "转账" to listOf("转账", "汇款", "提现", "充值", "代付"),
        "生活" to listOf("生活", "日常", "日用", "家居", "家庭", "理发", "美容", "洗衣", "保洁", "维修"),
        "服饰" to listOf("衣服", "鞋", "包", "配饰", "饰品", "眼镜", "手表"),
        "数码" to listOf("手机", "电脑", "平板", "耳机", "音箱", "相机", "智能设备", "数码产品")
    )

    // 商户白名单 - 更精准
    private val MERCHANT_WHITELIST = mapOf(
        "美团" to "美团",
        "饿了么" to "饿了么",
        "淘宝" to "淘宝",
        "天猫" to "天猫",
        "京东" to "京东",
        "拼多多" to "拼多多",
        "抖音" to "抖音",
        "快手" to "快手",
        "滴滴" to "滴滴出行",
        "高德" to "高德地图",
        "星巴克" to "星巴克",
        "麦当劳" to "麦当劳",
        "肯德基" to "肯德基",
        "海底捞" to "海底捞",
        "喜茶" to "喜茶",
        "奈雪" to "奈雪的茶",
        "瑞幸" to "瑞幸咖啡",
        "便利蜂" to "便利蜂",
        "盒马" to "盒马鲜生",
        "叮咚买菜" to "叮咚买菜",
        "多多买菜" to "多多买菜",
        "美团买菜" to "美团买菜"
    )

    fun parse(pkg: String, title: String, text: String, subText: String): Result? {
        val content = buildString {
            append(title)
            append(" ")
            append(text)
            append(" ")
            append(subText)
        }.replace("\n", " ").trim()

        if (content.isEmpty()) return null

        // 判断交易类型
        val type = determineType(content) ?: return null

        // 提取金额 - 改进版
        val amount = extractAmount(content) ?: return null

        // 提取商家/来源 - 改进版
        val merchant = extractMerchant(content, pkg, title, text, subText)

        // 确定分类 - 改进版
        val category = determineCategory(content, merchant, type)

        // 生成备注 - 改进版
        val note = generateNote(content, merchant, pkg, title)

        // 计算置信度 - 改进版
        val confidence = calculateConfidence(content, type, amount, merchant)

        return Result(type, amount, category, note, merchant, confidence)
    }

    private fun determineType(content: String): TransactionType? {
        val lowerContent = content.lowercase()

        // 检查支出关键词
        val isExpense = EXPENSE_KEYWORDS.any { keyword ->
            lowerContent.contains(keyword.lowercase())
        }

        // 检查收入关键词
        val isIncome = INCOME_KEYWORDS.any { keyword ->
            lowerContent.contains(keyword.lowercase())
        }

        return when {
            isExpense && !isIncome -> TransactionType.EXPENSE
            isIncome && !isExpense -> TransactionType.INCOME
            // 如果两者都有或都没有，根据上下文判断
            else -> inferTypeFromContext(content)
        }
    }

    private fun inferTypeFromContext(content: String): TransactionType? {
        // 根据特定模式判断
        return when {
            // 支付宝/微信收款码收款
            content.contains("收款") && content.contains("二维码") -> TransactionType.INCOME
            // 退款
            content.contains("退款") -> TransactionType.INCOME
            // 工资到账
            content.contains("工资") && content.contains("到账") -> TransactionType.INCOME
            // 理财收益
            content.contains("收益") || content.contains("利息") || content.contains("分红") -> TransactionType.INCOME
            // 默认认为是支出（更常见）
            content.contains("¥") || content.contains("元") || content.contains("支付") || content.contains("消费") -> TransactionType.EXPENSE
            else -> null
        }
    }

    private fun extractAmount(content: String): Double? {
        // 金额提取模式 - 改进版
        val patterns = listOf(
            // ¥123.45 或 ￥123.45
            Pattern.compile("[¥￥]\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 123.45元
            Pattern.compile("([0-9,]+(?:\\.[0-9]{1,2})?)\\s*元"),
            // 人民币123.45
            Pattern.compile("人民币\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 金额：123.45
            Pattern.compile("金额[：:]\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 交易金额 123.45
            Pattern.compile("交易金额\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 支付 123.45
            Pattern.compile("支付\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 收款 123.45
            Pattern.compile("收款\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 向xxx转账 123.45
            Pattern.compile("转账\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // xxx向xxx转账 123.45
            Pattern.compile("向\\D+转账[\\D]*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 扫码支付 123.45
            Pattern.compile("扫码[支付]*[\\D]*([0-9,]+(?:\\.[0-9]{1,2})?)"),
            // 新模式：只有数字+小数点（用于更灵活的金额识别）
            Pattern.compile("([0-9,]{1,7}\\.[0-9]{2})(?=\\s*(元|¥|￥))")
        )

        for (pattern in patterns) {
            val matcher = pattern.matcher(content)
            if (matcher.find()) {
                val amountStr = matcher.group(1)?.replace(",", "")
                return amountStr?.toDoubleOrNull()
            }
        }
        return null
    }

    private fun extractMerchant(content: String, pkg: String, title: String, text: String, subText: String): String? {
        // 1. 先检查白名单商户
        for ((merchantName, keyword) in MERCHANT_WHITELIST) {
            if (content.contains(merchantName) || title.contains(merchantName)) {
                return keyword
            }
        }

        // 2. 尝试提取商家名称 - 改进版
        val merchantPatterns = listOf(
            // 商户名称：XXX
            Pattern.compile("商户[名称]*[：:]\\s*([^\\s,，.。;；]+)"),
            // 在XXX消费
            Pattern.compile("在\\s*([^\\s,，.。;；]{2,20})\\s*[消费购买]"),
            // 向XXX转账
            Pattern.compile("向\\s*([^\\s,，.。;；]{2,20})\\s*转账"),
            // XXX收款
            Pattern.compile("([^\\s,，.。;；]{2,20})\\s*收款"),
            // 付款给XXX
            Pattern.compile("付款给\\s*([^\\s,，.。;；]+)"),
            // 收款方：XXX
            Pattern.compile("收款方[：:]\\s*([^\\s,，.。;；]+)")
        )

        for (pattern in merchantPatterns) {
            val matcher = pattern.matcher(content)
            if (matcher.find()) {
                return matcher.group(1)?.trim()
            }
        }

        // 3. 根据包名返回默认名称
        return when (pkg) {
            "com.tencent.mm" -> "微信支付"
            "com.eg.android.AlipayGphone" -> "支付宝"
            else -> null
        }
    }

    private fun determineCategory(content: String, merchant: String?, type: TransactionType): String {
        val lowerContent = content.lowercase()

        // 1. 先根据商户名匹配
        if (merchant != null) {
            for ((category, keywords) in CATEGORY_KEYWORDS) {
                for (keyword in keywords) {
                    if (merchant.lowercase().contains(keyword.lowercase())) {
                        return when (type) {
                            TransactionType.INCOME -> {
                                when (category) {
                                    "工资", "奖金", "投资", "红包" -> category
                                    else -> "其他收入"
                                }
                            }
                            TransactionType.EXPENSE -> category
                        }
                    }
                }
            }
        }

        // 2. 根据关键词匹配分类
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            for (keyword in keywords) {
                if (lowerContent.contains(keyword.lowercase())) {
                    return when (type) {
                        TransactionType.INCOME -> {
                            when (category) {
                                "工资", "奖金", "投资", "红包" -> category
                                else -> "其他收入"
                            }
                        }
                        TransactionType.EXPENSE -> category
                    }
                }
            }
        }

        // 3. 默认分类
        return when (type) {
            TransactionType.INCOME -> "其他收入"
            TransactionType.EXPENSE -> "其他支出"
        }
    }

    private fun generateNote(content: String, merchant: String?, pkg: String, title: String): String {
        val appName = when (pkg) {
            "com.tencent.mm" -> "微信"
            "com.eg.android.AlipayGphone" -> "支付宝"
            else -> "其他"
        }

        return buildString {
            append(appName)
            if (merchant != null && merchant != appName) {
                append(" • ")
                append(merchant)
            }
            if (title.isNotBlank() && title != "微信支付" && title != "支付宝" && title.length < 30) {
                append(" • ")
                append(title)
            }
        }
    }

    private fun calculateConfidence(content: String, type: TransactionType, amount: Double, merchant: String?): Float {
        var confidence = 1.0f

        // 如果有明确的交易关键词，提高置信度
        val hasClearKeyword = (EXPENSE_KEYWORDS + INCOME_KEYWORDS).any {
            content.contains(it)
        }
        if (!hasClearKeyword) confidence -= 0.2f

        // 如果金额提取明确，提高置信度
        if (amount > 0 && amount < 1000000) {
            confidence += 0.1f
        }

        // 如果有明确的分类，提高置信度
        val hasCategory = CATEGORY_KEYWORDS.values.flatten().any {
            content.contains(it)
        }
        if (hasCategory) confidence += 0.1f

        // 如果商户在白名单中，大幅提高置信度
        if (merchant != null && MERCHANT_WHITELIST.values.contains(merchant)) {
            confidence += 0.2f
        }

        return confidence.coerceIn(0f, 1f)
    }

    // 智能识别文本中的交易信息（用于手动输入）
    fun parseFromText(text: String): Result? {
        return parse("manual", "", text, "")
    }
}
