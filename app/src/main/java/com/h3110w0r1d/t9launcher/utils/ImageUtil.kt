package com.h3110w0r1d.t9launcher.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

object ImageUtil {
    fun monochromeBitmap(icon: AdaptiveIconDrawable, layer: Drawable, size: Int): Bitmap {
        // 让系统计算图层的安全区，单独绘制单色层。直接绘制父图标会填充不透明的黑底。
        icon.setBounds(0, 0, size, size)
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.clipPath(icon.iconMask)
        layer.draw(canvas)
        return bitmap
    }

    fun drawable2IconBitmap(drawable: Drawable, size: Int): Bitmap {
        // 保留透明边缘和自适应图标的系统遮罩，避免异形图标出现白底。
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: size
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: size
        val scale = size.toFloat() / maxOf(width, height)
        val x = ((size - width * scale) / 2).roundToInt()
        val y = ((size - height * scale) / 2).roundToInt()
        drawable.setBounds(x, y, size - x, size - y)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }
}
