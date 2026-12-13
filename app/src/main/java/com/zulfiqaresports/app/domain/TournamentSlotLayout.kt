package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/** Shared layout dispatcher for the tournament modes currently supported by the app. */
object TournamentSlotLayout {
    fun supports(mode: String, format: String): Boolean = when (mode.uppercase()) {
        "BR" -> format.uppercase() in BrTeamLayout.supportedFormats()
        "CS" -> format.uppercase() in CsMatchLayout.supportedFormats()
        "LONE_WOLF" -> format.uppercase() in LoneWolfMatchLayout.supportedFormats()
        else -> false
    }

    fun playerCapacity(mode: String, format: String): Int = when (mode.uppercase()) {
        "BR" -> BrTeamLayout.PLAYER_CAPACITY
        "CS" -> CsMatchLayout.playerCapacity(format)
        "LONE_WOLF" -> LoneWolfMatchLayout.playerCapacity(format)
        else -> throw IllegalArgumentException("Tournament mode supported nahi hai: $mode")
    }

    fun teamSize(mode: String, format: String): Int = when (mode.uppercase()) {
        "BR" -> BrTeamLayout.teamSize(format)
        "CS" -> CsMatchLayout.teamSize(format)
        "LONE_WOLF" -> LoneWolfMatchLayout.teamSize(format)
        else -> throw IllegalArgumentException("Tournament mode supported nahi hai: $mode")
    }

    fun teamCount(mode: String, format: String): Int = when (mode.uppercase()) {
        "BR" -> BrTeamLayout.teamCount(format)
        "CS" -> CsMatchLayout.TEAM_COUNT
        "LONE_WOLF" -> LoneWolfMatchLayout.TEAM_COUNT
        else -> throw IllegalArgumentException("Tournament mode supported nahi hai: $mode")
    }

    fun isGrouped(mode: String, format: String): Boolean = when (mode.uppercase()) {
        "BR" -> format.uppercase() != BrTeamLayout.SOLO
        "CS", "LONE_WOLF" -> true
        else -> false
    }

    fun createSlots(mode: String, format: String, recordId: String, now: Long): List<RecordPlayerSlotEntity> =
        when (mode.uppercase()) {
            "BR" -> BrTeamLayout.createSlots(recordId, format, now)
            "CS" -> CsMatchLayout.createSlots(recordId, format, now)
            "LONE_WOLF" -> LoneWolfMatchLayout.createSlots(recordId, format, now)
            else -> throw IllegalArgumentException("Tournament mode supported nahi hai: $mode")
        }

    fun createTeams(mode: String, format: String, recordId: String, now: Long): List<RecordTeamEntity> =
        when (mode.uppercase()) {
            "BR" -> BrTeamLayout.createTeams(recordId, format, now)
            "CS" -> CsMatchLayout.createTeams(recordId, now)
            "LONE_WOLF" -> LoneWolfMatchLayout.createTeams(recordId, now)
            else -> throw IllegalArgumentException("Tournament mode supported nahi hai: $mode")
        }

    fun hasValidLayout(mode: String, format: String, slots: List<RecordPlayerSlotEntity>): Boolean =
        when (mode.uppercase()) {
            "BR" -> BrTeamLayout.hasValidLayout(format, slots)
            "CS" -> CsMatchLayout.hasValidLayout(format, slots)
            "LONE_WOLF" -> LoneWolfMatchLayout.hasValidLayout(format, slots)
            else -> false
        }

    fun expectedTeamNumbers(mode: String, format: String): Set<Int> =
        if (isGrouped(mode, format)) (1..teamCount(mode, format)).toSet() else emptySet()
}
