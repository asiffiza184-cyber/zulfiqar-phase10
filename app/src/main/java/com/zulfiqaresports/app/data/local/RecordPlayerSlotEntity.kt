package com.zulfiqaresports.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "record_player_slots",
    primaryKeys = ["record_id", "slot_number"],
    indices = [
        Index(value = ["record_id", "player_id"], unique = true),
        Index(value = ["player_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = RecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["record_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class RecordPlayerSlotEntity(
    @ColumnInfo(name = "record_id")
    val recordId: String,

    @ColumnInfo(name = "slot_number")
    val slotNumber: Int,

    @ColumnInfo(name = "player_id")
    val playerId: String? = null,

    @ColumnInfo(name = "assigned_at")
    val assignedAt: Long? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "kills")
    val kills: Int? = null,

    @ColumnInfo(name = "damage")
    val damage: Int? = null,

    @ColumnInfo(name = "survival_seconds")
    val survivalSeconds: Int? = null,

    @ColumnInfo(name = "booyah")
    val booyah: Boolean? = null,

    @ColumnInfo(name = "stats_updated_at")
    val statsUpdatedAt: Long? = null,

    // Appended to keep existing positional constructor calls source-compatible.
    // Registry edits later must not rewrite historical report identity.
    @ColumnInfo(name = "player_name_snapshot")
    val playerNameSnapshot: String? = null,

    @ColumnInfo(name = "free_fire_uid_snapshot")
    val freeFireUidSnapshot: String? = null,

    @ColumnInfo(name = "elimination_number")
    val eliminationNumber: Int? = null,

    // Null for Solo. Duo/Squad use these fields to group 48 canonical player slots.
    @ColumnInfo(name = "team_number")
    val teamNumber: Int? = null,

    @ColumnInfo(name = "team_member_position")
    val teamMemberPosition: Int? = null
)
