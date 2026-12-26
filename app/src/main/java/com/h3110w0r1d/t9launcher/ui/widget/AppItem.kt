package com.h3110w0r1d.t9launcher.ui.widget

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.h3110w0r1d.t9launcher.data.app.AppInfo
import com.h3110w0r1d.t9launcher.data.config.LocalAppConfig
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppItem(
    app: AppInfo,
    icon: IconBitmap = app.appIcon,
    iconModifier: Modifier = Modifier,
    showGuides: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: ((Offset) -> Unit)? = null,
) {
    val appConfig = LocalAppConfig.current
    val style = appConfig.appListStyle
    val annotatedName by app.annotatedName.collectAsState()
    val matchRange by app.matchRange.collectAsState()
    val highlightColor = colorScheme.primary
    app.updateAnnotatedName(highlightColor)
    LaunchedEffect(matchRange) {
        app.updateAnnotatedName(highlightColor)
    }

    // 只读预览直接跟随滑条，避免缩放和尺寸动画让标注与内容错位。
    val itemModifier = if (onClick == null && onLongPress == null) {
        Modifier
    } else {
        val currentOnClick by rememberUpdatedState(onClick)
        val currentOnLongPress by rememberUpdatedState(onLongPress)
        var scaleTarget by remember { mutableFloatStateOf(1f) }
        val scaleState by animateFloatAsState(targetValue = scaleTarget, label = "AppItemScale")
        Modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        scaleTarget = 1.1f
                        currentOnLongPress?.invoke(it)
                    },
                    onPress = {
                        scaleTarget = 0.9f
                        try {
                            awaitRelease()
                        } catch (_: Exception) {
                            // 长按成功，这里不做处理
                        }
                        scaleTarget = 1f
                    },
                    onTap = { currentOnClick?.invoke() },
                )
            }.scale(scaleState)
            .animateContentSize()
    }
    // 固定使用网格列宽，避免水平边距较小时，名称长短带动图标中心偏移。
    Column(
        modifier = Modifier.fillMaxWidth().then(itemModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val horizontal = style.iconHorizonPadding.dp
        val vertical = style.iconVerticalPadding.dp
        val paddingGuides = if (showGuides) Modifier.iconPaddingGuides(horizontal, vertical) else Modifier
        Box(modifier = paddingGuides.padding(horizontal = horizontal, vertical = vertical)) {
            AppIcon(
                icon = icon,
                contentDescription = app.appName,
                modifier =
                    iconModifier
                        .width(style.iconSize.dp)
                        .then(if (showGuides) Modifier.border(1.dp, AppListGuideColors.icon) else Modifier),
            )
        }
        Text(
            text = if (appConfig.search.highlightSearchResultEnabled) annotatedName else AnnotatedString(app.appName),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = style.appNameSize.sp,
            lineHeight = (style.appNameSize * 1.2).sp,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = style.rowSpacing.dp)
                    .padding(horizontal = 4.dp)
                    .then(if (showGuides) Modifier.background(AppListGuideColors.name.copy(alpha = 0.24f)) else Modifier),
        )
    }
}
