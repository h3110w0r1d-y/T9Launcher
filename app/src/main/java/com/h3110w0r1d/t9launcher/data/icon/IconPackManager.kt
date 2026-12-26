package com.h3110w0r1d.t9launcher.data.icon

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.Xml
import com.h3110w0r1d.t9launcher.utils.ImageUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import org.xmlpull.v1.XmlPullParser
import java.text.Collator
import javax.inject.Inject
import javax.inject.Singleton

const val THEMED_ICON_PACK = ":themed"

data class IconPackInfo(
    val packageName: String,
    val label: String,
)

@Singleton
class IconPackManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun installedPacks(): List<IconPackInfo> {
            val packageManager = context.packageManager
            val collator = Collator.getInstance()
            return listOf("org.adw.ActivityStarter.THEMES", "com.novalauncher.THEME")
                .flatMap { packageManager.queryIntentActivities(Intent(it), 0) }
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .map { IconPackInfo(it.packageName, it.loadLabel(packageManager).toString()) }
                .sortedWith { a, b -> collator.compare(a.label, b.label) }
        }

        fun loadPack(packageName: String, size: Int): IconPack? {
            return try {
                val resources = context.packageManager.getResourcesForApplication(packageName)
                // 有些图标包只提供通用合成规则，没有任何专属图标。
                IconPack(resources, packageName, size).apply { readAppFilter() }
            } catch (_: Exception) {
                // 图标包可能已经卸载，或未提供可解析的映射文件。
                null
            }
        }
    }

class IconPack internal constructor(
    private val resources: Resources,
    private val packageName: String,
    private val size: Int,
) {
    private val icons = mutableMapOf<String, String>()
    private val backgrounds = mutableListOf<Bitmap>()
    private val masks = mutableListOf<Bitmap>()
    private val overlays = mutableListOf<Bitmap>()
    private var scale = 1f

    internal fun readAppFilter() {
        // res/xml 经打包后是二进制 XML，res/raw 和 assets 中则是原始文本。
        val xmlId = resources.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            resources.getXml(xmlId).use { parse(it) }
            return
        }
        val rawId = resources.getIdentifier("appfilter", "raw", packageName)
        val stream = if (rawId != 0) resources.openRawResource(rawId) else resources.assets.open("appfilter.xml")
        stream.use {
            val parser = Xml.newPullParser()
            parser.setInput(it, null)
            parse(parser)
        }
    }

    private fun parse(parser: XmlPullParser) {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name.lowercase()) {
                "item" -> {
                    val component = parser.getAttributeValue(null, "component") ?: continue
                    val drawable = parser.getAttributeValue(null, "drawable") ?: continue
                    // 展开包名/.MainActivity 等简写，与 AppInfo.componentId() 保持一致。
                    val name = component.trim().removeSurrounding("ComponentInfo{", "}")
                    val componentId = ComponentName.unflattenFromString(name)?.flattenToString() ?: continue
                    icons[componentId] = drawable
                }
                "iconback" -> readLayers(parser, backgrounds)
                "iconmask" -> readLayers(parser, masks)
                "iconupon" -> readLayers(parser, overlays)
                "scale" -> {
                    val factor = parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: continue
                    if (factor.isFinite() && factor > 0f) scale = factor
                }
            }
        }
    }

    // 通用图层只绘制一次，预览和正式列表都可直接复用。
    private fun readLayers(parser: XmlPullParser, layers: MutableList<Bitmap>) {
        val images = (0 until parser.attributeCount)
            .filter { parser.getAttributeName(it).startsWith("img") }
            .sortedBy { parser.getAttributeName(it).removePrefix("img").toIntOrNull() ?: 0 }
        for (index in images) {
            val layer = loadBitmap(parser.getAttributeValue(index)) ?: continue
            layers.add(layer.bitmap)
        }
    }

    private fun loadBitmap(name: String): IconBitmap? {
        return try {
            val id = resources.getIdentifier(name.trim().removePrefix("@"), "drawable", packageName)
            if (id == 0) return null
            val drawable = resources.getDrawable(id, null)
            val kind = if (drawable is AdaptiveIconDrawable) IconKind.ADAPTIVE_PACK else IconKind.PACK
            IconBitmap(ImageUtil.drawable2IconBitmap(drawable, size), kind)
        } catch (_: RuntimeException) {
            // 单个资源缺失或无法绘制时，仍可使用其余图层。
            null
        }
    }

    fun getIcon(componentId: String): IconBitmap? = icons[componentId]?.let { loadBitmap(it) }

    fun createFallback(componentId: String, original: Drawable): Bitmap? {
        if (backgrounds.isEmpty() && masks.isEmpty() && overlays.isEmpty() && scale == 1f) return null

        // 使用稳定的组件哈希挑选 img1、img2 等变体，保证预览、重启和刷新后的外观一致。
        fun List<Bitmap>.variant(): Bitmap? =
            if (isEmpty()) null else this[Math.floorMod(componentId.hashCode(), this.size)]

        return ImageUtil.composeIcon(original, size, scale, backgrounds.variant(), masks.variant(), overlays.variant())
    }
}
