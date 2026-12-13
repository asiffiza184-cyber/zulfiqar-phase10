package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity

/**
 * BR team scoring policy for the current team formats.
 * Duo placements are scored across 24 teams; Squad placements across 12 teams.
 * Team placement points + each member's kills (summed) + one +2 Booyah team bonus.
 * This is deliberately separate from the unchanged 48-player Solo calculator.
 */
data class BrTeamMemberScore(
    val slotNumber: Int,
    val playerId: String,
    val playerName: String,
    val uid: String,
    val kills: Int,
    val killPoints: Int
)

data class BrRankedTeam(
    val rank: Int,
    val teamNumber: Int,
    val placementNumber: Int,
    val placementPoints: Int,
    val members: List<BrTeamMemberScore>,
    val totalKills: Int,
    val killPoints: Int,
    val booyah: Boolean,
    val booyahPoints: Int,
    val totalPoints: Int
)

data class BrTeamRanking(
    val record: RecordEntity,
    val teamCount: Int,
    val teamSize: Int,
    val assignedCount: Int,
    val completeCount: Int,
    val isFinal: Boolean,
    val duplicatePlacements: Set<Int>,
    val teams: List<BrRankedTeam>
)

object BrTeamScoring {
    const val KILL_POINTS_PER_KILL = 1
    const val BOOYAH_BONUS_POINTS = 2

    fun calculate(
        record: RecordEntity,
        slots: List<RecordSlotRow>,
        teamRows: List<RecordTeamEntity>
    ): BrTeamRanking {
        require(record.tournamentMode == "BR" && record.tournamentFormat in setOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD)) {
            "BR Duo ya Squad tournament required hai."
        }
        val teamSize = BrTeamLayout.teamSize(record.tournamentFormat)
        val teamCount = BrTeamLayout.teamCount(record.tournamentFormat)
        val slotEntities = slots.map { it.slot }
        val validLayout = BrTeamLayout.hasValidLayout(record.tournamentFormat, slotEntities)
        val assigned = slots.filter { it.slot.playerId != null }
        val teamRowsByNumber = teamRows.associateBy { it.teamNumber }
        val allTeamRowsPresent = teamRows.size == teamCount && teamRowsByNumber.keys == (1..teamCount).toSet()
        val membersByTeam = slots.filter { it.slot.teamNumber != null }
            .groupBy { it.slot.teamNumber!! }

        val duplicatePlacements = teamRows.filter { it.placementNumber != null }
            .groupingBy { it.placementNumber!! }.eachCount().filterValues { it > 1 }.keys

        val scoredTeams = (1..teamCount).mapNotNull teamLoop@ { teamNumber ->
            val members = membersByTeam[teamNumber].orEmpty().sortedBy { it.slot.teamMemberPosition }
            val team = teamRowsByNumber[teamNumber] ?: return@teamLoop null
            val memberScores = members.mapNotNull memberLoop@ { row ->
                val kills = row.slot.kills ?: return@memberLoop null
                val playerId = row.slot.playerId ?: return@memberLoop null
                val playerName = row.playerName?.takeIf(String::isNotBlank) ?: return@memberLoop null
                val uid = row.freeFireUid?.takeIf { it.matches(Regex("^[0-9]{5,20}$")) } ?: return@memberLoop null
                if (kills !in 0..MatchStatValidator.MAX_KILLS) return@memberLoop null
                BrTeamMemberScore(row.slot.slotNumber, playerId, playerName, uid, kills, kills * KILL_POINTS_PER_KILL)
            }
            val placement = team.placementNumber ?: return@teamLoop null
            if (placement !in 1..teamCount || memberScores.size != teamSize) return@teamLoop null
            val teamKills = memberScores.sumOf { it.kills }
            val placementPoints = teamCount + 1 - placement
            val booyahPoints = if (team.booyah) BOOYAH_BONUS_POINTS else 0
            BrRankedTeam(
                rank = 0,
                teamNumber = teamNumber,
                placementNumber = placement,
                placementPoints = placementPoints,
                members = memberScores,
                totalKills = teamKills,
                killPoints = teamKills * KILL_POINTS_PER_KILL,
                booyah = team.booyah,
                booyahPoints = booyahPoints,
                totalPoints = placementPoints + teamKills * KILL_POINTS_PER_KILL + booyahPoints
            )
        }.sortedWith(compareByDescending<BrRankedTeam> { it.totalPoints }.thenBy { it.teamNumber })

        var currentRank = 0
        var previousPoints: Int? = null
        val ranked = scoredTeams.mapIndexed { index, team ->
            if (previousPoints != team.totalPoints) currentRank = index + 1
            previousPoints = team.totalPoints
            team.copy(rank = currentRank)
        }

        val allPlayersAssigned = assigned.size == BrTeamLayout.PLAYER_CAPACITY &&
            assigned.mapNotNull { it.slot.playerId }.toSet().size == BrTeamLayout.PLAYER_CAPACITY
        val allUidsUnique = assigned.mapNotNull { it.freeFireUid }.let { it.size == BrTeamLayout.PLAYER_CAPACITY && it.toSet().size == it.size }
        val allKillsEntered = assigned.size == BrTeamLayout.PLAYER_CAPACITY && assigned.all {
            it.slot.kills != null && it.slot.kills in 0..MatchStatValidator.MAX_KILLS
        }
        val placements = teamRows.mapNotNull { it.placementNumber }
        val allPlacementsValid = placements.size == teamCount && placements.toSet() == (1..teamCount).toSet() && duplicatePlacements.isEmpty()
        val booyahTeams = teamRows.filter { it.booyah }
        val validBooyah = booyahTeams.size == 1 && booyahTeams.single().placementNumber == 1
        val membersComplete = ranked.size == teamCount && ranked.all { it.members.size == teamSize }

        return BrTeamRanking(
            record = record,
            teamCount = teamCount,
            teamSize = teamSize,
            assignedCount = assigned.size,
            completeCount = assigned.count { it.slot.kills != null },
            isFinal = validLayout && allTeamRowsPresent && allPlayersAssigned && allUidsUnique &&
                allKillsEntered && allPlacementsValid && validBooyah && membersComplete,
            duplicatePlacements = duplicatePlacements,
            teams = ranked
        )
    }

    fun placementPoints(format: String, placementNumber: Int): Int {
        val count = BrTeamLayout.teamCount(format)
        require(placementNumber in 1..count) { "Placement 1 se $count teams ke darmiyan hona chahiye." }
        return count + 1 - placementNumber
    }
}
