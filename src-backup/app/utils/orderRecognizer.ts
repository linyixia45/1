/**
 * 订单自动识别模块
 * 支持识别：外卖订单、电商订单、银行短信、支付通知等
 */

export interface RecognizedOrder {
  amount: number;
  type: "income" | "expense";
  category: string;
  merchant?: string;
  date?: string;
  note?: string;
  confidence: number; // 识别置信度 0-1
}

// 关键词映射表
const categoryKeywords: Record<string, string[]> = {
  "餐饮": ["外卖", "餐厅", "火锅", "烧烤", "奶茶", "咖啡", "肯德基", "麦当劳", "星巴克", "必胜客", "美团", "饿了么", "就餐", "餐费", "午餐", "晚餐", "早餐"],
  "交通": ["地铁", "公交", "出租车", "滴滴", "高铁", "火车", "机票", "加油", "停车", "高速费", "打车"],
  "购物": ["淘宝", "京东", "天猫", "拼多多", "超市", "便利店", "商场", "购物", "衣服", "鞋子", "化妆品", "日用品"],
  "娱乐": ["电影", "游戏", "KTV", "演唱会", "门票", "会员", "视频", "音乐", "Netflix", "腾讯视频", "爱奇艺"],
  "医疗": ["医院", "药店", "药品", "体检", "挂号", "诊疗", "医保"],
  "住房": ["房租", "房贷", "物业", "水电", "燃气", "宽带", "装修", "家具"],
  "教育": ["学费", "培训", "课程", "书籍", "考试", "教材", "辅导班"],
  "通讯": ["话费", "流量", "手机", "宽带", "电信", "移动", "联通"],
  "工资": ["工资", "薪资", "薪水", "收入", "发工资"],
  "奖金": ["奖金", "年终奖", "绩效", "分红"],
  "投资": ["理财", "基金", "股票", "收益", "利息", "分红"],
  "兼职": ["兼职", " freelance", "稿费", "劳务"],
};

// 金额匹配正则表达式
const amountPatterns = [
  /(?:金额|总价|合计|实付|支付|付款|消费|收入|到账|工资).*?([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)/i,
  /([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:元|块)/i,
  /(?:共|总计|合计)\s*[:：]?\s*([¥￥$]?)\s*(\d+(?:,\d{3})*(?:\.\d{1,2})?)/i,
  /(\d+(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:元|块|RMB|CNY)/i,
];

// 日期匹配正则表达式
const datePatterns = [
  /(\d{4}[-/年]\d{1,2}[-/月]\d{1,2}日?)/,
  /(\d{1,2}[-/月]\d{1,2}日?)/,
  /(\d{4}\d{2}\d{2})/,
];

// 商家/来源匹配
const merchantPatterns = [
  /(?:商家|店铺|门店|来自| via |@)\s*[:：]?\s*([^\s,，.。;；]+)/i,
  /(美团|饿了么|淘宝|京东|天猫|滴滴|支付宝|微信)/i,
];

/**
 * 提取金额
 */
function extractAmount(text: string): { amount: number; confidence: number } | null {
  for (const pattern of amountPatterns) {
    const match = text.match(pattern);
    if (match) {
      const amountStr = match[2] || match[1];
      const amount = parseFloat(amountStr.replace(/,/g, ""));
      if (!isNaN(amount) && amount > 0) {
        return { amount, confidence: 0.9 };
      }
    }
  }
  return null;
}

/**
 * 识别交易类型（收入/支出）
 */
function recognizeType(text: string): { type: "income" | "expense"; confidence: number } {
  const incomeKeywords = ["收入", "到账", "入账", "收款", "工资", "奖金", "收益", "退款", "红包", "转账收入"];
  const expenseKeywords = ["支付", "付款", "消费", "支出", "扣款", "购买", "订单", "外卖", "实付", "花费"];
  
  const textLower = text.toLowerCase();
  
  let incomeScore = 0;
  let expenseScore = 0;
  
  for (const keyword of incomeKeywords) {
    if (textLower.includes(keyword)) {
      incomeScore += 1;
    }
  }
  
  for (const keyword of expenseKeywords) {
    if (textLower.includes(keyword)) {
      expenseScore += 1;
    }
  }
  
  // 特殊规则
  if (/退款|退回|返还/.test(text)) {
    incomeScore += 2;
  }
  
  if (incomeScore > expenseScore) {
    return { type: "income", confidence: Math.min(0.5 + incomeScore * 0.1, 0.95) };
  }
  
  return { type: "expense", confidence: Math.min(0.5 + expenseScore * 0.1, 0.95) };
}

/**
 * 识别分类
 */
function recognizeCategory(text: string, type: "income" | "expense"): { category: string; confidence: number } {
  const scores: Record<string, number> = {};
  const textLower = text.toLowerCase();
  
  // 根据类型筛选可能的分类
  const relevantCategories = type === "income" 
    ? ["工资", "奖金", "投资", "兼职", "其他"]
    : ["餐饮", "交通", "购物", "娱乐", "医疗", "住房", "教育", "通讯", "其他"];
  
  for (const category of relevantCategories) {
    scores[category] = 0;
    const keywords = categoryKeywords[category] || [];
    
    for (const keyword of keywords) {
      if (textLower.includes(keyword.toLowerCase())) {
        scores[category] += 1;
        // 完全匹配给更高分
        if (textLower.includes(keyword)) {
          scores[category] += 0.5;
        }
      }
    }
  }
  
  // 找到最高分
  let bestCategory = "其他";
  let maxScore = 0;
  
  for (const [category, score] of Object.entries(scores)) {
    if (score > maxScore) {
      maxScore = score;
      bestCategory = category;
    }
  }
  
  const confidence = maxScore > 0 ? Math.min(0.5 + maxScore * 0.15, 0.9) : 0.3;
  
  return { category: bestCategory, confidence };
}

/**
 * 提取商家信息
 */
function extractMerchant(text: string): string | undefined {
  for (const pattern of merchantPatterns) {
    const match = text.match(pattern);
    if (match && match[1]) {
      return match[1].trim();
    }
  }
  return undefined;
}

/**
 * 提取日期
 */
function extractDate(text: string): string | undefined {
  for (const pattern of datePatterns) {
    const match = text.match(pattern);
    if (match && match[1]) {
      const dateStr = match[1]
        .replace(/年|月/g, "-")
        .replace(/日/g, "")
        .replace(/\//g, "-");
      
      // 尝试解析日期
      try {
        const date = new Date(dateStr);
        if (!isNaN(date.getTime())) {
          return date.toISOString();
        }
      } catch {
        // 忽略解析错误
      }
    }
  }
  return undefined;
}

/**
 * 生成备注
 */
function generateNote(text: string, merchant?: string): string {
  // 清理文本，移除金额和日期等已提取的信息
  let note = text
    .replace(/\d+(?:\.\d{1,2})?\s*(?:元|块)/g, "")
    .replace(/[¥￥$]\s*\d+(?:\.\d{1,2})?/g, "")
    .replace(/\d{4}[-/年]\d{1,2}[-/月]\d{1,2}日?/g, "")
    .replace(/订单号[:：]\s*\w+/gi, "")
    .replace(/交易号[:：]\s*\w+/gi, "")
    .trim();
  
  // 限制长度
  if (note.length > 50) {
    note = note.substring(0, 50) + "...";
  }
  
  return note || (merchant ? `来自${merchant}` : "自动识别");
}

/**
 * 主识别函数
 */
export function recognizeOrder(text: string): RecognizedOrder | null {
  if (!text || text.trim().length < 3) {
    return null;
  }
  
  const trimmedText = text.trim();
  
  // 提取金额
  const amountResult = extractAmount(trimmedText);
  if (!amountResult) {
    return null;
  }
  
  // 识别类型
  const typeResult = recognizeType(trimmedText);
  
  // 识别分类
  const categoryResult = recognizeCategory(trimmedText, typeResult.type);
  
  // 提取商家
  const merchant = extractMerchant(trimmedText);
  
  // 提取日期
  const date = extractDate(trimmedText);
  
  // 生成备注
  const note = generateNote(trimmedText, merchant);
  
  // 计算总体置信度
  const confidence = (amountResult.confidence + typeResult.confidence + categoryResult.confidence) / 3;
  
  return {
    amount: amountResult.amount,
    type: typeResult.type,
    category: categoryResult.category,
    merchant,
    date,
    note,
    confidence: Math.round(confidence * 100) / 100,
  };
}

/**
 * 批量识别多个订单文本
 */
export function recognizeMultipleOrders(texts: string[]): RecognizedOrder[] {
  const results: RecognizedOrder[] = [];
  
  for (const text of texts) {
    const result = recognizeOrder(text);
    if (result) {
      results.push(result);
    }
  }
  
  return results;
}

/**
 * 从长文本中提取多个订单
 */
export function extractOrdersFromText(text: string): RecognizedOrder[] {
  // 按行分割
  const lines = text.split(/\n|\r\n/);
  const results: RecognizedOrder[] = [];
  
  for (const line of lines) {
    const trimmedLine = line.trim();
    if (trimmedLine.length > 5) {
      const result = recognizeOrder(trimmedLine);
      if (result && result.confidence > 0.5) {
        results.push(result);
      }
    }
  }
  
  return results;
}
