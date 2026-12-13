package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/** CS has no BR elimination or points calculator: the Booyah team wins the match. */
data class CsMatchTeam(
    val teamNumber: Int,
    val members: List<RecordSlotRow>,
    val isWinner: Boolean
)

data class CsMatchOutcome(
    val record: RecordEntity,
    val teamSize: Int,
    val playerCapacity: Int,
    val assignedCount: Int,
    val winnerTeamNumber: Int?,
    val teams: List<CsMatchTeam>,
    val isRosterComplete: Boolean,
    val isFinal: Boolean
)

object CsMatchOutcomeCalculator {
    fun calculate(
        record: RecordEntity,
        slots: List<RecordSlotRow>,
        teamRows: List<RecordTeamEntity>
    ): CsMatchOutcome {
        require(record.tournamentMode == "CS" && record.tournamentFormat in CsMatchLayout.supportedFormats()) {
            "CS tournament required hai."
        }
        val teamSize = CsMatchLayout.teamSize(record.tournamentFormat)
        val capacity = CsMatchLayout.playerCapacity(record.tournamentFormat)
        val slotEntities = slots.map { it.slot }
        val validLayout = CsMatchLayout.hasValidLayout(record.tournamentFormat, slotEntities)
        val assigned = slots.filter { it.slot.playerId != null }
        val assignedIds = assigned.mapNotNull { it.slot.playerId }
        val assignedUids = assigned.mapNotNull { it.freeFireUid?.takeIf { uid -> uid.matches(Regex("^[0-9]{5,20}$")) } }
        val allPlayersAssigned = assigned.size == capacity && assignedIds.size == capacity && assignedIds.toSet().size == capacity
        val allUidsUnique = assignedUids.size == capacity && assignedUids.toSet().size == capacity
        val teamsByNumber = teamRows.associateBy { it.teamNumber }
        val teamRowsComplete = teamRows.size == CsMatchLayout.TEAM_COUNT && teamsByNumber.keys == setOf(1, 2)
        val membersByTeam = slots.filter { it.slot.teamNumber != null }.groupBy { it.slot.teamNumber!! }
        val teamViews = (1..CsMatchLayout.TEAM_COUNT).map { teamNumber ->
            CsMatchTeam(
                teamNumber = teamNumber,
                members = membersByTeam[teamNumber].orEmpty().sortedBy { it.slot.teamMemberPosition },
                isWinner = teamsByNumber[teamNumber]?.booyah == true
            )
        }
        val booyahTeams = teamRows.filter { it.booyah }
        val winner = booyahTeams.singleOrNull()?.teamNumber
        val placementsValid = teamRowsComplete && teamRows.all { team ->
            when (team.teamNumber) {
                winner -> team.placementNumber == 1
                else -> team.placementNumber == 2
            }
        }
        val rosterComplete = validLayout && allPlayersAssigned && allUidsUnique && teamRowsComplete &&
            teamViews.all { it.members.size == teamSize && it.members.all { member ->
                !member.playerName.isNullOrBlank() && member.freeFireUid?.matches(Regex("^[0-9]{5,20}$")) == true
            } }
        val final = rosterComplete && winner != null && winner in 1..2 && booyahTeams.size == 1 && placementsValid

        return CsMatchOutcome(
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
