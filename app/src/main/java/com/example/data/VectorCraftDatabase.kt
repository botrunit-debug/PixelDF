package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class VectorCraftDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var INSTANCE: VectorCraftDatabase? = null

        fun getInstance(context: Context): VectorCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VectorCraftDatabase::class.java,
                    "vectorcraft_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
