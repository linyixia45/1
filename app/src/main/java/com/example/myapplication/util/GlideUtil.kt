package com.example.myapplication.util

import android.content.Context
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CircleCrop
import com.bumptech.glide.request.RequestOptions

/**
 * Glide图片加载工具类
 */
object GlideUtil {

    /**
     * 加载网络图片
     */
    fun loadImage(context: Context, url: String, imageView: ImageView) {
        Glide.with(context)
            .load(url)
            .into(imageView)
    }

    /**
     * 加载本地图片
     */
    fun loadImage(context: Context, resourceId: Int, imageView: ImageView) {
        Glide.with(context)
            .load(resourceId)
            .into(imageView)
    }

    /**
     * 加载圆形图片
     */
    fun loadCircleImage(context: Context, url: String, imageView: ImageView) {
        Glide.with(context)
            .load(url)
            .apply(RequestOptions.bitmapTransform(CircleCrop()))
            .into(imageView)
    }

    /**
     * 加载圆形本地图片
     */
    fun loadCircleImage(context: Context, resourceId: Int, imageView: ImageView) {
        Glide.with(context)
            .load(resourceId)
            .apply(RequestOptions.bitmapTransform(CircleCrop()))
            .into(imageView)
    }

    /**
     * 加载图片并设置占位符
     */
    fun loadImageWithPlaceholder(
        context: Context,
        url: String,
        imageView: ImageView,
        placeholder: Int
    ) {
        Glide.with(context)
            .load(url)
            .placeholder(placeholder)
            .error(placeholder)
            .into(imageView)
    }
}
