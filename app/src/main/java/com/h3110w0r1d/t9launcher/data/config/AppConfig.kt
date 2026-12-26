package com.h3110w0r1d.t9launcher.data.config

/**
 * 应用列表样式配置
 */
data class AppListStyleConfig(
    val iconPack: String = "",
    val iconPackCornerRadius: Int = 0,
    val iconSize: Float = 50f,
    val iconHorizonPadding: Float = 10f,
    val iconVerticalPadding: Float = 10f,
    val iconCornerRadius: Int = 26,
    val smoothIconCorners: Boolean = false,
    val rowSpacing: Float = 10f,
    val gridColumns: Int = 5,
    val appListHeight: Float = 210f,
    val appNameSize: Float = 12f,
)

/**
 * 键盘样式配置
 */
data class KeyboardStyleConfig(
    val keyboardButtonHeight: Float = 60f,
    val keyboardWidth: Float = .8f,
    val keyboardBottomPadding: Float = 10f,
    val keyboardQSIconSize: Float = 48f,
    val keyboardQSIconAlpha: Float = 0.5f,
)

/**
 * 主题配置
 */
data class ThemeConfig(
    val isUseSystemColor: Boolean = true,
    val themeColor: String = "blue",
    val nightModeFollowSystem: Boolean = true,
    val nightModeEnabled: Boolean = false,
    val pureBlackDarkTheme: Boolean = false,
    val showWallpaper: Boolean = true,
    val backgroundColor: Int? = null,
    val fullScreenEnabled: Boolean = false,
)

/**
 * 搜索配置
 */
enum class SearchSortPriority {
    MATCH_RATE,
    RECENT_START_COUNT,
}

data class SearchConfig(
    val hideSystemAppEnabled: Boolean = false,
    val hiddenComponentIds: Set<String> = emptySet(),
    val englishFuzzyMatchEnabled: Boolean = false,
    val highlightSearchResultEnabled: Boolean = false,
    val sortPriority: SearchSortPriority = SearchSortPriority.RECENT_START_COUNT,
)

/**
 * 悬浮启动器配置。位置以可用屏幕高度的比例保存，便于旋转后恢复。
 */
data class OverlayConfig(
    val enabled: Boolean = false,
    val dockRight: Boolean = true,
    val verticalPosition: Float = .5f,
)

/** 主配置类 */
data class AppConfig(
    val appListStyle: AppListStyleConfig = AppListStyleConfig(),
    val keyboardStyle: KeyboardStyleConfig = KeyboardStyleConfig(),
    val theme: ThemeConfig = ThemeConfig(),
    val search: SearchConfig = SearchConfig(),
    val overlay: OverlayConfig = OverlayConfig(),
    val isShowedOnboarding: Boolean = false,
    val shortcutConfig: List<String> = listOf("", "", "", "", "", "", "", "", ""),
    val isConfigInitialized: Boolean = false,
)
