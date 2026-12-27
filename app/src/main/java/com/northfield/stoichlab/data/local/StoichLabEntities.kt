package com.northfield.stoichlab.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "lab_workbooks")
data class LabWorkbookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val formula: String,
    val molarMassGPerMol: Double,
    val equation: String,
    val limitingReagent: String,
    val theoreticalYieldG: Double,
    val percentYield: Double?,
    val notes: String,
    val updatedAtMillis: Long,
)

@Serializable
@Entity(tableName = "saved_titrations")
data class SavedTitrationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val systemName: String,
    val analyteMolarity: Double,
    val analyteVolumeMl: Double,
    val titrantMolarity: Double,
    val pka: Double,
    val eqVolumeMl: Double,
    val eqPh: Double,
    val indicator: String,
    val updatedAtMillis: Long,
)

@Serializable
@Entity(tableName = "reaction_presets")
data class ReactionPresetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val rawEquation: String,
    val defaultMassesJson: String,
    val updatedAtMillis: Long,
)
