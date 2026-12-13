package com.zulfiqaresports.app.results.domain

import com.zulfiqaresports.app.results.model.ResultReport
import com.zulfiqaresports.app.domain.CsMatchLayout
import com.zulfiqaresports.app.domain.LoneWolfMatchLayout

object ResultReportValidator {
    const val REQUIRED_PLAYER_COUNT = 48

    /** Public export is possible only for a complete and internally consistent mode-specific result. */
    fun validateFinalReport(report: ResultReport) {
        require(report.recordId.isNotBlank()) { "Record ID is missing." }
        require(report.recordName.isNotBlank()) { "Record name is missing." }
        when (report.tournamentMode) {
            "BR" -> when (report.tournamentFormat) {
                "SOLO" -> validateSolo(report)
                "DUO", "SQUAD" -> validateTeam(report)
                else -> throw IllegalArgumentException("Unsupported BR report format: ${report.tournamentFormat}")
            }
            "CS" -> validateCs(report)
            "LONE_WOLF" -> validateLoneWolf(report)
            else -> throw IllegalArgumentException("Unsupported tournament mode: ${report.tournamentMode}")
        }
    }

    private fun validateSolo(report: ResultReport) {
        require(report.teams.isEmpty()) { "Solo report cannot contain team rows." }
        require(report.players.size == REQUIRED_PLAYER_COUNT) {
            "A Solo final report requires exactly $REQUIRED_PLAYER_COUNT players. Found ${report.players.size}."
        }

        val normalizedUids = report.players.map { it.uid.trim() }
        require(normalizedUids.none { it.isEmpty() }) { "One or more Free Fire UIDs are missing." }
        require(normalizedUids.distinct().size == normalizedUids.size) {
            "Duplicate Free Fire UIDs were found in this record."
        }
        val eliminationNumbers = report.players.map { it.eliminationNumber }
        require(eliminationNumbers.toSet() == (1..48).toSet()) {
            "Every elimination number from 1 to 48 must appear exactly once."
        }
        require(report.players.count { it.booyah } == 1) { "Exactly one Booyah winner is required." }

        report.players.forEachIndexed { index, player ->
            require(player.playerId.isNotBlank()) { "Player ${index + 1} has no player ID." }
            require(player.displayName.isNotBlank()) { "Player ${index + 1} has no display name." }
            require(player.eliminationNumber in 1..48) { "Elimination number is invalid for ${player.displayName}." }
            require(player.kills >= 0) { "Kills cannot be negative for ${player.displayName}." }
            require(player.eliminationPoints == 49 - player.eliminationNumber) {
                "Elimination points do not match the elimination number for ${player.displayName}."
            }
            require(player.killPoints == player.kills) {
                "Kill points do not match kills for ${player.displayName}."
            }
            require(!player.booyah || player.eliminationNumber == 1) {
                "Booyah can only be assigned to elimination number 1."
            }
            require(player.booyahPoints == if (player.booyah) 2 else 0) {
                "Booyah bonus is invalid for ${player.displayName}."
            }
            require(player.totalPoints == player.eliminationPoints + player.killPoints + player.booyahPoints) {
                "Total points are inconsistent for ${player.displayName}."
            }
        }
    }

    private fun validateCs(report: ResultReport) {
        require(report.tournamentFormat in CsMatchLayout.supportedFormats()) { "Unsupported CS format: ${report.tournamentFormat}" }
        require(report.players.isEmpty()) { "CS report cannot contain BR Solo player ranking rows." }
        require(report.teams.size == 2 && report.teams.map { it.teamNumber }.toSet() == setOf(1, 2)) {
            "CS result report must contain exactly Team 1 and Team 2."
        }
        require(report.teams.map { it.placementNumber }.toSet() == setOf(1, 2)) {
            "CS result must identify one winner and one runner-up."
        }
        val winner = report.teams.singleOrNull { it.booyah }
        require(winner != null && winner.placementNumber == 1 && report.winnerTeamNumber == winner.teamNumber) {
            "CS winner must be the single team awarded Booyah."
        }
        val teamSize = CsMatchLayout.teamSize(report.tournamentFormat)
        val allMembers = report.teams.flatMap { it.members }
        require(report.teams.all { it.members.size == teamSize }) {
            "Each CS team must contain exactly $teamSize players."
        }
        require(allMembers.size == CsMatchLayout.playerCapacity(report.tournamentFormat)) {
            "CS report player count does not match the selected format."
        }
        require(allMembers.all { it.playerId.isNotBlank() && it.displayName.isNotBlank() && it.uid.matches(Regex("^[0-9]{5,20}$")) }) {
            "CS report contains a missing or invalid player identity."
        }
        require(allMembers.map { it.playerId }.distinct().size == allMembers.size && allMembers.map { it.uid }.distinct().size == allMembers.size) {
            "CS report contains duplicate player IDs or UIDs."
        }
        report.teams.forEach { team ->
            require(team.members.map { it.slotNumber }.toSet() == (if (team.teamNumber == 1) 1..teamSize else (teamSize + 1)..(teamSize * 2)).toSet()) {
                "CS team ${team.teamNumber} contains members assigned to the wrong slots."
            }
            require(team.members.all { it.kills == 0 } && team.totalKills == 0 && team.killPoints == 0 &&
                team.placementPoints == 0 && team.booyahPoints == 0 && team.totalPoints == 0) {
                "CS report must not contain BR scoring values."
            }
        }
    }

    private fun validateLoneWolf(report: ResultReport) {
        require(report.tournamentFormat in LoneWolfMatchLayout.supportedFormats()) {
            "Unsupported Lone Wolf format: ${report.tournamentFormat}"
        }
        require(report.players.isEmpty()) { "Lone Wolf report cannot contain BR Solo ranking rows." }
        require(report.teams.size == 2 && report.teams.map { it.teamNumber }.toSet() == setOf(1, 2)) {
            "Lone Wolf report must contain exactly Team 1 and Team 2."
        }
        require(report.teams.map { it.placementNumber }.toSet() == setOf(1, 2)) {
            "Lone Wolf result must identify one winner and one runner-up."
        }
        val winner = report.teams.singleOrNull { it.placementNumber == 1 }
        require(winner != null && report.winnerTeamNumber == winner.teamNumber && report.teams.none { it.booyah }) {
            "Lone Wolf winner must match the manually selected first-place team; Booyah is not used."
        }
        val teamSize = LoneWolfMatchLayout.teamSize(report.tournamentFormat)
        val allMembers = report.teams.flatMap { it.members }
        require(report.teams.all { it.members.size == teamSize }) {
            "Each Lone Wolf team must contain exactly $teamSize players."
        }
        require(allMembers.size == LoneWolfMatchLayout.playerCapacity(report.tournamentFormat)) {
            "Lone Wolf player count does not match the selected format."
        }
        require(allMembers.all { it.playerId.isNotBlank() && it.displayName.isNotBlank() && it.uid.matches(Regex("^[0-9]{5,20}$")) }) {
            "Lone Wolf report contains a missing or invalid player identity."
        }
        require(allMembers.map { it.playerId }.distinct().size == allMembers.size && allMembers.map { it.uid }.distinct().size == allMembers.size) {
            "Lone Wolf report contains duplicate player IDs or UIDs."
        }
        report.teams.forEach { team ->
            val expectedSlots = if (team.teamNumber == 1) 1..teamSize else (teamSize + 1)..(teamSize * 2)
            require(team.members.map { it.slotNumber }.toSet() == expectedSlots.toSet()) {
                "Lone Wolf team ${team.teamNumber} contains members assigned to the wrong slots."
            }
            require(team.members.all { it.kills == 0 } && team.totalKills == 0 && team.killPoints == 0 &&
                team.placementPoints == 0 && team.booyahPoints == 0 && team.totalPoints == 0) {
                "Lone Wolf report must not contain BR/CS scoring values."
            }
        }
    }

    private fun validateTeam(report: ResultReport) {
        require(report.players.isEmpty()) { "Duo/Squad team report cannot contain Solo player ranking rows." }
        val teamCount = if (report.tournamentFormat == "DUO") 24 else 12
        val teamSize = if (report.tournamentFormat == "DUO") 2 else 4
        require(report.teams.size == teamCount) {
            "A ${report.tournamentFormat} final report requires exactly $teamCount teams. Found ${report.teams.size}."
        }
        require(report.teams.map { it.teamNumber }.toSet() == (1..teamCount).toSet()) {
            "Team numbers must be unique and complete."
        }
        require(report.teams.map { it.placementNumber }.toSet() == (1..teamCount).toSet()) {
            "Every team placement from 1 to $teamCount must appear exactly once."
        }
        require(report.teams.count { it.booyah } == 1 && report.teams.single { it.booyah }.placementNumber == 1) {
            "Exactly one Booyah team is required, and it must have placement 1."
        }

        val members = report.teams.flatMap { it.members }
        require(members.size == REQUIRED_PLAYER_COUNT) { "A team report requires 48 player members." }
        require(members.map { it.playerId }.all(String::isNotBlank) && members.map { it.playerId }.distinct().size == REQUIRED_PLAYER_COUNT) {
            "Team report contains missing or duplicate player IDs."
        }
        require(members.map { it.uid }.all { it.matches(Regex("^[0-9]{5,20}$")) } && members.map { it.uid }.distinct().size == REQUIRED_PLAYER_COUNT) {
            "Team report contains missing or duplicate Free Fire UIDs."
        }
        require(members.map { it.slotNumber }.toSet() == (1..REQUIRED_PLAYER_COUNT).toSet()) {
            "Team report must contain every player slot from 1 to 48 exactly once."
        }
        require(report.teams.all { team -> team.members.size == teamSize }) {
            "Every ${report.tournamentFormat} team must contain exactly $teamSize members."
        }
        require(report.teams.all { team ->
            team.members.all { member -> ((member.slotNumber - 1) / teamSize) + 1 == team.teamNumber }
        }) { "A player is assigned to the wrong team in this result report." }

        report.teams.forEach { team ->
            require(team.teamNumber in 1..teamCount) { "Team number is outside the valid range." }
            require(team.placementNumber in 1..teamCount) { "Team placement is outside the valid range." }
            require(team.members.all { it.displayName.isNotBlank() && it.slotNumber in 1..48 && it.kills in 0..999 }) {
                "A team member has invalid identity, slot or kills."
            }
            val expectedPlacementPoints = teamCount + 1 - team.placementNumber
            require(team.placementPoints == expectedPlacementPoints) { "Team placement points are inconsistent." }
            val expectedKills = team.members.sumOf { it.kills }
            require(team.totalKills == expectedKills && team.killPoints == expectedKills) { "Team kill totals are inconsistent." }
            require(team.booyahPoints == if (team.booyah) 2 else 0) { "Team Booyah bonus is inconsistent." }
            require(team.totalPoints == team.placementPoints + team.killPoints + team.booyahPoints) {
                "Team ${team.teamNumber} total points are inconsistent."
            }
        }
    }
}
