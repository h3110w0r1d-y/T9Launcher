package com.h3110w0r1d.t9launcher.data.config

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

/**
 * 配置键管理
 */
private object ConfigKeys {
    // 应用列表样式键
    val iconPack = stringPreferencesKey("icon_pack")
    val iconPackCornerRadius = intPreferencesKey("icon_pack_corner_radius")
    val iconSize = floatPreferencesKey("icon_size")
    val iconHorizonPadding = floatPreferencesKey("icon_horizon_padding")
    val iconVerticalPadding = floatPreferencesKey("icon_vertical_padding")
    val iconCornerRadius = intPreferencesKey("icon_corner_radius")
    val smoothIconCorners = booleanPreferencesKey("smooth_icon_corners")
    val rowSpacing = floatPreferencesKey("row_spacing")
    val gridColumns = intPreferencesKey("grid_columns")
    val appListHeight = floatPreferencesKey("app_list_height")
    val appNameSize = floatPreferencesKey("app_name_size")

    // 键盘样式键
    val keyboardButtonHeight = floatPreferencesKey("keyboard_button_height")
    val keyboardWidth = floatPreferencesKey("keyboard_width")
    val keyboardBottomPadding = floatPreferencesKey("keyboard_bottom_padding")
    val keyboardQSIconSize = floatPreferencesKey("keyboard_qs_icon_size")
    val keyboardQSIconAlpha = floatPreferencesKey("keyboard_qs_icon_alpha")

    // 主题键
    val isUseSystemColor = booleanPreferencesKey("is_use_system_color")
    val themeColor = stringPreferencesKey("theme_color")
    val nightModeFollowSystem = booleanPreferencesKey("night_mode_follow_system")
    val nightModeEnabled = booleanPreferencesKey("night_mode_enabled")
    val pureBlackDarkTheme = booleanPreferencesKey("pure_black_dark_theme")

    val showWallpaper = booleanPreferencesKey("show_wallpaper")
    val backgroundColor = intPreferencesKey("background_color")
    val fullScreenEnabled = booleanPreferencesKey("full_screen_enabled")

    // 搜索键
    val hideSystemAppEnabled = booleanPreferencesKey("is_hide_system_app")
    val hiddenComponentIds = stringSetPreferencesKey("hidden_class_names")
    val englishFuzzyMatchEnabled = booleanPreferencesKey("english_fuzzy_match")
    val highlightSearchResultEnabled = booleanPreferencesKey("is_highlight_search_result")
    val searchSortPriority = stringPreferencesKey("search_sort_priority")

    // 其他键
    val overlayEnabled = booleanPreferencesKey("overlay_enabled")
    val overlayDockRight = booleanPreferencesKey("overlay_dock_right")
    val overlayVerticalPosition = floatPreferencesKey("overlay_vertical_position")
    val isShowedOnboarding = booleanPreferencesKey("is_showed_onboarding")
    val shortcutConfig = stringPreferencesKey("shortcut_config")
}

class AppConfigManager(
    private val dataStore: DataStore<Preferences>,
) {
    val appConfig: StateFlow<AppConfig> =
        dataStore.data
            .map { preferences ->
                AppConfig(
                    appListStyle =
                        AppListStyleConfig(
                            iconPack = preferences[ConfigKeys.iconPack].orEmpty(),
                            iconPackCornerRadius = preferences[ConfigKeys.iconPackCornerRadius] ?: 0,
                            iconSize = preferences[ConfigKeys.iconSize] ?: 50f,
                            iconHorizonPadding = preferences[ConfigKeys.iconHorizonPadding] ?: 10f,
                            iconVerticalPadding = preferences[ConfigKeys.iconVerticalPadding] ?: 10f,
                            iconCornerRadius = preferences[ConfigKeys.iconCornerRadius] ?: 26,
                            smoothIconCorners = preferences[ConfigKeys.smoothIconCorners] ?: false,
                            rowSpacing = preferences[ConfigKeys.rowSpacing] ?: 10f,
                            gridColumns = preferences[ConfigKeys.gridColumns] ?: 5,
                            appListHeight = preferences[ConfigKeys.appListHeight] ?: 210f,
                            appNameSize = preferences[ConfigKeys.appNameSize] ?: 12f,
                        ),
                    keyboardStyle =
                        KeyboardStyleConfig(
                            keyboardButtonHeight = preferences[ConfigKeys.keyboardButtonHeight] ?: 60f,
                            keyboardWidth = preferences[ConfigKeys.keyboardWidth] ?: .8f,
                            keyboardBottomPadding = preferences[ConfigKeys.keyboardBottomPadding] ?: 10f,
                            keyboardQSIconSize = preferences[ConfigKeys.keyboardQSIconSize] ?: 48f,
                            keyboardQSIconAlpha = preferences[ConfigKeys.keyboardQSIconAlpha] ?: 0.5f,
                        ),
                    theme =
                        ThemeConfig(
                            isUseSystemColor = preferences[ConfigKeys.isUseSystemColor] ?: true,
                            themeColor = preferences[ConfigKeys.themeColor] ?: "blue",
                            nightModeFollowSystem = preferences[ConfigKeys.nightModeFollowSystem] ?: true,
                            nightModeEnabled = preferences[ConfigKeys.nightModeEnabled] ?: false,
                            pureBlackDarkTheme = preferences[ConfigKeys.pureBlackDarkTheme] ?: false,
                            showWallpaper = preferences[ConfigKeys.showWallpaper] ?: true,
                            backgroundColor = preferences[ConfigKeys.backgroundColor],
                            fullScreenEnabled = preferences[ConfigKeys.fullScreenEnabled] ?: false,
                        ),
                    search =
                        SearchConfig(
                            hideSystemAppEnabled = preferences[ConfigKeys.hideSystemAppEnabled] ?: false,
                            hiddenComponentIds = preferences[ConfigKeys.hiddenComponentIds] ?: emptySet(),
                            englishFuzzyMatchEnabled = preferences[ConfigKeys.englishFuzzyMatchEnabled] ?: false,
                            highlightSearchResultEnabled = preferences[ConfigKeys.highlightSearchResultEnabled] ?: false,
                            sortPriority =
                                runCatching {
                                    SearchSortPriority.valueOf(
                                        preferences[ConfigKeys.searchSortPriority]
                                            ?: SearchSortPriority.MATCH_RATE.name,
                                    )
                                }.getOrDefault(SearchSortPriority.RECENT_START_COUNT),
                        ),
                    isShowedOnboarding = preferences[ConfigKeys.isShowedOnboarding] ?: false,
                    overlay = OverlayConfig(
                        enabled = preferences[ConfigKeys.overlayEnabled] ?: false,
                        dockRight = preferences[ConfigKeys.overlayDockRight] ?: true,
                        verticalPosition = (preferences[ConfigKeys.overlayVerticalPosition] ?: .5f)
                            .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: .5f,
                    ),
                    shortcutConfig =
                        Json.decodeFromString<List<String>>(
                            preferences[ConfigKeys.shortcutConfig] ?: Json.encodeToString(List(9) { "\"\"" }),
                        ),
                    isConfigInitialized = true,
                )
            }.stateIn(
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
                started = SharingStarted.Eagerly,
                initialValue = AppConfig(),
            )

    suspend fun updateAppListStyle(config: AppListStyleConfig) {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.iconPack] = config.iconPack
            preferences[ConfigKeys.iconPackCornerRadius] = config.iconPackCornerRadius
            preferences[ConfigKeys.iconSize] = config.iconSize
            preferences[ConfigKeys.iconHorizonPadding] = config.iconHorizonPadding
            preferences[ConfigKeys.iconVerticalPadding] = config.iconVerticalPadding
            preferences[ConfigKeys.iconCornerRadius] = config.iconCornerRadius
            preferences[ConfigKeys.smoothIconCorners] = config.smoothIconCorners
            preferences[ConfigKeys.rowSpacing] = config.rowSpacing
            preferences[ConfigKeys.gridColumns] = config.gridColumns
            preferences[ConfigKeys.appListHeight] = config.appListHeight
            preferences[ConfigKeys.appNameSize] = config.appNameSize
        }
    }

    suspend fun resetIconPackIfSelected(packageName: String) {
        dataStore.edit { preferences ->
            if (preferences[ConfigKeys.iconPack] == packageName) {
                preferences.remove(ConfigKeys.iconPack)
            }
        }
    }

    suspend fun updateKeyboardStyle(config: KeyboardStyleConfig) {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.keyboardButtonHeight] = config.keyboardButtonHeight
            preferences[ConfigKeys.keyboardWidth] = config.keyboardWidth
            preferences[ConfigKeys.keyboardBottomPadding] = config.keyboardBottomPadding
            preferences[ConfigKeys.keyboardQSIconSize] = config.keyboardQSIconSize
            preferences[ConfigKeys.keyboardQSIconAlpha] = config.keyboardQSIconAlpha
        }
    }

    suspend fun updateThemeConfig(config: ThemeConfig) {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.isUseSystemColor] = config.isUseSystemColor
            preferences[ConfigKeys.themeColor] = config.themeColor
            preferences[ConfigKeys.nightModeFollowSystem] = config.nightModeFollowSystem
            preferences[ConfigKeys.nightModeEnabled] = config.nightModeEnabled
            preferences[ConfigKeys.pureBlackDarkTheme] = config.pureBlackDarkTheme
            preferences[ConfigKeys.showWallpaper] = config.showWallpaper
            preferences[ConfigKeys.fullScreenEnabled] = config.fullScreenEnabled
            config.backgroundColor?.let { preferences[ConfigKeys.backgroundColor] = it }
                ?: preferences.remove(ConfigKeys.backgroundColor)
        }
    }

    suspend fun updateSearchConfig(config: SearchConfig) {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.hideSystemAppEnabled] = config.hideSystemAppEnabled
            preferences[ConfigKeys.hiddenComponentIds] = config.hiddenComponentIds
            preferences[ConfigKeys.englishFuzzyMatchEnabled] = config.englishFuzzyMatchEnabled
            preferences[ConfigKeys.highlightSearchResultEnabled] = config.highlightSearchResultEnabled
            preferences[ConfigKeys.searchSortPriority] = config.sortPriority.name
        }
    }

    suspend fun updateShortcutConfig(shortcutConfig: List<String>) {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.shortcutConfig] = Json.encodeToString(shortcutConfig)
        }
    }

    suspend fun setShowedOnboarding() {
        dataStore.edit { preferences ->
            preferences[ConfigKeys.isShowedOnboarding] = true
        }
    }

    suspend fun updateOverlayEnabled(enabled: Boolean) {
        dataStore.edit { it[ConfigKeys.overlayEnabled] = enabled }
    }

    suspend fun updateOverlayPosition(dockRight: Boolean, verticalPosition: Float) {
        dataStore.edit {
            it[ConfigKeys.overlayDockRight] = dockRight
            it[ConfigKeys.overlayVerticalPosition] =
                verticalPosition.takeIf { position -> position.isFinite() }?.coerceIn(0f, 1f) ?: .5f
        }
    }
}

val LocalAppConfig =
    staticCompositionLocalOf<AppConfig> {
        error("AppConfig not provided!")
    }
