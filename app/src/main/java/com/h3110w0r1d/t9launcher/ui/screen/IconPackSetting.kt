package com.h3110w0r1d.t9launcher.ui.screen

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.h3110w0r1d.t9launcher.R
import com.h3110w0r1d.t9launcher.data.icon.IconPackInfo
import com.h3110w0r1d.t9launcher.data.icon.THEMED_ICON_PACK
import com.h3110w0r1d.t9launcher.model.LocalGlobalViewModel

@Composable
internal fun IconPackSetting(
    iconPack: String,
    onSelect: (String) -> Unit,
) {
    val viewModel = LocalGlobalViewModel.current
    var showDialog by remember { mutableStateOf(false) }
    val installedPacks by produceState(emptyList<IconPackInfo>(), showDialog) {
        // 进入页面时按需读取已选图标包的名称，打开弹窗时重新查询安装列表。
        if (showDialog || (iconPack.isNotEmpty() && iconPack != THEMED_ICON_PACK && value.isEmpty())) {
            value = viewModel.loadIconPacks()
        }
    }
    val packs = buildList {
        add(IconPackInfo(packageName = "", label = stringResource(R.string.default_icons)))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(IconPackInfo(packageName = THEMED_ICON_PACK, label = stringResource(R.string.themed_icons)))
        }
        addAll(installedPacks)
    }
    Card(
        onClick = { showDialog = true },
        modifier = Modifier.padding(bottom = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.icon_pack))
            Text(
                text = packs.firstOrNull { it.packageName == iconPack }?.label ?: iconPack,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }

    if (!showDialog) return
    AlertDialog(
        onDismissRequest = { showDialog = false },
        title = { Text(stringResource(R.string.icon_pack)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                for (pack in packs) {
                    val selected = pack.packageName == iconPack
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(pack.packageName)
                                        showDialog = false
                                    },
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(pack.label, modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { showDialog = false }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
