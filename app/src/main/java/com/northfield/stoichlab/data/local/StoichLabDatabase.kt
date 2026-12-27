package com.northfield.stoichlab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LabWorkbookEntity::class,
        SavedTitrationEntity::class,
        ReactionPresetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class StoichLabDatabase : RoomDatabase() {
    abstract fun dao(): StoichLabDao

    companion object {
        @Volatile
        private var instance: StoichLabDatabase? = null

        fun getInstance(context: Context): StoichLabDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StoichLabDatabase::class.java,
                    "stoich_lab.db",
                ).build().also { instance = it }
            }
        }
    }
}
