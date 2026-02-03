package com.example.myapplication

import android.app.Application
import android.util.Log
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.multidex.MultiDex

class MyApplication : Application() {

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        MultiDex.install(this)
    }

    override fun onCreate() {
        super.onCreate()
        setupCrashHandler()
    }

    private fun setupCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("AppCrash", "Application crashed", throwable)
            
            // 尝试显示 Toast (可能不成功，因为已经崩溃)
            try {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(applicationContext, "应用发生错误: ${throwable.message}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // 让默认处理器处理（通常是结束应用）
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
