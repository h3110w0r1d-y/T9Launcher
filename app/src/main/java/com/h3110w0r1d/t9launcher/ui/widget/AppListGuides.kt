package com.h3110w0r1d.t9launcher.ui.widget

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object AppListGuideColors {
    val height = Color(0xFFEA526F)
    val icon = Color(0xFF3988F7)
    val name = Color(0xFF7CB342)
    val horizontal = Color(0xFF00AD9B)
    val vertical = Color(0xFFF59E0B)
    val row = Color(0xFFAA68E0)
}

// 仅标出图标容器内的边距，不把列中多余的空白算入左右边距。
internal fun Modifier.iconPaddingGuides(horizontal: Dp, vertical: Dp) = drawBehind {
    val x = horizontal.roundToPx().toFloat().coerceAtMost(size.width / 2f)
    val y = vertical.roundToPx().toFloat().coerceAtMost(size.height / 2f)
    val topBottom = AppListGuideColors.vertical.copy(alpha = 0.32f)
    val leftRight = AppListGuideColors.horizontal.copy(alpha = 0.32f)
    val band = Size(size.width, y)
    val side = Size(x, size.height - 2 * y)
    drawRect(topBottom, size = band)
    drawRect(topBottom, Offset(0f, size.height - y), band)
    drawRect(leftRight, Offset(0f, y), side)
    drawRect(leftRight, Offset(size.width - x, y), side)
}

// 高度标尺放在列表自带的 10 dp 留白中，避免挤占网格宽度。
internal fun Modifier.listHeightGuide() = drawBehind {
    val color = AppListGuideColors.height
    val x = 5.dp.toPx()
    val stroke = 1.5.dp.toPx()
    drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
    drawLine(color, Offset(0f, stroke / 2), Offset(2 * x, stroke / 2), stroke)
    drawLine(color, Offset(0f, size.height - stroke / 2), Offset(2 * x, size.height - stroke / 2), stroke)
}
