package com.gametoolbox.price.wiki

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WikiUiState(
    val loading: Boolean = true,
    val doc: WikiDoc? = null,
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val remoteUpdated: Boolean = false
) {
    private val entries: List<WikiEntry>
        get() = doc?.entries ?: emptyList()

    val searchedEntries: List<WikiEntry>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return entries
            return entries.filter {
                it.title.contains(q, ignoreCase = true) ||
                    (it.titleEn?.contains(q, ignoreCase = true) == true) ||
                    it.summary.contains(q, ignoreCase = true) ||
                    it.category.contains(q, ignoreCase = true) ||
                    it.tags.any { tag -> tag.contains(q, ignoreCase = true) }
            }
        }

    val availableCategories: List<String>
        get() = searchedEntries.map { it.category }.distinct().sorted()

    val visibleEntries: List<WikiEntry>
        get() = selectedCategory?.let { c ->
            searchedEntries.filter { it.category == c }
        } ?: searchedEntries
}

class WikiViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = WikiRepository(app)

    private val _state = MutableStateFlow(WikiUiState())
    val state: StateFlow<WikiUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val bundled = repository.loadBundled()
            _state.value = _state.value.copy(loading = false, doc = bundled)

            // 后台尝试远程更新；成功才替换，失败保持内置数据。
            val remote = repository.loadRemote()
            if (remote != null && remote.entries.isNotEmpty()) {
                _state.value = _state.value.copy(doc = remote, remoteUpdated = true)
            }
        }
    }

    fun onSearchChange(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        val s = _state.value
        if (s.selectedCategory != null && s.selectedCategory !in s.availableCategories) {
            _state.value = s.copy(selectedCategory = null)
        }
    }

    fun onSelectCategory(category: String?) {
        _state.value = _state.value.copy(selectedCategory = category)
    }
}
