package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/** Lone Wolf is a two-team result with no BR points and no CS Booyah rule. */
data class LoneWolfMatchTeam(
    val teamNumber: Int,
    val members: List<RecordSlotRow>,
    val isWinner: Boolean
)

data class LoneWolfMatchOutcome(
    val record: RecordEntity,
    val teamSize: Int,
    val playerCapacity: Int,
    val assignedCount: Int,
    val winnerTeamNumber: Int?,
    val teams: List<LoneWolfMatchTeam>,
    val isRosterComplete: Boolean,
    val isFinal: Boolean
)

object LoneWolfMatchOutcomeCalculator {
    private val validUid = Regex("^[0-9]{5,20}$")

    fun calculate(
        record: RecordEntity,
        slots: List<RecordSlotRow>,
        teamRows: List<RecordTeamEntity>
    ): LoneWolfMatchOutcome {
        require(record.tournamentMode == "LONE_WOLF" && record.tournamentFormat in LoneWolfMatchLayout.supportedFormats()) {
            "Lone Wolf tournament required hai."
        }
        val teamSize = LoneWolfMatchLayout.teamSize(record.tournamentFormat)
        val capacity = LoneWolfMatchLayout.playerCapacity(record.tournamentFormat)
        val validLayout = LoneWolfMatchLayout.hasValidLayout(record.tournamentFormat, slots.map { it.slot })
        val assigned = slots.filter { it.slot.playerId != null }
        val playerIds = assigned.mapNotNull { it.slot.playerId }
        val uids = assigned.mapNotNull { it.freeFireUid?.takeIf(validUid::matches) }
        val allPlayersAssigned = assigned.size == capacity && playerIds.size == capacity && playerIds.toSet().size == capacity
        val allUidsUnique = uids.size == capacity && uids.toSet().size == capacity
        val teamsByNumber = teamRows.associateBy { it.teamNumber }
        val teamRowsComplete = teamRows.size == LoneWolfMatchLayout.TEAM_COUNT && teamsByNumber.keys == setOf(1, 2)
        val membersByTeam = slots.filter { it.slot.teamNumber != null }.groupBy { it.slot.teamNumber!! }
        val teamViews = (1..LoneWolfMatchLayout.TEAM_COUNT).map { teamNumber ->
            LoneWolfMatchTeam(
                teamNumber = teamNumber,
                members = membersByTeam[teamNumber].orEmpty().sortedBy { it.slot.teamMemberPosition },
                isWinner = teamsByNumber[teamNumber]?.placementNumber == 1
            )
        }
        val placements = teamRows.mapNotNull { it.placementNumber }
        val winner = teamRows.singleOrNull { it.placementNumber == 1 }?.teamNumber
        val resultPending = placements.isEmpty() && teamRows.all { it.placementNumber == null }
        val resultValid = teamRowsComplete && teamRows.all { !it.booyah } &&
            (resultPending || (placements.toSet() == setOf(1, 2) && placements.size == 2 && winner != null && winner in 1..2))
        val rosterComplete = validLayout && allPlayersAssigned && allUidsUnique && teamRowsComplete &&
            teamViews.all { team -> team.members.size == teamSize && team.members.all { member ->
                !member.playerName.isNullOrBlank() && member.freeFireUid?.matches(validUid) == true
            } }
        val final = rosterComplete && resultValid && winner != null

        return LoneWolfMatchOutcome(
            record = record,
            teamSize = teamSize,
            playerCapacity = capacity,
            assignedCount = assigned.size,
            winnerTeamNumber = winner,
            teams = teamViews,
            isRosterComplete = rosterComplete,
            isFinal = final
        )
    }
}
