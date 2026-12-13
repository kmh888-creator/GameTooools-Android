package com.gametoolbox.price.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minPrice: Double,
    val maxPrice: Double,
    val categoryName: String,
    val createdAt: Long,
    val updatedAt: Long
)
