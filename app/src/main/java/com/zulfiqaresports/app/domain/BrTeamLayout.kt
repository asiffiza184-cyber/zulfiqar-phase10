package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/**
 * Defines the 48-player BR room layout. Duo/Squad group existing player slots;
 * they do not create duplicate player records or a second player registry.
 */
object BrTeamLayout {
    const val PLAYER_CAPACITY = 48
    const val SOLO = "SOLO"
    const val DUO = "DUO"
    const val SQUAD = "SQUAD"

    fun supportedFormats(): Set<String> = setOf(SOLO, DUO, SQUAD)

    fun teamSize(format: String): Int = when (format.uppercase()) {
        SOLO -> 1
        DUO -> 2
        SQUAD -> 4
        else -> throw IllegalArgumentException("BR format supported nahi hai: $format")
    }

    fun teamCount(format: String): Int = PLAYER_CAPACITY / teamSize(format)

    fun teamNumber(format: String, slotNumber: Int): Int? {
        require(slotNumber in 1..PLAYER_CAPACITY) { "Slot number 1 se 48 ke darmiyan hona chahiye." }
        val size = teamSize(format)
        return if (size == 1) null else ((slotNumber - 1) / size) + 1
    }

    fun memberPosition(format: String, slotNumber: Int): Int? {
        require(slotNumber in 1..PLAYER_CAPACITY) { "Slot number 1 se 48 ke darmiyan hona chahiye." }
        val size = teamSize(format)
        return if (size == 1) null else ((slotNumber - 1) % size) + 1
    }

    fun createSlots(recordId: String, format: String, now: Long): List<RecordPlayerSlotEntity> {
        val size = teamSize(format)
        return (1..PLAYER_CAPACITY).map { slot ->
            RecordPlayerSlotEntity(
                recordId = recordId,
                slotNumber = slot,
                updatedAt = now,
                teamNumber = if (size == 1) null else ((slot - 1) / size) + 1,
                teamMemberPosition = if (size == 1) null else ((slot - 1) % size) + 1
            )
        }
    }

    fun createTeams(recordId: String, format: String, now: Long): List<RecordTeamEntity> {
        val size = teamSize(format)
        if (size == 1) return emptyList()
        return (1..teamCount(format)).map { teamNumber ->
            RecordTeamEntity(recordId = recordId, teamNumber = teamNumber, updatedAt = now)
        }
    }

    fun hasValidLayout(format: String, slots: List<RecordPlayerSlotEntity>): Boolean {
        if (slots.size != PLAYER_CAPACITY || slots.map { it.slotNumber }.toSet() != (1..PLAYER_CAPACITY).toSet()) return false
        val size = runCatching { teamSize(format) }.getOrNull() ?: return false
        return slots.all { slot ->
            val expectedTeam = if (size == 1) null else ((slot.slotNumber - 1) / size) + 1
            val expectedPosition = if (size == 1) null else ((slot.slotNumber - 1) % size) + 1
            slot.teamNumber == expectedTeam && slot.teamMemberPosition == expectedPosition
        }
    }
}
