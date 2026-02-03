package com.example.myapplication.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import com.example.myapplication.R
import com.example.myapplication.learning.SelfLearningManager

/**
 * 反馈悬浮窗服务
 * 允许用户手动点击广告跳过位置，系统记录并学习
 */
class FeedbackService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var selfLearningManager: SelfLearningManager
    private var isLearningMode = false

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        selfLearningManager = SelfLearningManager(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupFloatingView()
    }

    private fun setupFloatingView() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.layout_feedback_fab, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 0
        params.y = 100

        val fab = floatingView.findViewById<ImageView>(R.id.fabFeedback)
        
        // 拖拽逻辑
        fab.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var isClick = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isClick = true
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val diffX = (event.rawX - initialTouchX).toInt()
                        val diffY = (event.rawY - initialTouchY).toInt()
                        
                        // 增加点击判定阈值到 30px
                        if (isClick && Math.abs(diffX) < 30 && Math.abs(diffY) < 30) {
                            // 点击事件
                            toggleLearningMode()
                        }
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val diffX = (event.rawX - initialTouchX).toInt()
                        val diffY = (event.rawY - initialTouchY).toInt()
                        if (Math.abs(diffX) > 30 || Math.abs(diffY) > 30) {
                             isClick = false
                        }
                        
                        params.x = initialX + diffX
                        params.y = initialY + diffY
                        windowManager.updateViewLayout(floatingView, params)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(floatingView, params)
    }

    private fun toggleLearningMode() {
        isLearningMode = !isLearningMode
        if (isLearningMode) {
            Toast.makeText(this, "学习模式开启：请点击广告跳过按钮", Toast.LENGTH_LONG).show()
            enableFullScreenTouchListener()
        } else {
            Toast.makeText(this, "学习模式关闭", Toast.LENGTH_SHORT).show()
            disableFullScreenTouchListener()
        }
    }

    private var touchOverlay: View? = null

    private fun enableFullScreenTouchListener() {
        if (touchOverlay != null) return

        touchOverlay = View(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        touchOverlay?.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                // 记录点击位置
                val x = event.rawX.toInt()
                val y = event.rawY.toInt()
                
                // 尝试从 SmartAccessibilityService 获取当前应用信息
                val accService = SmartAccessibilityService.instance
                val (pkg, act) = if (accService != null) {
                    accService.getCurrentAppInfo()
                } else {
                    Pair("unknown.pkg", "UnknownActivity")
                }
                
                // 尝试获取 View ID
                val viewId = accService?.findViewIdAt(x, y)
                
                if (pkg.isNotEmpty() && pkg != "unknown.pkg") {
                    // 学习
                    selfLearningManager.learnFromUserClick(
                        pkg,
                        act,
                        x,
                        y,
                        resources.displayMetrics.widthPixels,
                        resources.displayMetrics.heightPixels,
                        viewId // 传入 View ID
                    )
                    Toast.makeText(this, "已学习规则: $pkg" + if(viewId != null) " (ID匹配)" else " (坐标匹配)", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "未检测到前台应用，请确保开启无障碍服务", Toast.LENGTH_LONG).show()
                }
                
                // 退出学习模式，移除全屏覆盖，允许用户正常操作
                toggleLearningMode()
            }
            false // 允许事件穿透（但在Overlay层实际上拦截了，需要设计好）
            // 这里为了简单，我们拦截了Down事件记录位置，然后移除Overlay
            true 
        }

        windowManager.addView(touchOverlay, params)
    }

    private fun disableFullScreenTouchListener() {
        if (touchOverlay != null) {
            windowManager.removeView(touchOverlay)
            touchOverlay = null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) windowManager.removeView(floatingView)
        disableFullScreenTouchListener()
    }
}
