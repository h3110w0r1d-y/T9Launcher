package com.h3110w0r1d.t9launcher.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

object ImageUtil {
    fun monochromeBitmap(icon: AdaptiveIconDrawable, layer: Drawable, size: Int): Bitmap {
        // 让系统计算图层的安全区，单独绘制单色层。直接绘制父图标会填充不透明的黑底。
        icon.setBounds(0, 0, size, size)
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        layer.draw(Canvas(bitmap))
        return bitmap
    }

    fun drawable2IconBitmap(
        drawable: Drawable,
        size: Int,
        useSystemMask: Boolean = false,
        scale: Float = 1f,
    ): Bitmap {
        val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale, size / 2f, size / 2f)
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: size
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: size
        val fit = size.toFloat() / maxOf(width, height)
        val x = ((size - width * fit) / 2).roundToInt()
        val y = ((size - height * fit) / 2).roundToInt()
        drawable.setBounds(x, y, size - x, size - y)
        if (drawable is AdaptiveIconDrawable && !useSystemMask) {
            // 子图层以图标左上角为原点且包含额外边距，缩放时只绘制视口内的内容。
            canvas.translate(x.toFloat(), y.toFloat())
            canvas.clipRect(0, 0, drawable.bounds.width(), drawable.bounds.height())
            drawable.background?.draw(canvas)
            drawable.foreground?.draw(canvas)
        } else {
            drawable.draw(canvas)
        }
        return bitmap
    }

    fun composeIcon(
        original: Drawable,
        size: Int,
        scale: Float,
        background: Bitmap?,
        mask: Bitmap?,
        overlay: Bitmap?,
    ): Bitmap {
        val bitmap = drawable2IconBitmap(original, size, useSystemMask = mask == null, scale = scale)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        // ADW 蒙版的不透明部分擦除原图标，背景在擦除后补到下方，避免也被裁掉。
        if (mask != null) {
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            canvas.drawBitmap(mask, 0f, 0f, paint)
        }
        if (background != null) {
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
            canvas.drawBitmap(background, 0f, 0f, paint)
        }
        if (overlay != null) canvas.drawBitmap(overlay, 0f, 0f, null)
        return bitmap
    }
}
