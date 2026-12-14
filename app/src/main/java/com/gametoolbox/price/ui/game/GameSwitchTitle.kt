package com.gametoolbox.price.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 顶栏左上角的「游戏选择」标题：点击弹出菜单切换数据源。
 * 第一项固定为「自定义」，后续为内置游戏目录。
 */
@Composable
fun GameSwitchTitle(
    current: GameMode,
    onSelect: (GameMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = when (current) {
        GameMode.CUSTOM -> "自定义物价"
        GameMode.SIMCITY -> "SimCity BuildIt"
    }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable { expanded = true }
                .padding(vertical = 4.dp)
        ) {
            Icon(
                Icons.Default.SportsEsports,
                contentDescription = "选择游戏",
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("自定义") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onSelect(GameMode.CUSTOM)
                }
            )
            DropdownMenuItem(
                text = { Text("SimCity BuildIt") },
                leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
                onClick = {
                    expanded = false
                    onSelect(GameMode.SIMCITY)
                }
            )
        }
    }
}
