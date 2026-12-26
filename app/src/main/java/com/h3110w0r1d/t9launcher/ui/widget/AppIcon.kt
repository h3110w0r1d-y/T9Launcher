package com.h3110w0r1d.t9launcher.ui.widget

import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import com.h3110w0r1d.t9launcher.data.config.LocalAppConfig
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap
import com.h3110w0r1d.t9launcher.data.icon.IconKind

// 图标包未指定额外圆角时，自适应图标沿用系统轮廓。归一化后可在不同尺寸间复用。
private val systemIconShape by lazy {
    val mask = AdaptiveIconDrawable(null, null).apply { setBounds(0, 0, 1, 1) }.iconMask.asComposePath()
    GenericShape { size, _ ->
        addPath(mask)
        transform(Matrix().apply { scale(size.width, size.height) })
    }
}

@Composable
fun AppIcon(
    icon: IconBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppConfig.current.appListStyle
    val packIcon = icon.kind == IconKind.PACK || icon.kind == IconKind.ADAPTIVE_PACK
    val cornerRadius = if (packIcon) style.iconPackCornerRadius else style.iconCornerRadius
    val shape = remember(icon.kind, cornerRadius, style.smoothIconCorners) {
        // 直角和圆形无需过渡曲线，其他半径沿用原有的边长百分比。
        when {
            icon.kind == IconKind.ADAPTIVE_PACK && cornerRadius == 0 -> systemIconShape
            style.smoothIconCorners && cornerRadius in 1..49 ->
                PolygonShape.rectangle(rounding = CornerRounding.fraction(cornerRadius / 100f, smoothing = 0.6f))
            else -> RoundedCornerShape(percent = cornerRadius)
        }
    }
    val clipped = modifier.aspectRatio(1f).clip(shape)
    // 单色图标只缓存蒙版，切换主题时直接用当前配色绘制。
    val monochrome = icon.kind == IconKind.MONOCHROME
    Image(
        bitmap = remember(icon.bitmap) { icon.bitmap.asImageBitmap() },
        contentDescription = contentDescription,
        modifier = if (monochrome) clipped.background(colorScheme.primaryContainer) else clipped,
        colorFilter = if (monochrome) ColorFilter.tint(colorScheme.onPrimaryContainer) else null,
    )
}
