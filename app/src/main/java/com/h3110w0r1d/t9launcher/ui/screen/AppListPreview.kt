package com.h3110w0r1d.t9launcher.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.h3110w0r1d.t9launcher.R
import com.h3110w0r1d.t9launcher.data.config.AppListStyleConfig
import com.h3110w0r1d.t9launcher.data.config.LocalAppConfig
import com.h3110w0r1d.t9launcher.model.LocalGlobalViewModel
import com.h3110w0r1d.t9launcher.ui.widget.AppItem
import com.h3110w0r1d.t9launcher.ui.widget.AppListGuideColors
import com.h3110w0r1d.t9launcher.ui.widget.GuideDot
import com.h3110w0r1d.t9launcher.ui.widget.listHeightGuide

@Composable
internal fun AppListPreview(style: AppListStyleConfig) {
    val viewModel = LocalGlobalViewModel.current
    val apps by viewModel.previewAppList.collectAsState(initial = emptyList())
    val config = LocalAppConfig.current
    val fullScreen = config.theme.fullScreenEnabled
    var showGuides by rememberSaveable { mutableStateOf(true) }
    var listHeight by remember { mutableIntStateOf(0) }
    var iconWidth by remember { mutableIntStateOf(0) }
    var columnWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current.density
    val firstColumn = Modifier.onSizeChanged { columnWidth = it.width }
    val firstIcon = Modifier.onSizeChanged { iconWidth = it.width }
    val rowGuide = if (showGuides) Modifier.rowGuide(style.rowSpacing) else Modifier

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 横屏或列表过高时给滑条保留操作空间，图例独立于网格高度。
        val maxCardHeight = maxOf(maxHeight - 140.dp, maxHeight * 0.55f)
        val height = if (fullScreen) maxHeight * 0.4f else style.appListHeight.dp
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(max = maxCardHeight),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showGuides) {
                    PreviewLegend(
                        style = style,
                        height = if (fullScreen) stringResource(R.string.preview_auto) else (listHeight / density).dpText(),
                        iconSize = if (apps.isEmpty() || columnWidth == 0) "—" else (iconWidth / density).dpText(),
                        columnWidth = if (apps.isEmpty()) 0f else columnWidth / density,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(stringResource(R.string.preview_guides), modifier = Modifier.weight(1f))
                }
                IconToggleButton(checked = showGuides, onCheckedChange = { showGuides = it }) {
                    Icon(
                        if (showGuides) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(R.string.preview_guides),
                    )
                }
            }
            CompositionLocalProvider(LocalAppConfig provides config.copy(appListStyle = style)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(style.gridColumns),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(height)
                            .onSizeChanged { listHeight = it.height }
                            .then(if (showGuides) Modifier.listHeightGuide() else Modifier)
                            .padding(10.dp),
                ) {
                    items(apps.size, key = { apps[it].componentId() }) { index ->
                        val app = apps[index]
                        // 仅为预览区域加载待选图标，保存前不修改应用列表。
                        val icon = if (style.iconPack == config.appListStyle.iconPack) {
                            app.appIcon
                        } else {
                            produceState(app.appIcon, app, style.iconPack) {
                                value = viewModel.loadPreviewIcon(app, style.iconPack)
                            }.value
                        }
                        // 与首页保持相同的单元格约束。只取第一列，避免列宽分配的像素余数使读数跳动。
                        val measure = index % style.gridColumns == 0
                        Box(modifier = if (measure) rowGuide.then(firstColumn) else rowGuide) {
                            AppItem(
                                app = app,
                                icon = icon,
                                iconModifier = if (measure) firstIcon else Modifier,
                                showGuides = showGuides,
                            )
                        }
                    }
                }
            }
        }
    }
}

// 行间距是应用名称下方的留白，按单元格宽度绘制成连续色带。
private fun Modifier.rowGuide(spacing: Float) = drawBehind {
    val gap = spacing.dp.roundToPx().toFloat().coerceAtMost(size.height)
    drawRect(AppListGuideColors.row.copy(alpha = 0.3f), Offset(0f, size.height - gap), Size(size.width, gap))
}

@Composable
private fun PreviewLegend(
    style: AppListStyleConfig,
    height: String,
    iconSize: String,
    columnWidth: Float,
    modifier: Modifier,
) {
    // 列宽不足时，左右色带各自最多占据半列。
    val horizontal = if (columnWidth > 0) minOf(style.iconHorizonPadding, columnWidth / 2) else style.iconHorizonPadding
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.padding(end = 8.dp)) {
            LegendItem(AppListGuideColors.height, stringResource(R.string.preview_height), height)
            LegendItem(AppListGuideColors.icon, stringResource(R.string.preview_icon), iconSize)
        }
        Column(Modifier.padding(end = 8.dp)) {
            LegendItem(AppListGuideColors.horizontal, stringResource(R.string.preview_horizontal), horizontal.dpText())
            LegendItem(AppListGuideColors.vertical, stringResource(R.string.preview_vertical), style.iconVerticalPadding.dpText())
        }
        Column {
            LegendItem(AppListGuideColors.name, stringResource(R.string.preview_name), style.appNameSize.spText())
            LegendItem(AppListGuideColors.row, stringResource(R.string.preview_row), style.rowSpacing.dpText())
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GuideDot(color)
        Text("$label $value", style = MaterialTheme.typography.labelSmall)
    }
}
