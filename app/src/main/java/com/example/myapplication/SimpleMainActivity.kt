package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SimpleMainActivity : AppCompatActivity() {
    
    private lateinit var btnAdd: Button
    private lateinit var btnSettings: Button
    private lateinit var btnStatistics: Button
    private lateinit var tvStatus: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            // 创建简单的界面
            val layout = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(50, 50, 50, 50)
            }
            
            // 状态显示
            tvStatus = TextView(this).apply {
                text = "应用运行正常"
                textSize = 18f
                setPadding(0, 0, 0, 30)
            }
            layout.addView(tvStatus)
            
            // 添加按钮
            btnAdd = Button(this).apply {
                text = "添加记账"
                setPadding(0, 20, 0, 20)
            }
            layout.addView(btnAdd)
            
            // 设置按钮
            btnSettings = Button(this).apply {
                text = "设置"
                setPadding(0, 20, 0, 20)
            }
            layout.addView(btnSettings)
            
            // 统计按钮
            btnStatistics = Button(this).apply {
                text = "统计"
                setPadding(0, 20, 0, 20)
            }
            layout.addView(btnStatistics)
            
            setContentView(layout)
            
            // 设置点击事件
            setupClickListeners()
            
            Toast.makeText(this, "简单版本启动成功", Toast.LENGTH_SHORT).show()
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "初始化失败: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun setupClickListeners() {
        btnAdd.setOnClickListener {
            try {
                startActivity(Intent(this, MainActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "打开记账页面失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        
        btnSettings.setOnClickListener {
            try {
                startActivity(Intent(this, SettingsActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "打开设置页面失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        
        btnStatistics.setOnClickListener {
            try {
                startActivity(Intent(this, StatisticsActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "打开统计页面失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}