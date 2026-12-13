package com.gametoolbox.price.data.repository

import com.gametoolbox.price.data.AppDatabase
import com.gametoolbox.price.data.entity.CategoryEntity
import com.gametoolbox.price.data.entity.ItemEntity
import kotlinx.coroutines.flow.Flow

class PriceRepository(private val db: AppDatabase) {

    val categories: Flow<List<CategoryEntity>> = db.categoryDao().getAll()
    val items: Flow<List<ItemEntity>> = db.itemDao().getAll()

    suspend fun getItemById(id: Long): ItemEntity? = db.itemDao().getById(id)

    suspend fun saveItem(item: ItemEntity) {
        if (item.id == 0L) db.itemDao().insert(item) else db.itemDao().update(item)
    }

    suspend fun deleteItem(item: ItemEntity) = db.itemDao().delete(item)

    suspend fun addCategory(name: String): Long {
        val trimmed = name.trim()
        if (db.categoryDao().countByName(trimmed) > 0) return -1
        return db.categoryDao().insert(CategoryEntity(name = trimmed))
    }

    suspend fun updateCategory(old: CategoryEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        db.categoryDao().update(old.copy(name = trimmed))
        db.itemDao().renameCategory(old.name, trimmed)
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.itemDao().clearCategory(category.name, "未分类")
        db.categoryDao().delete(category)
    }
}
