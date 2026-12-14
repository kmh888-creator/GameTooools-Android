package com.gametoolbox.price.catalog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogUiState(
    val loading: Boolean = true,
    val catalog: Catalog? = null,
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val remoteUpdated: Boolean = false
) {
    private val items: List<CatalogItem>
        get() = catalog?.items ?: emptyList()

    val searchedItems: List<CatalogItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return items
            return items.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.nameZh.contains(q) ||
                    it.category.contains(q)
            }
        }

    val availableCategories: List<String>
        get() = searchedItems.map { it.category }.distinct().sorted()

    val visibleItems: List<CatalogItem>
        get() = selectedCategory?.let { c ->
            searchedItems.filter { it.category == c }
        } ?: searchedItems
}

class CatalogViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = CatalogRepository(app)

    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val bundled = repository.loadBundled()
            _state.value = _state.value.copy(loading = false, catalog = bundled)

            val remote = repository.loadRemote()
            if (remote != null && remote.items.isNotEmpty()) {
                _state.value = _state.value.copy(catalog = remote, remoteUpdated = true)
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
