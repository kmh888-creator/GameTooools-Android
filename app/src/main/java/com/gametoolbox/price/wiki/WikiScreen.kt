package com.gametoolbox.price.wiki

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gametoolbox.price.video.VideoFeedScreen
import com.gametoolbox.price.video.VideoPlatform
import com.gametoolbox.price.video.VideoViewModel

private enum class WikiMode { WIKI, VIDEO }

/**
 * 「百科与攻略」：右上角在百科条目与实时视频攻略之间切换。
 * 视频源可在右上角切换 B站 / YouTube；YouTube 需境外网络，切换前提示。
 * 视频点击直接交给系统浏览器打开官方网页版，避免应用内 WebView 播放异常。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WikiScreen(
    viewModel: WikiViewModel = viewModel(),
    videoViewModel: VideoViewModel = viewModel()
) {
    var mode by remember { mutableStateOf(WikiMode.WIKI) }
    var openUrl by remember { mutableStateOf<String?>(null) }
    var platformMenuOpen by remember { mutableStateOf(false) }
    var showYtDialog by remember { mutableStateOf(false) }
    var ytConfirmedThisSession by remember { mutableStateOf(false) }

    val videoState by videoViewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    val openWebPage: (String) -> Unit = { url ->
        runCatching {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(url)
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    openUrl?.let { url ->
        BrowserScreen(url = url, onBack = { openUrl = null })
        return
    }

    if (showYtDialog) {
        AlertDialog(
            onDismissRequest = { showYtDialog = false },
            title = { Text("切换到 YouTube") },
            text = {
                Text(
                    "YouTube 网页需要在可访问境外网络的环境下打开；当前网络可能无法访问。是否仍要切换？"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showYtDialog = false
                    ytConfirmedThisSession = true
                    videoViewModel.selectPlatform(VideoPlatform.YOUTUBE)
                }) { Text("仍要切换") }
            },
            dismissButton = {
                TextButton(onClick = { showYtDialog = false }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (mode == WikiMode.VIDEO) "视频攻略" else "百科与攻略") },
                actions = {
                    if (mode == WikiMode.VIDEO) {
                        Box {
                            TextButton(onClick = { platformMenuOpen = true }) {
                                Text(
                                    if (videoState.platform == VideoPlatform.YOUTUBE) "YouTube" else "B站"
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "切换平台")
                            }
                            DropdownMenu(
                                expanded = platformMenuOpen,
                                onDismissRequest = { platformMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("B站（国内直连）") },
                                    onClick = {
                                        platformMenuOpen = false
                                        videoViewModel.selectPlatform(VideoPlatform.BILIBILI)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("YouTube（需境外网络）") },
                                    onClick = {
                                        platformMenuOpen = false
                                        if (ytConfirmedThisSession) {
                                            videoViewModel.selectPlatform(VideoPlatform.YOUTUBE)
                                        } else {
                                            showYtDialog = true
                                        }
                                    }
                                )
                            }
                        }
                        TextButton(onClick = { mode = WikiMode.WIKI }) { Text("百科") }
                    } else {
                        TextButton(onClick = { mode = WikiMode.VIDEO }) { Text("攻略") }
                    }
                }
            )
        }
    ) { padding ->
        if (mode == WikiMode.VIDEO) {
            VideoFeedScreen(
                onOpenVideo = { item -> openWebPage(item.url) },
                onOpenUrl = { url -> openWebPage(url) },
                viewModel = videoViewModel,
                modifier = Modifier.padding(padding)
            )
        } else {
            WikiContent(viewModel, Modifier.padding(padding))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WikiContent(
    viewModel: WikiViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    var detail by remember { mutableStateOf<WikiEntry?>(null) }

    detail?.let { entry ->
        WikiDetailScreen(entry = entry, updated = state.doc?.updated, onBack = { detail = null })
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索条目 / 标签 / 分类") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        if (state.loading && state.doc == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        val doc = state.doc
        if (doc == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("百科数据加载失败", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { viewModel.load() }) { Text("重试") }
                }
            }
            return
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

        val entries = state.visibleEntries
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "没有匹配的条目",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries, key = { it.id }) { entry ->
                    WikiCard(entry) { detail = entry }
                }
                item {
                    Text(
                        "条目为社区整理的攻略参考，非官方文档；具体数值与解锁条件以游戏内当前版本为准。更新于 ${doc.updated}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WikiCard(entry: WikiEntry, onClick: () -> Unit) {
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
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!entry.titleEn.isNullOrBlank()) {
                    Text(
                        entry.titleEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    entry.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    entry.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                Icons.Default.Article,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WikiDetailScreen(entry: WikiEntry, updated: String?, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(entry.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!entry.titleEn.isNullOrBlank()) {
                Text(
                    entry.titleEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                entry.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                entry.summary,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            entry.body.forEach { paragraph ->
                Text(paragraph, style = MaterialTheme.typography.bodyLarge)
            }
            if (entry.tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.tags.forEach { tag ->
                        Text(
                            "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (!updated.isNullOrBlank()) {
                Text(
                    "攻略为社区整理，仅供参考；数据更新于 $updated，以游戏内当前版本为准。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
