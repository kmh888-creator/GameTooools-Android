package com.gametoolbox.price.ui.price

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gametoolbox.price.data.AppDatabase
import com.gametoolbox.price.data.entity.CategoryEntity
import com.gametoolbox.price.data.entity.ItemEntity
import com.gametoolbox.price.data.repository.PriceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 界面状态：先按搜索词过滤，再在搜索结果内按类型筛选。
 * 筛选下拉的可选类型同样只取搜索结果中出现过的类型，搜索隐藏的结果不参与筛选。
 */
data class PriceUiState(
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val allItems: List<ItemEntity> = emptyList()
) {
    /** 搜索命中的物品（尚未按类型筛选） */
    val searchedItems: List<ItemEntity>
        get() {
            val q = searchQuery.trim()
            return if (q.isEmpty()) allItems
            else allItems.filter { it.name.contains(q, ignoreCase = true) }
        }

    /** 当前可筛选的类型：只取搜索结果中出现过的类型 */
    val availableCategories: List<String>
        get() = searchedItems.map { it.categoryName }.distinct().sorted()

    /** 最终展示列表 */
    val visibleItems: List<ItemEntity>
        get() = selectedCategory?.let { cat ->
            searchedItems.filter { it.categoryName == cat }
        } ?: searchedItems

    fun itemById(id: Long): ItemEntity? = allItems.firstOrNull { it.id == id }
}

class PriceViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = PriceRepository(AppDatabase.get(app))

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PriceUiState> = combine(
        repository.items,
        repository.categories,
        searchQuery,
        selectedCategory
    ) { items, categories, query, category ->
        val snapshot = PriceUiState(
            searchQuery = query,
            selectedCategory = category,
            categories = categories,
            allItems = items
        )
        // 选中类型被搜索排除后，自动回到“全部”
        val validCategory = category?.takeIf { it in snapshot.availableCategories }
        snapshot.copy(selectedCategory = validCategory)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PriceUiState()
    )

    fun onSearchChange(query: String) {
        searchQuery.value = query
    }

    fun onSelectCategory(category: String?) {
        selectedCategory.value = category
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
            repository.saveItem(
                ItemEntity(
                    id = id,
                    name = name.trim(),
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    categoryName = categoryName.ifBlank { "未分类" },
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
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
