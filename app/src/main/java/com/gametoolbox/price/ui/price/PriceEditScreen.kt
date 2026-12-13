package com.gametoolbox.price.ui.price

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceEditScreen(
    viewModel: PriceViewModel,
    itemId: Long,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val existing = remember(itemId, state.allItems) {
        if (itemId == 0L) null else state.itemById(itemId)
    }

    var name by remember(itemId) { mutableStateOf(existing?.name ?: "") }
    var minPriceText by remember(itemId) {
        mutableStateOf(existing?.minPrice?.let { formatPrice(it) } ?: "")
    }
    var maxPriceText by remember(itemId) {
        mutableStateOf(existing?.maxPrice?.let { formatPrice(it) } ?: "")
    }
    var selectedCategory by remember(itemId) {
        mutableStateOf(existing?.categoryName ?: state.categories.firstOrNull()?.name ?: "未分类")
    }
    var error by remember { mutableStateOf("") }

    val categories = state.categories.map { it.name }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "添加物品" else "编辑物品") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        val min = minPriceText.toDoubleOrNull()
                        val max = maxPriceText.toDoubleOrNull()
                        when {
                            name.isBlank() -> error = "请填写物品名称"
                            min == null -> error = "最低价格式不正确"
                            max == null -> error = "最高价格式不正确"
                            min > max -> error = "最低价不能高于最高价"
                            else -> {
                                viewModel.saveItem(
                                    id = itemId,
                                    name = name,
                                    minPrice = min,
                                    maxPrice = max,
                                    categoryName = selectedCategory
                                )
                                onBack()
                            }
                        }
                    }) { Text("保存") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("物品名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = minPriceText,
                onValueChange = { minPriceText = it },
                label = { Text("最低价格") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = maxPriceText,
                onValueChange = { maxPriceText = it },
                label = { Text("最高价格") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "物品类型",
                style = MaterialTheme.typography.titleMedium
            )

            if (categories.isEmpty()) {
                Text(
                    "暂无类型，可在右上角类型管理中添加；未选择将归入“未分类”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                categories.forEach { cat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                        Text(cat, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            if (error.isNotEmpty()) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
