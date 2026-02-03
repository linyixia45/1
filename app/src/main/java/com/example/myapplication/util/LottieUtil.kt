package com.example.myapplication.util

import android.content.Context
import com.airbnb.lottie.LottieAnimationView

/**
 * Lottie动画工具类
 */
object LottieUtil {

    /**
     * 播放动画
     */
    fun playAnimation(
        animationView: LottieAnimationView,
        animationName: String
    ) {
        animationView.setAnimation(animationName)
        animationView.playAnimation()
    }

    /**
     * 播放本地动画文件
     */
    fun playAnimation(
        animationView: LottieAnimationView,
        resourceId: Int
    ) {
        animationView.setAnimation(resourceId)
        animationView.playAnimation()
    }

    /**
     * 循环播放动画
     */
    fun playLoopAnimation(
        animationView: LottieAnimationView,
        animationName: String
    ) {
        animationView.setAnimation(animationName)
        animationView.loop(true)
        animationView.playAnimation()
    }

    /**
     * 暂停动画
     */
    fun pauseAnimation(animationView: LottieAnimationView) {
        animationView.pauseAnimation()
    }

    /**
     * 停止动画
     */
    fun stopAnimation(animationView: LottieAnimationView) {
        animationView.cancelAnimation()
    }

    /**
     * 设置动画进度
     */
    fun setAnimationProgress(
        animationView: LottieAnimationView,
        progress: Float
    ) {
        animationView.progress = progress
    }

    /**
     * 常用动画名称
     */
    object Animations {
        const val SUCCESS = "success.json"
        const val LOADING = "loading.json"
        const val ERROR = "error.json"
        const val EMPTY = "empty.json"
        const val PAYMENT = "payment.json"
        const val AD = "ad.json"
    }
}
