package com.h3110w0r1d.t9launcher.data.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.core.net.toUri
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AppInfo(
    val className: String,
    val packageName: String,
    var appName: String,
    var startCount: Int,
    val appIcon: IconBitmap,
    var isSystemApp: Boolean,
    var searchData: List<List<String>>,
) {
    var matchRate: Float = 0f
    private val _matchRange: MutableStateFlow<Pair<Int, Int>> = MutableStateFlow(Pair(0, 0))
    val matchRange: StateFlow<Pair<Int, Int>> = _matchRange
    private val _annotatedName: MutableStateFlow<AnnotatedString> =
        MutableStateFlow(
            androidx.compose.ui.text
                .AnnotatedString(appName),
        )
    val annotatedName: StateFlow<AnnotatedString> = _annotatedName

    fun setMatchRange(
        start: Int,
        end: Int,
    ) {
        if (start == 0 && end == 0) {
            return
        }
        _matchRange.value = Pair(start, end)
    }

    fun updateAnnotatedName(highlightColor: Color) {
        _annotatedName.value =
            buildAnnotatedString {
                for (i in searchData.indices) {
                    if (matchRange.value.first <= i && i < matchRange.value.second) {
                        withStyle(
                            style =
                                SpanStyle(
                                    color = highlightColor,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                        ) {
                            append(searchData[i].last())
                        }
                    } else {
                        append(searchData[i].last())
                    }
                }
            }
    }

    fun start(ctx: Context): Boolean {
        val componentName = ComponentName(packageName, className)
        val intent =
            Intent(Intent.ACTION_MAIN).apply {
                component = componentName
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        try {
            ctx.startActivity(intent)
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    fun detail(context: Context): Boolean {
        val intent =
            Intent().apply {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = "package:$packageName".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun uninstall(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_DELETE)
        intent.data = "package:$packageName".toUri()
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyPackageName(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("text", packageName)
        clipboard.setPrimaryClip(clip)
    }

    fun componentId(): String = "$packageName/$className"

    // 搜索会修改匹配区间，刷新图标和各个搜索会话都需要独立的匹配状态。
    fun copy(appIcon: IconBitmap = this.appIcon): AppInfo =
        AppInfo(className, packageName, appName, startCount, appIcon, isSystemApp, searchData)
}
