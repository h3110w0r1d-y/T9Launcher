package com.h3110w0r1d.t9launcher.data.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.AtomicFile
import com.h3110w0r1d.t9launcher.utils.ImageUtil
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

enum class IconKind {
    DEFAULT,
    PACK,
    MONOCHROME,
}

class IconBitmap(val bitmap: Bitmap, val kind: IconKind)

class IconManager(
    private val context: Context,
    private val iconPackManager: IconPackManager,
) {
    private data class Entry(val icon: IconBitmap, val updatedAt: Long)

    private inner class Source(val name: String, updatedAt: Long) {
        // 启动时一次载入所有图标，按显示密度限制位图尺寸，避免大图标包占用过多内存。
        val size = (context.resources.displayMetrics.density * 64).roundToInt().coerceAtMost(192)
        private val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val cacheKey = "v2|$name|$updatedAt|$size|$nightMode"
        val pack by lazy {
            if (name.isEmpty() || name == THEMED_ICON_PACK) null else iconPackManager.loadPack(name)
        }
    }

    private val file = AtomicFile(File(context.filesDir, "packed_icons.bin"))
    private val icons = HashMap<String, Entry>()
    private var isChanged = false
    private var source: Source? = null
    private var lastSource: Source? = null
    val selectedPack: String? get() = source?.name

    // 可见预览项并发请求时共享同一份映射，保存后也无需再次解析。
    @Synchronized
    private fun resolveSource(name: String, force: Boolean = false): Source {
        val next = when (name) {
            "" -> Source("", 0)
            THEMED_ICON_PACK -> Source(if (Build.VERSION.SDK_INT >= 33) name else "", 0)
            else -> try {
                Source(name, context.packageManager.getPackageInfo(name, 0).lastUpdateTime)
            } catch (_: PackageManager.NameNotFoundException) {
                Source("", 0)
            }
        }
        if (!force) lastSource?.takeIf { it.cacheKey == next.cacheKey }?.let { return it }
        lastSource = next
        return next
    }

    // 正式缓存的切换、读写由 AppRepository 串行处理，预览只复用解析结果。
    fun selectPack(name: String, force: Boolean = false): Boolean {
        val next = resolveSource(name, force)
        if (!force && next.cacheKey == source?.cacheKey) return false
        val firstLoad = source == null
        source = next
        icons.clear()
        isChanged = true
        if (firstLoad && !force) loadAllIcons(next.cacheKey)
        return true
    }

    fun installedPacks(): List<IconPackInfo> = iconPackManager.installedPacks()

    fun previewIcon(component: ComponentName, name: String): IconBitmap =
        renderIcon(resolveSource(name), component.flattenToString()) {
            context.packageManager.getActivityIcon(component)
        }

    fun cachedIcon(componentId: String): IconBitmap? = icons[componentId]?.icon

    fun loadIcon(componentId: String, updatedAt: Long, original: () -> Drawable): IconBitmap {
        val cached = icons[componentId]
        if (cached != null && cached.updatedAt == updatedAt) return cached.icon

        val icon = renderIcon(requireNotNull(source), componentId, original)
        icons[componentId] = Entry(icon, updatedAt)
        isChanged = true
        return icon
    }

    private fun renderIcon(source: Source, componentId: String, original: () -> Drawable): IconBitmap {
        val packed = source.pack?.getIcon(componentId)
        if (packed != null) {
            try {
                return IconBitmap(ImageUtil.drawable2IconBitmap(packed, source.size), IconKind.PACK)
            } catch (_: RuntimeException) {
                // 部分图标资源能加载但无法在位图画布上绘制，改用应用原图标。
            }
        }
        val drawable = try {
            original()
        } catch (_: PackageManager.NameNotFoundException) {
            context.packageManager.defaultActivityIcon
        }
        if (source.name == THEMED_ICON_PACK && Build.VERSION.SDK_INT >= 33 && drawable is AdaptiveIconDrawable) {
            drawable.monochrome?.let { layer ->
                val mask = ImageUtil.monochromeBitmap(drawable, layer, source.size)
                return IconBitmap(mask, IconKind.MONOCHROME)
            }
        }
        return IconBitmap(ImageUtil.drawable2IconBitmap(drawable, source.size), IconKind.DEFAULT)
    }

    fun deleteIcon(packageName: String, className: String) {
        if (icons.remove("$packageName/$className") != null) isChanged = true
    }

    // 文件头记录图标来源，每条记录保存应用更新时间、图标类型和 PNG 数据。
    private fun loadAllIcons(key: String) {
        if (!file.baseFile.exists()) return
        try {
            DataInputStream(file.openRead().buffered()).use { input ->
                if (input.readUTF() != key) return
                val fileSize = file.baseFile.length()
                repeat(input.readInt()) {
                    val componentId = input.readUTF()
                    val updatedAt = input.readLong()
                    val kind = IconKind.entries[input.readUnsignedByte()]
                    val length = input.readInt()
                    if (length <= 0 || length > fileSize) throw IOException()
                    val bytes = ByteArray(length)
                    input.readFully(bytes)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, length) ?: return@repeat
                    icons[componentId] = Entry(IconBitmap(bitmap, kind), updatedAt)
                }
            }
            isChanged = false
        } catch (_: Exception) {
            // 旧格式或不完整的缓存由应用列表同步时重建。
            icons.clear()
        }
    }

    fun saveIconsToFile() {
        if (!isChanged) return
        val key = source?.cacheKey ?: return
        val stream = try {
            file.startWrite()
        } catch (_: IOException) {
            return
        }
        try {
            val out = DataOutputStream(stream.buffered())
            out.writeUTF(key)
            out.writeInt(icons.size)
            val bytes = ByteArrayOutputStream()
            for ((componentId, entry) in icons) {
                out.writeUTF(componentId)
                out.writeLong(entry.updatedAt)
                out.writeByte(entry.icon.kind.ordinal)
                bytes.reset()
                if (!entry.icon.bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes)) throw IOException()
                out.writeInt(bytes.size())
                bytes.writeTo(out)
            }
            out.flush()
            file.finishWrite(stream)
            isChanged = false
        } catch (_: IOException) {
            // 保留内存图标，后续刷新时重试写入。
            file.failWrite(stream)
        }
    }
}
