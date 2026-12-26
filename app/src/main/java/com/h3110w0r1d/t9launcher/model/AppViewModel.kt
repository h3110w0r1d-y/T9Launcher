package com.h3110w0r1d.t9launcher.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.h3110w0r1d.t9launcher.data.app.AppInfo
import com.h3110w0r1d.t9launcher.data.app.AppRepository
import com.h3110w0r1d.t9launcher.data.config.AppConfig
import com.h3110w0r1d.t9launcher.data.config.AppConfigManager
import com.h3110w0r1d.t9launcher.data.config.AppListStyleConfig
import com.h3110w0r1d.t9launcher.data.config.KeyboardStyleConfig
import com.h3110w0r1d.t9launcher.data.config.SearchConfig
import com.h3110w0r1d.t9launcher.data.config.SearchSortPriority
import com.h3110w0r1d.t9launcher.data.config.ThemeConfig
import com.h3110w0r1d.t9launcher.data.icon.IconBitmap
import com.h3110w0r1d.t9launcher.data.icon.IconPackInfo
import com.h3110w0r1d.t9launcher.utils.PinyinUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        private val appRepository: AppRepository,
        private val configManager: AppConfigManager,
        private val pinyinUtil: PinyinUtil,
    ) : ViewModel() {
        var searchText by mutableStateOf("")
            private set
        private var isLoadingAppList: Boolean = false
        private var isAppListListenerStarted: Boolean = false

        val appConfig: StateFlow<AppConfig> = configManager.appConfig

        val appMap: StateFlow<HashMap<String, AppInfo>> = appRepository.appMap
        private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(true)
        val isLoading: StateFlow<Boolean> = _isLoading
        private val _isRefreshing: MutableStateFlow<Boolean> = MutableStateFlow(false)
        val isRefreshing: StateFlow<Boolean> = _isRefreshing
        private val _searchResultAppList: MutableStateFlow<List<AppInfo>> = MutableStateFlow(listOf())
        val searchResultAppList: StateFlow<List<AppInfo>> = _searchResultAppList

        // 搜索无匹配时仍可预览尺寸，沿用首页的隐藏规则，不改写当前搜索结果。
        val previewAppList = combine(searchResultAppList, appRepository.appList, appConfig) { results, apps, config ->
            results.ifEmpty { defaultAppList(apps, config.search) }
        }

        private val _hideAppList: MutableStateFlow<List<AppInfo>> = MutableStateFlow(listOf())
        val hideAppList: StateFlow<List<AppInfo>> = _hideAppList
        private var hideAppQuery: String? = null

        private val collator: Collator = Collator.getInstance(Locale.CHINA)

        fun switchAppHide(app: AppInfo) {
            val config = appConfig.value
            if (isAppHide(app)) {
                val newHiddenIds =
                    config.search.hiddenComponentIds.toMutableSet().apply {
                        remove(app.componentId())
                    }
                viewModelScope.launch {
                    configManager.updateSearchConfig(
                        config.search.copy(hiddenComponentIds = newHiddenIds),
                    )
                }
            } else {
                val newHiddenIds =
                    config.search.hiddenComponentIds.toMutableSet().apply {
                        add(app.componentId())
                    }
                viewModelScope.launch {
                    configManager.updateSearchConfig(
                        config.search.copy(hiddenComponentIds = newHiddenIds),
                    )
                }
            }
        }

        fun setLoadingStatus(loading: Boolean) {
            _isLoading.value = loading
        }

        /**
         * 启动应用列表监听器，当应用列表更新时自动刷新搜索结果
         */
        private fun startAppListListener() {
            if (isAppListListenerStarted) return

            isAppListListenerStarted = true
            viewModelScope.launch {
                appRepository.appList.collect { appList ->
                    if (appList.isNotEmpty() || !isLoading.value) {
                        setLoadingStatus(false)
                        searchApp()
                        hideAppQuery?.let { searchHideApp(it) }
                    }
                }
            }
            viewModelScope.launch {
                appConfig.map { it.appListStyle.iconPack }
                    .distinctUntilChanged()
                    .collect { appRepository.refreshIconsIfNeeded() }
            }
        }

        suspend fun loadIconPacks(): List<IconPackInfo> = appRepository.loadIconPacks()

        suspend fun loadPreviewIcon(app: AppInfo, iconPack: String): IconBitmap =
            appRepository.loadPreviewIcon(app, iconPack)

        // 简化的配置更新方法
        fun updateAppListStyle(config: AppListStyleConfig) {
            viewModelScope.launch {
                configManager.updateAppListStyle(config)
            }
        }

        fun updateKeyboardStyle(config: KeyboardStyleConfig) {
            viewModelScope.launch {
                configManager.updateKeyboardStyle(config)
            }
        }

        fun updateThemeConfig(config: ThemeConfig) {
            viewModelScope.launch {
                configManager.updateThemeConfig(config)
            }
        }

        fun updateOverlayEnabled(enabled: Boolean) {
            viewModelScope.launch { configManager.updateOverlayEnabled(enabled) }
        }

        fun resetOverlayPosition() {
            viewModelScope.launch { configManager.updateOverlayPosition(true, .5f) }
        }

        fun updateSearchConfig(config: SearchConfig) {
            viewModelScope.launch {
                configManager.updateSearchConfig(config)
                searchApp(config = appConfig.value.copy(search = config))
            }
        }

        fun setQuickStartApp(
            index: Int,
            componentId: String,
        ) {
            val config = appConfig.value
            val newQuickStartConfig = config.shortcutConfig.toMutableList()
            newQuickStartConfig[index] = componentId
            viewModelScope.launch {
                configManager.updateShortcutConfig(newQuickStartConfig)
            }
        }

        /**
         * 加载并更新应用列表
         */
        fun loadAppList() {
            if (isLoadingAppList) return
            if (!isLoading.value) {
                // 系统深浅色或显示密度变化重建界面时，已有列表也需要检查图标资源。
                viewModelScope.launch { appRepository.refreshIconsIfNeeded() }
                return
            }

            // 启动应用列表监听器
            startAppListListener()

            viewModelScope.launch {
                isLoadingAppList = true
                appRepository.loadAllApps()

                // 检查是否有数据
                val currentAppList = appRepository.appList.value
                if (currentAppList.isNotEmpty()) {
                    setLoadingStatus(false)
                    searchApp()
                }

                appRepository.updateAppInfo(false)
                setLoadingStatus(false)
                searchApp()
                isLoadingAppList = false
            }
        }

        fun refresh() {
            viewModelScope.launch {
                _isRefreshing.value = true
                withContext(Dispatchers.IO) {
                    appRepository.updateAppInfo(true)
                }
                searchApp()
                _isRefreshing.value = false
            }
        }

        fun refreshRecentStartCounts() {
            viewModelScope.launch {
                appRepository.refreshIconsIfNeeded()
                appRepository.refreshRecentStartCounts()
                searchApp()
            }
        }

        fun showDefaultAppList(config: AppConfig = appConfig.value) {
            _searchResultAppList.value = defaultAppList(appRepository.appList.value, config.search)
        }

        private fun defaultAppList(apps: List<AppInfo>, search: SearchConfig): List<AppInfo> =
            buildList {
                for (app in apps) {
                    if (search.hideSystemAppEnabled && app.isSystemApp) continue
                    if (app.componentId() in search.hiddenComponentIds) continue
                    add(app.copy().apply { setMatchRange(-1, -1) })
                }
            }

        fun searchApp(
            key: String = searchText,
            config: AppConfig = appConfig.value,
        ) {
            if (key.isEmpty()) {
                showDefaultAppList(config)
                searchText = key
                return
            }
            val appInfo = mutableListOf<AppInfo>()
            val currentAppList = searchAppCopies()

            for (app in currentAppList) {
                if (config.search.hideSystemAppEnabled && app.isSystemApp) {
                    continue
                }
                if (config.search.hiddenComponentIds.contains(app.componentId())) {
                    continue
                }
                val matchRate = pinyinUtil.search(app, key, config.search.englishFuzzyMatchEnabled) // 匹配度
                if (matchRate > 0) {
                    app.matchRate = matchRate
                    appInfo.add(app)
                }
            }
            // 加载期间也要保存输入，列表就绪后按同一份数字重搜。仅拒绝加载完成后无匹配的追加输入。
            if (appInfo.isEmpty() && !isLoading.value && key.length > searchText.length) return
            appInfo.sortWith(searchResultComparator(config.search.sortPriority))
            _searchResultAppList.value = appInfo
            searchText = key
        }

        private fun searchResultComparator(sortPriority: SearchSortPriority): Comparator<AppInfo> =
            Comparator { o1, o2 ->
                val matchCompare = o2.matchRate.compareTo(o1.matchRate)
                val recentStartCompare = o2.startCount.compareTo(o1.startCount)
                val nameCompare = collator.compare(o1.appName, o2.appName)

                when (sortPriority) {
                    SearchSortPriority.MATCH_RATE ->
                        matchCompare.takeIf { it != 0 }
                            ?: recentStartCompare.takeIf { it != 0 }
                            ?: nameCompare
                    SearchSortPriority.RECENT_START_COUNT ->
                        recentStartCompare.takeIf { it != 0 }
                            ?: matchCompare.takeIf { it != 0 }
                            ?: nameCompare
                }
            }

        fun setShowedOnboarding() {
            viewModelScope.launch {
                configManager.setShowedOnboarding()
            }
        }

        fun searchHideApp(key: String) {
            hideAppQuery = key
            var key = key
            key = key.lowercase(Locale.getDefault())
            val appInfo = mutableListOf<AppInfo>()
            val currentAppList = searchAppCopies()
            val config = appConfig.value

            for (app in currentAppList) {
                if (config.search.hideSystemAppEnabled && app.isSystemApp) {
                    continue
                }
                if (app.packageName
                        .contains(key) ||
                    app.appName
                        .lowercase(
                            Locale.getDefault(),
                        ).contains(key)
                ) {
                    appInfo.add(app)
                }
            }
            appInfo.sortWith { o1, o2 ->
                (if (isAppHide(o2)) 1 else 0) - (if (isAppHide(o1)) 1 else 0)
            }
            _hideAppList.value = appInfo
        }

        private fun isAppHide(app: AppInfo): Boolean {
            val config = appConfig.value
            return config.search.hiddenComponentIds.contains(app.componentId())
        }

        fun updateStartCount(app: AppInfo) {
            // 悬浮面板启动应用后会立即销毁，先记录启动，再与图标更新串行刷新排序。
            appRepository.recordStart(app)
            viewModelScope.launch { appRepository.refreshRecentStartCounts() }
        }

        fun showHideApp() {
            val appInfo = mutableListOf<AppInfo>()
            val currentAppList = searchAppCopies()
            val config = appConfig.value

            for (app in currentAppList) {
                if (isAppHide(app) || (config.search.hideSystemAppEnabled && app.isSystemApp)) {
                    appInfo.add(app)
                    app.setMatchRange(-1, -1)
                }
            }
            _searchResultAppList.value = appInfo
        }

        private fun searchAppCopies(): List<AppInfo> = appRepository.appList.value.map { it.copy() }
    }

val LocalGlobalViewModel =
    staticCompositionLocalOf<AppViewModel> {
        error("AppViewModel not provided!")
    }
