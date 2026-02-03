package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.widget.Toolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var switchSimpleMode: SwitchCompat
    private lateinit var switchAutoRecord: SwitchCompat
    private lateinit var switchSkipAd: SwitchCompat
    private lateinit var toolbar: Toolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        initViews()
        setupToolbar()
        loadSettings()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        // 每次返回时重新检查无障碍服务状态
        updateSwitchStates()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        switchSimpleMode = findViewById(R.id.switchSimpleMode)
        switchAutoRecord = findViewById(R.id.switchAutoRecord)
        switchSkipAd = findViewById(R.id.switchSkipAd)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "设置"
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        switchSimpleMode.isChecked = prefs.getBoolean("simple_mode", false)
        switchAutoRecord.isChecked = prefs.getBoolean("auto_record", true)
        switchSkipAd.isChecked = prefs.getBoolean("skip_ad", true)
        updateUIForSimpleMode()
    }

    private fun updateSwitchStates() {
        // 更新无障碍服务开关状态（根据实际服务状态）
        // 注意：无障碍服务开关应该显示实际状态，但不能直接控制
        // 因为无障碍服务需要在系统设置中开启
    }

    private fun setupListeners() {
        switchSimpleMode.setOnCheckedChangeListener { _, isChecked ->
            saveSetting("simple_mode", isChecked)
            updateUIForSimpleMode()
            
            if (isChecked) {
                Toast.makeText(this, "已切换到简单模式", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "已切换到完整模式", Toast.LENGTH_SHORT).show()
            }
        }

        switchAutoRecord.setOnCheckedChangeListener { _, isChecked ->
            saveSetting("auto_record", isChecked)
            
            if (isChecked && !isAccessibilityServiceEnabled()) {
                showAccessibilityDialog()
            }
        }

        switchSkipAd.setOnCheckedChangeListener { _, isChecked ->
            saveSetting("skip_ad", isChecked)
            
            if (isChecked && !isAccessibilityServiceEnabled()) {
                showAccessibilityDialog()
            }
        }
    }

    private fun updateUIForSimpleMode() {
        val isSimpleMode = switchSimpleMode.isChecked
        
        findViewById<com.google.android.material.card.MaterialCardView>(R.id.cardAdvancedSettings)?.visibility = 
            if (isSimpleMode) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun saveSetting(key: String, value: Boolean) {
        getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, value)
            .apply()
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        try {
            val enabledServices = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices.contains(packageName)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    private fun showAccessibilityDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("需要开启无障碍服务")
            .setMessage("智能功能需要无障碍服务权限才能工作。请到系统设置中开启。")
            .setPositiveButton("去设置") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (e: Exception) {
                    Toast.makeText(this, "无法打开设置页面", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消") { _, _ ->
                // 取消时关闭开关
                switchAutoRecord.isChecked = false
                switchSkipAd.isChecked = false
            }
            .setCancelable(false)
            .show()
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, SettingsActivity::class.java))
        }
    }
}
