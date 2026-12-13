package com.zulfiqaresports.app.data.local

data class RecordEntity(val id: String, val tournamentMode: String, val tournamentFormat: String)
data class RecordPlayerSlotEntity(
    val recordId: String,
    val slotNumber: Int,
    val playerId: String? = null,
    val kills: Int? = null,
    val teamNumber: Int? = null,
    val teamMemberPosition: Int? = null,
    val updatedAt: Long = 1L
)
data class RecordSlotRow(val slot: RecordPlayerSlotEntity, val playerName: String?, val freeFireUid: String?)
data class RecordTeamEntity(
    val recordId: String,
    val teamNumber: Int,
    val placementNumber: Int? = null,
    val booyah: Boolean = false,
    val updatedAt: Long
)
