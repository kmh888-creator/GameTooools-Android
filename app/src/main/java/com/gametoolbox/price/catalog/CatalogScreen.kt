package com.gametoolbox.price.catalog

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gametoolbox.price.ui.game.GameMode
import com.gametoolbox.price.ui.game.GameSwitchTitle

/**
 * 只读游戏物价目录。数据来自内置社区定价表（可被远程 JSON 更新），
 * 不提供编辑 / 删除；自定义记录请切回「自定义」。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onSwitchGame: (GameMode) -> Unit,
    viewModel: CatalogViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var detail by remember { mutableStateOf<CatalogItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { GameSwitchTitle(GameMode.SIMCITY, onSwitchGame) },
                actions = {
                    state.catalog?.sourceUrl?.takeIf { it.isNotBlank() }?.let { url ->
                        IconButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "打开数据来源网页")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索中英文名 / 分类") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            if (state.loading && state.catalog == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // Material 3 原生加载指示器（不是旧版系统转圈 ProgressBar）
                    CircularProgressIndicator()
                }
                return@Column
            }

            val catalog = state.catalog
            if (catalog == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("物价数据加载失败", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.load() }) { Text("重试") }
                    }
                }
                return@Column
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { viewModel.onSelectCategory(null) },
                    label = { Text("全部") }
                )
                Spacer(Modifier.size(8.dp))
                state.availableCategories.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = {
                            viewModel.onSelectCategory(
                                if (state.selectedCategory == category) null else category
                            )
                        },
                        label = { Text(category) }
                    )
                    Spacer(Modifier.size(8.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            val items = state.visibleItems
            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "没有匹配的物品",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items, key = { it.id }) { item ->
                        CatalogCard(item) { detail = item }
                    }
                    item {
                        Text(
                            "价格为社区整理的默认价 / 最高限价，非实时交易行挂单；" +
                                "生产时间为该物品单件制作时长，不含原材料制备，均以游戏内当前版本为准。更新于 ${catalog.updated}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }

    detail?.let { item ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("${item.nameZh} · ${item.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("分类", item.category)
                    item.defaultPrice?.let { InfoLine("默认价", it.toString()) }
                    item.maxPrice?.let { InfoLine("最高限价", it.toString()) }
                    item.minutes?.let { InfoLine("生产时间", formatMinutes(it)) }
                    if (item.materials.isNotBlank()) InfoLine("所需材料", item.materials)
                }
            },
            confirmButton = {
                TextButton(onClick = { detail = null }) { Text("关闭") }
            }
        )
    }
}

@Composable
private fun CatalogCard(item: CatalogItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.nameZh.ifBlank { item.name },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.nameZh.isNotBlank()) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    buildString {
                        append("默认 ")
                        append(item.defaultPrice?.toString() ?: "—")
                        append("  ·  最高 ")
                        append(item.maxPrice?.toString() ?: "—")
                        item.minutes?.let { append("  ·  生产${formatMinutes(it)}") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    item.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                Icons.Default.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(
            "$label：",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 分钟数格式化为“X小时Y分”，小于 60 分钟直接显示“X分”。 */
private fun formatMinutes(minutes: Int): String {
    return if (minutes < 60) {
        "${minutes}分"
    } else {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "${h}小时" else "${h}小时${m}分"
    }
}
