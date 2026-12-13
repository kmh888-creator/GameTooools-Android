package com.gametoolbox.price.ui.price

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gametoolbox.price.data.AppDatabase
import com.gametoolbox.price.data.entity.CategoryEntity
import com.gametoolbox.price.data.entity.ItemEntity
import com.gametoolbox.price.data.repository.PriceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PriceViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: PriceRepository =
        PriceRepository(AppDatabase.get(app))

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory

    private val _categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val categories: StateFlow<List<CategoryEntity>> = _categories

    private val _items = MutableStateFlow<List<ItemEntity>>(emptyList())
    val items: StateFlow<List<ItemEntity>> = _items

    init {
        viewModelScope.launch {
            repository.categories.collect { _categories.value = it }
        }
        viewModelScope.launch {
            repository.items.collect { _items.value = it }
        }
    }

    private val searchedItems: List<ItemEntity>
        get() {
            val q = _searchQuery.value.trim()
            return if (q.isEmpty()) _items.value
            else _items.value.filter { it.name.contains(q, ignoreCase = true) }
        }

    val availableFilterCategories: List<String>
        get() = searchedItems.map { it.categoryName }.distinct().sorted()

    val filteredItems: List<ItemEntity>
        get() {
            val base = searchedItems
            val selected = _selectedCategory.value
            return if (selected.isNullOrEmpty()) base
            else base.filter { it.categoryName == selected }
        }

    fun onSearchChange(query: String) {
        _searchQuery.value = query
        if (_selectedCategory.value != null && _selectedCategory.value !in availableFilterCategories) {
            _selectedCategory.value = null
        }
    }

    fun onSelectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun saveItem(
        id: Long,
        name: String,
        minPrice: Double,
        maxPrice: Double,
        categoryName: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = if (id != 0L) repository.getItemById(id) else null
            val item = ItemEntity(
                id = id,
                name = name.trim(),
                minPrice = minPrice,
                maxPrice = maxPrice,
                categoryName = categoryName.ifEmpty { "未分类" },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            repository.saveItem(item)
        }
    }

    fun deleteItem(item: ItemEntity) {
        viewModelScope.launch { repository.deleteItem(item) }
    }

    fun addCategory(name: String) {
        viewModelScope.launch { repository.addCategory(name) }
    }

    fun updateCategory(category: CategoryEntity, newName: String) {
        viewModelScope.launch { repository.updateCategory(category, newName) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { repository.deleteCategory(category) }
    }
}
