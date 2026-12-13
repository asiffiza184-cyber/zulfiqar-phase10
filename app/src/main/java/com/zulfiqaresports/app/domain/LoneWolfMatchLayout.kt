package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/** Two-team Lone Wolf layouts. Winner selection is a manual admin-recorded result. */
object LoneWolfMatchLayout {
    const val ONE_V_ONE = "1V1"
    const val TWO_V_TWO = "2V2"
    const val TEAM_COUNT = 2

    fun supportedFormats(): Set<String> = setOf(ONE_V_ONE, TWO_V_TWO)

    fun teamSize(format: String): Int = when (format.uppercase()) {
        ONE_V_ONE -> 1
        TWO_V_TWO -> 2
        else -> throw IllegalArgumentException("Lone Wolf format supported nahi hai: $format")
    }

    fun playerCapacity(format: String): Int = TEAM_COUNT * teamSize(format)

    fun teamNumber(format: String, slotNumber: Int): Int {
        val size = teamSize(format)
        require(slotNumber in 1..playerCapacity(format)) { "Lone Wolf slot range valid nahi hai." }
        return ((slotNumber - 1) / size) + 1
    }

    fun memberPosition(format: String, slotNumber: Int): Int {
        val size = teamSize(format)
        require(slotNumber in 1..playerCapacity(format)) { "Lone Wolf slot range valid nahi hai." }
        return ((slotNumber - 1) % size) + 1
    }

    fun createSlots(recordId: String, format: String, now: Long): List<RecordPlayerSlotEntity> =
        (1..playerCapacity(format)).map { slot ->
            RecordPlayerSlotEntity(
                recordId = recordId,
                slotNumber = slot,
                updatedAt = now,
                teamNumber = teamNumber(format, slot),
                teamMemberPosition = memberPosition(format, slot)
            )
        }

    fun createTeams(recordId: String, now: Long): List<RecordTeamEntity> =
        (1..TEAM_COUNT).map { number ->
            RecordTeamEntity(recordId = recordId, teamNumber = number, updatedAt = now)
        }

    fun hasValidLayout(format: String, slots: List<RecordPlayerSlotEntity>): Boolean {
        val capacity = runCatching { playerCapacity(format) }.getOrNull() ?: return false
        if (slots.size != capacity || slots.map { it.slotNumber }.toSet() != (1..capacity).toSet()) return false
        return slots.all { slot ->
            slot.teamNumber == teamNumber(format, slot.slotNumber) &&
                slot.teamMemberPosition == memberPosition(format, slot.slotNumber)
        }
    }
}
