package com.example.myapplication

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class PaymentNotificationListener : NotificationListenerService() {

    private val targetPkgs = setOf(
        "com.tencent.mm",              // 微信
        "com.eg.android.AlipayGphone" // 支付宝
    )

    // 去重机制
    private var lastTransactionHash = 0
    private var lastTransactionTime = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (!targetPkgs.contains(pkg)) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = (extras.getCharSequence(Notification.EXTRA_TEXT) ?: "").toString()
        val subText = (extras.getCharSequence(Notification.EXTRA_SUB_TEXT) ?: "").toString()

        val parsed = PaymentParser.parse(pkg, title, text, subText) ?: return

        // 去重：检查是否在10秒内重复
        val transactionHash = "${parsed.type}${parsed.amount}${parsed.merchant}".hashCode()
        val now = System.currentTimeMillis()
        if (transactionHash == lastTransactionHash && now - lastTransactionTime < 10000) {
            return // 重复通知，忽略
        }

        lastTransactionHash = transactionHash
        lastTransactionTime = now

        // 检查置信度，低置信度的不处理
        if (parsed.confidence < 0.5f) {
            return
        }

        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val nowFormatted = LocalDateTime.now().format(formatter)

        val intent = Intent(ACTION_NEW_TRANSACTION).apply {
            putExtra("id", System.currentTimeMillis().toString())
            putExtra("type", if (parsed.type == TransactionType.INCOME) "income" else "expense")
            putExtra("amount", parsed.amount)
            putExtra("category", parsed.category)
            putExtra("date", nowFormatted)
            putExtra("note", parsed.note)
            setPackage(packageName)
        }
        sendBroadcast(intent)
        
        // 更新统计
        updateStatistics(parsed.amount, parsed.type)
    }

    private fun updateStatistics(amount: Double, type: TransactionType) {
        val prefs = getSharedPreferences("statistics", MODE_PRIVATE)
        val editor = prefs.edit()

        // 更新总交易记录数
        val totalTransactions = prefs.getInt("total_transactions", 0)
        editor.putInt("total_transactions", totalTransactions + 1)

        // 更新总交易金额
        val totalAmount = prefs.getFloat("total_amount", 0f)
        editor.putFloat("total_amount", totalAmount + amount.toFloat())

        // 更新微信/支付宝识别数
        if (type == TransactionType.EXPENSE) {
            val recognized = prefs.getInt("payment_recognized", 0)
            editor.putInt("payment_recognized", recognized + 1)
        }

        editor.apply()
    }

    companion object {
        const val ACTION_NEW_TRANSACTION = "com.example.myapplication.ACTION_NEW_TRANSACTION"
    }
}
