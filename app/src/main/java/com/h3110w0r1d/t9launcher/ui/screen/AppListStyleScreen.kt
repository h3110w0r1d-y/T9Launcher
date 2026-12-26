package com.h3110w0r1d.t9launcher.ui.screen

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.h3110w0r1d.t9launcher.R
import com.h3110w0r1d.t9launcher.data.config.AppListStyleConfig
import com.h3110w0r1d.t9launcher.data.config.LocalAppConfig
import com.h3110w0r1d.t9launcher.data.icon.THEMED_ICON_PACK
import com.h3110w0r1d.t9launcher.model.LocalGlobalViewModel
import com.h3110w0r1d.t9launcher.ui.LocalNavController
import com.h3110w0r1d.t9launcher.ui.widget.AppListGuideColors
import com.h3110w0r1d.t9launcher.ui.widget.StyleSettingCard
import kotlin.math.roundToInt

internal fun Float.dpText() = "${roundToInt()} dp"

internal fun Float.spText() = "%.1f sp".format(this)

@SuppressLint("RestrictedApi", "FrequentlyChangingValue")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListStyleScreen() {
    val navController = LocalNavController.current!!
    val viewModel = LocalGlobalViewModel.current
    val appConfig = LocalAppConfig.current
    var showSaveDialog by remember { mutableStateOf(false) }
    val initialStyle = remember { appConfig.appListStyle }
    var previewAppListConfig by remember { mutableStateOf(initialStyle) }
    val isChanged = previewAppListConfig != appConfig.appListStyle
    val previewPack = previewAppListConfig.iconPack
    val externalPack = previewPack.isNotEmpty() && previewPack != THEMED_ICON_PACK
    // 第三方图标包默认保留原有轮廓，单独保存圆角以免影响系统图标。
    val radius = if (externalPack) previewAppListConfig.iconPackCornerRadius else previewAppListConfig.iconCornerRadius
    val scrollState = rememberScrollState()

    // 在编辑期间卸载正在使用的图标包时，仅重置该选择，保留其他未保存的调整。
    LaunchedEffect(appConfig.appListStyle.iconPack) {
        if (previewPack == initialStyle.iconPack) {
            previewAppListConfig = previewAppListConfig.copy(iconPack = appConfig.appListStyle.iconPack)
        }
    }

    BackHandler(enabled = isChanged) {
        if (isChanged) {
            showSaveDialog = true
        } else {
            navController.popBackStack()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_list_style)) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isChanged) {
                            showSaveDialog = true
                        } else {
                            navController.popBackStack()
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            previewAppListConfig = AppListStyleConfig()
                        },
                    ) {
                        Icon(Icons.Default.SettingsBackupRestore, contentDescription = null)
                    }
                    IconButton(
                        enabled = isChanged,
                        onClick = {
                            viewModel.updateAppListStyle(previewAppListConfig)
                            navController.popBackStack()
                        },
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp),
            ) {
                IconPackSetting(iconPack = previewPack) {
                    previewAppListConfig = previewAppListConfig.copy(iconPack = it)
                }
                StyleSettingCard(
                    title = stringResource(R.string.grid_columns),
                    value = previewAppListConfig.gridColumns.toString(),
                ) {
                    Slider(
                        value = previewAppListConfig.gridColumns.toFloat(),
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(gridColumns = it.toInt())
                        },
                        valueRange = 2f..10f,
                        steps = 7,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.app_list_height),
                    value = if (appConfig.theme.fullScreenEnabled) null else previewAppListConfig.appListHeight.dpText(),
                    guideColor = AppListGuideColors.height,
                ) {
                    if (appConfig.theme.fullScreenEnabled) {
                        Text(stringResource(R.string.app_list_height_auto))
                    }
                    Slider(
                        enabled = !appConfig.theme.fullScreenEnabled,
                        value = previewAppListConfig.appListHeight,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(appListHeight = it)
                        },
                        valueRange = 100f..500f,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.icon_size),
                    value = previewAppListConfig.iconSize.dpText(),
                    guideColor = AppListGuideColors.icon,
                ) {
                    Slider(
                        value = previewAppListConfig.iconSize,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(iconSize = it)
                        },
                        valueRange = 10f..100f,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.icon_corner_radius),
                    value = "$radius%",
                ) {
                    Slider(
                        value = radius.toFloat(),
                        onValueChange = {
                            previewAppListConfig =
                                if (externalPack) {
                                    previewAppListConfig.copy(iconPackCornerRadius = it.toInt())
                                } else {
                                    previewAppListConfig.copy(iconCornerRadius = it.toInt())
                                }
                        },
                        valueRange = 0f..50f,
                        modifier = Modifier.height(20.dp),
                    )
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = previewAppListConfig.smoothIconCorners,
                                    role = Role.Switch,
                                    onValueChange = {
                                        previewAppListConfig = previewAppListConfig.copy(smoothIconCorners = it)
                                    },
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.smooth_icon_corners), modifier = Modifier.weight(1f))
                        Switch(checked = previewAppListConfig.smoothIconCorners, onCheckedChange = null)
                    }
                }
                StyleSettingCard(
                    title = stringResource(R.string.app_name_size),
                    value = previewAppListConfig.appNameSize.spText(),
                    guideColor = AppListGuideColors.name,
                ) {
                    Slider(
                        value = previewAppListConfig.appNameSize,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(appNameSize = it)
                        },
                        valueRange = 8f..16f,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.icon_horizon_padding),
                    value = previewAppListConfig.iconHorizonPadding.dpText(),
                    guideColor = AppListGuideColors.horizontal,
                ) {
                    Slider(
                        value = previewAppListConfig.iconHorizonPadding,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(iconHorizonPadding = it)
                        },
                        valueRange = 0f..20f,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.icon_vertical_padding),
                    value = previewAppListConfig.iconVerticalPadding.dpText(),
                    guideColor = AppListGuideColors.vertical,
                ) {
                    Slider(
                        value = previewAppListConfig.iconVerticalPadding,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(iconVerticalPadding = it)
                        },
                        valueRange = 0f..20f,
                        modifier = Modifier.height(20.dp),
                    )
                }
                StyleSettingCard(
                    title = stringResource(R.string.row_spacing),
                    value = previewAppListConfig.rowSpacing.dpText(),
                    guideColor = AppListGuideColors.row,
                ) {
                    Slider(
                        value = previewAppListConfig.rowSpacing,
                        onValueChange = {
                            previewAppListConfig = previewAppListConfig.copy(rowSpacing = it)
                        },
                        valueRange = 0f..20f,
                        modifier = Modifier.height(20.dp),
                    )
                }
            }
            AppListPreview(previewAppListConfig)
        }
    }
    // 新增保存提示弹窗
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_changes_title)) },
            text = { Text(stringResource(R.string.save_changes_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateAppListStyle(previewAppListConfig)
                    showSaveDialog = false
                    navController.popBackStack()
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    navController.popBackStack()
                }) {
                    Text(stringResource(R.string.dont_save))
                }
                TextButton(onClick = {
                    showSaveDialog = false
                }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
