package com.gametoolbox.price.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.gametoolbox.price.data.dao.CategoryDao
import com.gametoolbox.price.data.dao.ItemDao
import com.gametoolbox.price.data.entity.CategoryEntity
import com.gametoolbox.price.data.entity.ItemEntity

@Database(entities = [CategoryEntity::class, ItemEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun itemDao(): ItemDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "game_tools.db"
                ).build().also { INSTANCE = it }
            }
    }
}
