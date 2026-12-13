package com.zulfiqaresports.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scoring_settings")
data class ScoringSettingsEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = DEFAULT_ID,

    @ColumnInfo(name = "kills_weight")
    val killsWeight: Int = 100,

    @ColumnInfo(name = "damage_weight")
    val damageWeight: Int = 0,

    @ColumnInfo(name = "survival_weight")
    val survivalWeight: Int = 0,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_ID = "default"
    }
}
