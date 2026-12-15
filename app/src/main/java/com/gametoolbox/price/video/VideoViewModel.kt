package com.gametoolbox.price.video

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VideoUiState(
    val platform: VideoPlatform = VideoPlatform.BILIBILI,
    val category: VideoCategory = VideoCategory.ALL,
    val customQuery: String = "",
    val loading: Boolean = true,
    val items: List<VideoItem> = emptyList(),
    val error: String? = null,
    val isYouTubeNetworkIssue: Boolean = false
) {
    val keyword: String
        get() = customQuery.ifBlank { category.query(platform) }
}

class VideoViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = VideoRepository()

    private val _state = MutableStateFlow(VideoUiState())
    val state: StateFlow<VideoUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun selectPlatform(platform: VideoPlatform) {
        if (platform == _state.value.platform) return
        _state.value = _state.value.copy(platform = platform)
        load()
    }

    fun selectCategory(category: VideoCategory) {
        if (category.id == _state.value.category.id && _state.value.customQuery.isBlank()) return
        _state.value = _state.value.copy(category = category, customQuery = "")
        load()
    }

    fun onQueryChange(q: String) {
        _state.value = _state.value.copy(customQuery = q)
    }

    fun submitSearch() {
        load()
    }

    fun refresh() = load()

    private fun load() {
        val snapshot = _state.value
        _state.value = snapshot.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    repository.search(snapshot.platform, snapshot.keyword)
                }
                _state.value = _state.value.copy(
                    loading = false,
                    items = result,
                    error = if (result.isEmpty()) "没有找到相关视频，换个关键词试试" else null,
                    isYouTubeNetworkIssue = false
                )
            } catch (e: YouTubeUnreachableException) {
                _state.value = _state.value.copy(
                    loading = false,
                    items = emptyList(),
                    error = e.message,
                    isYouTubeNetworkIssue = true
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    items = emptyList(),
                    error = e.message ?: "加载失败，请稍后重试",
                    isYouTubeNetworkIssue = false
                )
            }
        }
    }
}
