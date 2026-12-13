package com.zulfiqaresports.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "records",
    indices = [Index(value = ["display_id"], unique = true)]
)
data class RecordEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "display_id")
    val displayId: String,

    @ColumnInfo(name = "record_name")
    val recordName: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    // Immutable per-record scoring snapshot. Global defaults only affect new records.
    @ColumnInfo(name = "kills_weight", defaultValue = "50")
    val killsWeight: Int = 50,

    @ColumnInfo(name = "damage_weight", defaultValue = "30")
    val damageWeight: Int = 30,

    @ColumnInfo(name = "survival_weight", defaultValue = "20")
    val survivalWeight: Int = 20,

    @ColumnInfo(name = "lifecycle_status", defaultValue = "'ACTIVE'")
    val lifecycleStatus: String = "ACTIVE",

    @ColumnInfo(name = "finalized_at")
    val finalizedAt: Long? = null,

    @ColumnInfo(name = "archived_at")
    val archivedAt: Long? = null,

    @ColumnInfo(name = "status_before_archive")
    val statusBeforeArchive: String? = null,

    @ColumnInfo(name = "reopened_at")
    val reopenedAt: Long? = null,

    @ColumnInfo(name = "reopen_reason")
    val reopenReason: String? = null,

    // 1 = preserved historical weighted records; 2 = elimination + kills + Booyah.
    @ColumnInfo(name = "scoring_version", defaultValue = "1")
    val scoringVersion: Int = 1,

    // Historical records remain BR/SOLO; new records persist the selected supported mode and format.
    @ColumnInfo(name = "tournament_mode", defaultValue = "'BR'")
    val tournamentMode: String = "BR",

    @ColumnInfo(name = "tournament_format", defaultValue = "'SOLO'")
    val tournamentFormat: String = "SOLO"
)
