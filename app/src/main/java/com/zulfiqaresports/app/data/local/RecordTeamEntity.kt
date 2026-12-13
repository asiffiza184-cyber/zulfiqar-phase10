package com.zulfiqaresports.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Normalized team-level match outcome. Player kills remain on their own slot rows. */
@Entity(
    tableName = "record_teams",
    primaryKeys = ["record_id", "team_number"],
    indices = [Index(value = ["record_id", "placement_number"])],
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["record_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecordTeamEntity(
    @ColumnInfo(name = "record_id") val recordId: String,
    @ColumnInfo(name = "team_number") val teamNumber: Int,
    @ColumnInfo(name = "placement_number") val placementNumber: Int? = null,
    @ColumnInfo(name = "booyah", defaultValue = "0") val booyah: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
