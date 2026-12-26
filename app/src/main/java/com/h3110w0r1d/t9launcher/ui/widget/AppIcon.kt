package com.h3110w0r1d.t9launcher.ui.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import com.h3110w0r1d.t9launcher.data.config.LocalAppConfig
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap
import com.h3110w0r1d.t9launcher.data.icon.IconKind

@Composable
fun AppIcon(
    icon: IconBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppConfig.current.appListStyle
    val cornerRadius = if (icon.kind == IconKind.PACK) style.iconPackCornerRadius else style.iconCornerRadius
    val clipped = modifier.aspectRatio(1f).clip(RoundedCornerShape(percent = cornerRadius))
    // 单色图标只缓存蒙版，切换主题时直接用当前配色绘制。
    val monochrome = icon.kind == IconKind.MONOCHROME
    Image(
        bitmap = remember(icon.bitmap) { icon.bitmap.asImageBitmap() },
        contentDescription = contentDescription,
        modifier = if (monochrome) clipped.background(colorScheme.primaryContainer) else clipped,
        colorFilter = if (monochrome) ColorFilter.tint(colorScheme.onPrimaryContainer) else null,
    )
}
