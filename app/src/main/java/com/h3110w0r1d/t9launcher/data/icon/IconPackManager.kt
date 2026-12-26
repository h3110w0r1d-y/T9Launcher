package com.h3110w0r1d.t9launcher.data.icon

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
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

        fun loadPack(packageName: String): IconPack? {
            return try {
                val resources = context.packageManager.getResourcesForApplication(packageName)
                val icons = readAppFilter(resources, packageName)
                if (icons.isEmpty()) null else IconPack(resources, packageName, icons)
            } catch (_: Exception) {
                // 图标包可能已经卸载，或未提供可解析的静态映射。
                null
            }
        }

        private fun readAppFilter(
            resources: Resources,
            packageName: String,
        ): Map<String, String> {
            // res/xml 经打包后是二进制 XML，res/raw 和 assets 中则是原始文本。
            val xmlId = resources.getIdentifier("appfilter", "xml", packageName)
            if (xmlId != 0) {
                return resources.getXml(xmlId).use { parseItems(it) }
            }
            val rawId = resources.getIdentifier("appfilter", "raw", packageName)
            val stream = if (rawId != 0) resources.openRawResource(rawId) else resources.assets.open("appfilter.xml")
            return stream.use {
                val parser = Xml.newPullParser()
                parser.setInput(it, null)
                parseItems(parser)
            }
        }

        private fun parseItems(parser: XmlPullParser): Map<String, String> {
            val icons = mutableMapOf<String, String>()
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
                val component = parser.getAttributeValue(null, "component") ?: continue
                val drawable = parser.getAttributeValue(null, "drawable") ?: continue
                // 将包名/.MainActivity 等简写展开，与 AppInfo.componentId() 保持一致。
                val name = component.trim().removeSurrounding("ComponentInfo{", "}")
                val componentId = ComponentName.unflattenFromString(name)?.flattenToString() ?: continue
                icons[componentId] = drawable.trim().removePrefix("@")
            }
            return icons
        }
    }

class IconPack(
    private val resources: Resources,
    private val packageName: String,
    private val icons: Map<String, String>,
) {
    fun getIcon(componentId: String): Drawable? {
        val name = icons[componentId] ?: return null
        return try {
            val id = resources.getIdentifier(name, "drawable", packageName)
            if (id == 0) null else resources.getDrawable(id, null)
        } catch (_: RuntimeException) {
            // 单个资源损坏时只回退该应用的图标。
            null
        }
    }
}
