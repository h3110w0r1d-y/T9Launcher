package com.h3110w0r1d.t9launcher.data.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.core.database.sqlite.transaction
import com.h3110w0r1d.t9launcher.data.config.AppConfigManager
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap
import com.h3110w0r1d.t9launcher.data.icon.IconManager
import com.h3110w0r1d.t9launcher.data.icon.IconPackInfo
import com.h3110w0r1d.t9launcher.utils.DBHelper
import com.h3110w0r1d.t9launcher.utils.PinyinUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.Collator
import java.util.Locale
import kotlin.collections.mutableListOf

class AppRepository(
    private val context: Context,
    private val dbHelper: DBHelper,
    private val pinyinUtil: PinyinUtil,
    private val iconManager: IconManager,
    private val configManager: AppConfigManager,
) {
    private val table = "T_AppInfo"
    private val startRecordTable = "T_AppStartRecord"
    private val recentStartWindowMillis = 7L * 24 * 60 * 60 * 1000
    private val updateMutex = Mutex()

    private val _appList = MutableStateFlow<List<AppInfo>>(listOf())
    val appList: StateFlow<List<AppInfo>> = _appList.asStateFlow()

    private val _appMap = MutableStateFlow<HashMap<String, AppInfo>>(HashMap())
    val appMap: StateFlow<HashMap<String, AppInfo>> = _appMap.asStateFlow()

    // 排序相关
    private val collator: Collator = Collator.getInstance(Locale.CHINA)

    // 主页、悬浮窗和安装广播共用同一份列表和图标文件，避免并发刷新覆盖新图标。
    private suspend fun updateData(block: suspend () -> Unit) =
        withContext(Dispatchers.IO) { updateMutex.withLock { block() } }

    suspend fun loadIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) { iconManager.installedPacks() }

    suspend fun loadPreviewIcon(app: AppInfo, iconPack: String): IconBitmap =
        withContext(Dispatchers.IO) {
            iconManager.previewIcon(ComponentName(app.packageName, app.className), iconPack)
        }

    private suspend fun selectIconPack(force: Boolean = false): Boolean {
        val name = configManager.appConfig.first { it.isConfigInitialized }.appListStyle.iconPack
        val changed = iconManager.selectPack(name, force)
        if (iconManager.selectedPack != name) configManager.resetIconPackIfSelected(name)
        return changed
    }

    private fun loadComponentIcon(packageName: String, className: String): IconBitmap {
        val pm = context.packageManager
        val updatedAt = try {
            pm.getPackageInfo(packageName, 0).lastUpdateTime
        } catch (_: PackageManager.NameNotFoundException) {
            0L
        }
        return iconManager.loadIcon("$packageName/$className", updatedAt) {
            pm.getActivityIcon(ComponentName(packageName, className))
        }
    }

    // 只换图标时复用拼音和启动记录，全部准备好再替换搜索和快捷键的数据。
    private fun publishApps(apps: List<AppInfo>, reloadIcons: Boolean = false) {
        val result = if (reloadIcons) {
            apps.map { app -> app.copy(loadComponentIcon(app.packageName, app.className)) }
        } else {
            apps
        }
        _appMap.value = result.associateByTo(HashMap()) { it.componentId() }
        _appList.value = sortAppList(result)
    }

    suspend fun refreshIconsIfNeeded() = updateData {
        if (_appList.value.isNotEmpty() && selectIconPack()) {
            publishApps(_appList.value, reloadIcons = true)
            iconManager.saveIconsToFile()
        }
    }

    /**
     * 对应用列表进行排序
     */
    private fun sortAppList(appList: List<AppInfo>): List<AppInfo> {
        val sortedList = appList.toMutableList()
        sortedList.sortWith(
            compareByDescending<AppInfo> { it.startCount }
                .thenBy(collator) { it.appName },
        )
        return sortedList
    }

    private fun recentStartCutoff(): Long = System.currentTimeMillis() - recentStartWindowMillis

    private fun pruneOldStartRecords() {
        val db = dbHelper.writableDatabase
        db.delete(
            startRecordTable,
            "startedAt < ?",
            arrayOf(recentStartCutoff().toString()),
        )
    }

    // 直接按启动组件统计，应用更新或重装时即使应用表中已没有旧条目，也能恢复近 7 天的次数。
    private fun queryRecentStartCounts(packageName: String? = null): Map<String, Int> {
        val cutoff = recentStartCutoff().toString()
        val packageFilter = if (packageName == null) "" else "AND packageName = ?"
        val args = if (packageName == null) arrayOf(cutoff) else arrayOf(cutoff, packageName)
        val counts = HashMap<String, Int>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT className, packageName, COUNT(*) AS recentStartCount
            FROM $startRecordTable
            WHERE startedAt >= ? $packageFilter
            GROUP BY className, packageName
            """.trimIndent(),
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                counts["${cursor.getString(1)}/${cursor.getString(0)}"] = cursor.getInt(2)
            }
        }
        return counts
    }

    private fun deleteApp(
        packageName: String,
        className: String,
    ) {
        val db = dbHelper.writableDatabase
        db.delete(
            table,
            "packageName = ? AND className = ?",
            arrayOf(packageName, className),
        )
        // 卸载只清理应用信息和图标，启动记录统一由 7 天滚动窗口清理。
        iconManager.deleteIcon(packageName, className)
    }

    private fun insertOrUpdate(insertOrUpdateList: List<List<Any>>) {
        val db = dbHelper.writableDatabase
        val upsertSql = (
            "INSERT INTO $table (" +
                "className," +
                "packageName," +
                "appName," +
                "isSystemApp," +
                "searchData" +
                ") VALUES (?,?,?,?,?) " +
                "ON CONFLICT(className, packageName) DO UPDATE SET " +
                "packageName=EXCLUDED.packageName," +
                "appName=EXCLUDED.appName," +
                "isSystemApp=EXCLUDED.isSystemApp," +
                "searchData=EXCLUDED.searchData;"
        )
        val statement = db.compileStatement(upsertSql)
        db.transaction {
            try {
                for (row in insertOrUpdateList) {
                    statement.clearBindings()
                    statement.bindString(1, row[0] as String)
                    statement.bindString(2, row[1] as String)
                    statement.bindString(3, row[2] as String)
                    statement.bindLong(4, if (row[3] as Boolean) 1 else 0)
                    statement.bindString(5, row[4] as String)
                    statement.executeInsert()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        statement.close()
    }

    /**
     * 处理单个resolveInfo的通用函数
     * @param resolveInfo 要处理的resolveInfo
     * @param packageManager PackageManager实例
     * @param startCounts 启动次数映射，用于获取现有应用近7天的启动次数
     * @return 处理结果，包含AppInfo和数据库插入数据，如果跳过则返回null
     */
    private fun processResolveInfo(
        resolveInfo: ResolveInfo,
        packageManager: PackageManager,
        startCounts: Map<String, Int>,
    ): ProcessResult? {
        val activityInfo = resolveInfo.activityInfo
        val packageName = activityInfo.packageName
        val className = activityInfo.name
        val componentId = "$packageName/$className"

        val packageInfo: PackageInfo
        try {
            packageInfo = packageManager.getPackageInfo(packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            return null
        }

        val appName = resolveInfo.loadLabel(packageManager).toString()
        val appIcon = iconManager.loadIcon(componentId, packageInfo.lastUpdateTime) {
            resolveInfo.loadIcon(packageManager)
        }

        val searchData = pinyinUtil.getPinYin(appName)
        val applicationInfo = packageInfo.applicationInfo
        val isSystemApp = (applicationInfo!!.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val searchDataJson = Json.encodeToString<List<List<String>>>(searchData)

        // 确定启动次数
        val startCount = startCounts[componentId] ?: 0

        val appInfo =
            AppInfo(
                className,
                packageName,
                appName,
                startCount,
                appIcon,
                isSystemApp,
                searchData,
            )

        val insertData: List<Any> =
            listOf(
                className,
                packageName,
                appName,
                isSystemApp,
                searchDataJson,
            )

        return ProcessResult(appInfo, insertData)
    }

    /**
     * 处理resolveInfo的结果数据类
     */
    private data class ProcessResult(
        val appInfo: AppInfo,
        val insertData: List<Any>,
    )

    suspend fun loadAllApps() =
        updateData {
            if (_appList.value.isNotEmpty()) return@updateData
            pruneOldStartRecords()
            selectIconPack()
            val result = mutableListOf<AppInfo>()
            val startCounts = queryRecentStartCounts()
            val cursor = dbHelper.readableDatabase.rawQuery(
                "SELECT className, packageName, appName, isSystemApp, searchData FROM $table",
                null,
            )

            while (cursor.moveToNext()) {
                val className = cursor.getString(0)
                val packageName = cursor.getString(1)
                val componentId = "$packageName/$className"
                val appName = cursor.getString(2)
                val startCount = startCounts[componentId] ?: 0
                val isSystemApp = cursor.getInt(3) == 1
                val searchDataJson = cursor.getString(4)
                val appIcon = iconManager.cachedIcon(componentId) ?: loadComponentIcon(packageName, className)
                var searchData: List<List<String>>
                try {
                    searchData = Json.decodeFromString<List<List<String>>>(searchDataJson)
                } catch (e: Exception) {
                    e.printStackTrace()
                    continue
                }
                val appInfo =
                    AppInfo(
                        className,
                        packageName,
                        appName,
                        startCount,
                        appIcon,
                        isSystemApp,
                        searchData,
                    )
                result.add(appInfo)
            }
            cursor.close()

            publishApps(result)
        }

    suspend fun refreshRecentStartCounts() =
        updateData {
            val currentAppList = _appList.value
            if (currentAppList.isEmpty()) {
                return@updateData
            }

            pruneOldStartRecords()
            val recentStartCounts = queryRecentStartCounts()

            currentAppList.forEach { app ->
                app.startCount = recentStartCounts[app.componentId()] ?: 0
            }
            _appList.value = sortAppList(currentAppList)
        }

    suspend fun updateAppInfo(updateIcon: Boolean = false) =
        updateData {
            selectIconPack(force = updateIcon)
            pruneOldStartRecords()
            val componentIds = mutableSetOf<String>()
            val packageManager = context.packageManager
            val resolveInfoList =
                packageManager.queryIntentActivities(
                    Intent(
                        Intent.ACTION_MAIN,
                        null,
                    ).addCategory(Intent.CATEGORY_LAUNCHER),
                    0,
                )
            for (resolveInfo in resolveInfoList) {
                val activityInfo = resolveInfo.activityInfo
                val componentId = "${activityInfo.packageName}/${activityInfo.name}"
                componentIds.add(componentId)
            }
            val cursor = dbHelper.readableDatabase.rawQuery("SELECT className, packageName FROM $table", null)
            val needRemove = mutableListOf<Array<String>>()
            val startCounts = queryRecentStartCounts()
            while (cursor.moveToNext()) {
                val className = cursor.getString(0)
                val packageName = cursor.getString(1)
                val componentId = "$packageName/$className"
                if (!componentIds.contains(componentId)) {
                    needRemove.add(arrayOf(packageName, className))
                    continue
                }
            }
            cursor.close()

            // 删除已卸载的包
            for (name in needRemove) {
                deleteApp(name[0], name[1])
            }

            val result = resolveInfoList.mapNotNull { processResolveInfo(it, packageManager, startCounts) }
            publishApps(result.map { it.appInfo })
            insertOrUpdate(result.map { it.insertData })
            iconManager.saveIconsToFile()
        }

    fun recordStart(app: AppInfo) {
        val packageName = app.packageName
        val className = app.className
        val db = dbHelper.writableDatabase
        try {
            db.execSQL(
                "INSERT INTO $startRecordTable (packageName, className, startedAt) VALUES (?, ?, ?)",
                arrayOf<Any>(
                    packageName,
                    className,
                    System.currentTimeMillis(),
                ),
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 以系统当前的启动入口为准，统一处理安装、更新、卸载及更新后入口变更。
    suspend fun syncPackage(packageName: String) = updateData {
        // 图标包可以没有启动入口，必须先检查当前图标来源是否变化。
        if (_appList.value.isEmpty()) return@updateData
        val packChanged = selectIconPack(force = packageName == iconManager.selectedPack)

        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
        val activities = pm.queryIntentActivities(intent, 0)
        val startCounts = queryRecentStartCounts(packageName)
        val updated = activities.mapNotNull { processResolveInfo(it, pm, startCounts) }
        val oldApps = _appList.value.filter { it.packageName == packageName }
        val newIds = updated.map { it.appInfo.componentId() }.toSet()
        for (app in oldApps) {
            if (app.componentId() !in newIds) deleteApp(packageName, app.className)
        }
        if (updated.isNotEmpty()) insertOrUpdate(updated.map { it.insertData })
        if (packChanged || oldApps.isNotEmpty() || updated.isNotEmpty()) {
            val apps = _appList.value.filterNot { it.packageName == packageName } + updated.map { it.appInfo }
            publishApps(apps, reloadIcons = packChanged)
        }
        iconManager.saveIconsToFile()
    }
}
