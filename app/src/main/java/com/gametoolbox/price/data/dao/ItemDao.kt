package com.gametoolbox.price.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gametoolbox.price.data.entity.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: Long): ItemEntity?

    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Delete
    suspend fun delete(item: ItemEntity)

    @Query("UPDATE items SET categoryName = :newName WHERE categoryName = :oldName")
    suspend fun renameCategory(oldName: String, newName: String)

    @Query("UPDATE items SET categoryName = :fallback WHERE categoryName = :deletedName")
    suspend fun clearCategory(deletedName: String, fallback: String)
}
