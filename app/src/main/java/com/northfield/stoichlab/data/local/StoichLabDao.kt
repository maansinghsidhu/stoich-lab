package com.northfield.stoichlab.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface StoichLabDao {
    @Query("SELECT * FROM lab_workbooks ORDER BY updatedAtMillis DESC")
    fun observeWorkbooks(): Flow<List<LabWorkbookEntity>>

    @Query("SELECT * FROM lab_workbooks ORDER BY updatedAtMillis DESC")
    suspend fun getAllWorkbooks(): List<LabWorkbookEntity>

    @Upsert
    suspend fun upsertWorkbook(item: LabWorkbookEntity)

    @Upsert
    suspend fun upsertWorkbooks(items: List<LabWorkbookEntity>)

    @Query("DELETE FROM lab_workbooks WHERE id = :id")
    suspend fun deleteWorkbook(id: String)

    @Query("SELECT * FROM saved_titrations ORDER BY updatedAtMillis DESC")
    fun observeTitrations(): Flow<List<SavedTitrationEntity>>

    @Query("SELECT * FROM saved_titrations ORDER BY updatedAtMillis DESC")
    suspend fun getAllTitrations(): List<SavedTitrationEntity>

    @Upsert
    suspend fun upsertTitration(item: SavedTitrationEntity)

    @Upsert
    suspend fun upsertTitrations(items: List<SavedTitrationEntity>)

    @Query("DELETE FROM saved_titrations WHERE id = :id")
    suspend fun deleteTitration(id: String)

    @Query("SELECT * FROM reaction_presets ORDER BY updatedAtMillis DESC")
    fun observePresets(): Flow<List<ReactionPresetEntity>>

    @Upsert
    suspend fun upsertPreset(item: ReactionPresetEntity)

    @Upsert
    suspend fun upsertPresets(items: List<ReactionPresetEntity>)
}
