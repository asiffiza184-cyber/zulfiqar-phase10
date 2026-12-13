import com.zulfiqaresports.app.data.local.*
import com.zulfiqaresports.app.domain.*
import com.zulfiqaresports.app.results.domain.ResultReportValidator
import com.zulfiqaresports.app.results.model.ResultReport
import com.zulfiqaresports.app.results.model.ResultTeam
import com.zulfiqaresports.app.results.model.ResultTeamMember

fun makeFixture(format: String): Pair<List<RecordSlotRow>, List<RecordTeamEntity>> {
    val size = BrTeamLayout.teamSize(format)
    val count = BrTeamLayout.teamCount(format)
    val rows = (1..48).map { slot ->
        val team = ((slot - 1) / size) + 1
        val member = ((slot - 1) % size) + 1
        val entity = RecordPlayerSlotEntity("r", slot, "p$slot", (slot % 5), team, member)
        RecordSlotRow(entity, "Player $slot", (100000 + slot).toString())
    }
    val teams = (1..count).map { team ->
        RecordTeamEntity("r", team, team, team == 1, 100L)
    }
    return rows to teams
}

fun main() {
    for (format in listOf(BrTeamLayout.DUO, BrTeamLayout.SQUAD)) {
        val (rows, teams) = makeFixture(format)
        val record = RecordEntity("r", "BR", format)
        val ranking = BrTeamScoring.calculate(record, rows, teams)
        check(ranking.isFinal) { "$format should be final with a complete valid dataset" }
        check(ranking.teams.size == BrTeamLayout.teamCount(format))
        val winner = ranking.teams.single { it.teamNumber == 1 }
        check(winner.placementNumber == 1)
        check(winner.placementPoints == BrTeamLayout.teamCount(format))
        check(winner.booyahPoints == 2)
        check(winner.totalKills == winner.members.sumOf { it.kills })
        check(winner.totalPoints == winner.placementPoints + winner.totalKills + 2)
        val duplicatePlacement = teams.map { if (it.teamNumber == 2) it.copy(placementNumber = 1) else it }
        check(!BrTeamScoring.calculate(record, rows, duplicatePlacement).isFinal)
        val missingKill = rows.map { if (it.slot.slotNumber == 48) it.copy(slot = it.slot.copy(kills = null)) else it }
        check(!BrTeamScoring.calculate(record, missingKill, teams).isFinal)
        val invalidBooyah = teams.map { if (it.teamNumber == 1) it.copy(booyah = false) else it.copy(booyah = it.teamNumber == 2) }
        check(!BrTeamScoring.calculate(record, rows, invalidBooyah).isFinal)
        val report = ResultReport(
            recordId = "ZFQ-TEST", recordName = "Scoring fixture", generatedAtEpochMillis = 100L,
            players = emptyList(), tournamentMode = "BR", tournamentFormat = format,
            scoringRuleLabel = "Team placement + member kills + Booyah",
            teams = ranking.teams.map { team -> ResultTeam(
                teamNumber = team.teamNumber, placementNumber = team.placementNumber,
                placementPoints = team.placementPoints,
                members = team.members.map { member -> ResultTeamMember(
                    playerId = member.playerId, displayName = member.playerName, uid = member.uid,
                    slotNumber = member.slotNumber, kills = member.kills
                ) },
                totalKills = team.totalKills, killPoints = team.killPoints,
                booyah = team.booyah, booyahPoints = team.booyahPoints, totalPoints = team.totalPoints
            ) }
        )
        ResultReportValidator.validateFinalReport(report)
        val badSlots = report.copy(teams = report.teams.map { team ->
            if (team.teamNumber == 2) team.copy(members = team.members.mapIndexed { i, member ->
                if (i == 0) member.copy(slotNumber = 1) else member
            }) else team
        })
        check(runCatching { ResultReportValidator.validateFinalReport(badSlots) }.isFailure)
        println("PASS $format: teams=${ranking.teamCount}, members=${ranking.assignedCount}, points=${ranking.teams.size}, invalid scoring/report cases blocked")
    }
}
