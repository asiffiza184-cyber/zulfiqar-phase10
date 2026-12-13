package com.zulfiqaresports.app.data.local

data class RecordEntity(
    val id: String,
    val tournamentMode: String,
    val tournamentFormat: String
)

data class RecordPlayerSlotEntity(
    val recordId: String,
    val slotNumber: Int,
    val playerId: String? = null,
    val updatedAt: Long,
    val teamNumber: Int? = null,
    val teamMemberPosition: Int? = null
)

data class RecordTeamEntity(
    val recordId: String,
    val teamNumber: Int,
    val placementNumber: Int? = null,
    val booyah: Boolean = false,
    val updatedAt: Long
)

data class RecordSlotRow(
    val slot: RecordPlayerSlotEntity,
    val playerName: String?,
    val freeFireUid: String?
)
