import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.CsMatchLayout
import com.zulfiqaresports.app.domain.CsMatchOutcomeCalculator
import com.zulfiqaresports.app.domain.TournamentSlotLayout
import com.zulfiqaresports.app.results.domain.ResultReportValidator
import com.zulfiqaresports.app.results.model.ResultReport
import com.zulfiqaresports.app.results.model.ResultTeam
import com.zulfiqaresports.app.results.model.ResultTeamMember

private fun expectFailure(label: String, block: () -> Unit) {
    val failed = runCatching(block).isFailure
    check(failed) { "$label should have been rejected" }
}

fun main() {
    val formats = listOf("1V1" to 1, "2V2" to 2, "3V3" to 3, "4V4" to 4)
    var cases = 0
    formats.forEach { (format, teamSize) ->
        val recordId = "cs-$format"
        val record = RecordEntity(recordId, "CS", format)
        val emptySlots = TournamentSlotLayout.createSlots("CS", format, recordId, 100L)
        val teamRows = TournamentSlotLayout.createTeams("CS", format, recordId, 100L)
        check(TournamentSlotLayout.supports("CS", format))
        check(TournamentSlotLayout.isGrouped("CS", format))
        check(emptySlots.size == teamSize * 2)
        check(teamRows.map { it.teamNumber }.toSet() == setOf(1, 2))
        check(TournamentSlotLayout.hasValidLayout("CS", format, emptySlots))
        check(emptySlots.filter { it.teamNumber == 1 }.size == teamSize)
        check(emptySlots.filter { it.teamNumber == 2 }.size == teamSize)

        val members = emptySlots.map { slot ->
            val id = "${recordId}-player-${slot.slotNumber}"
            RecordSlotRow(
                slot = slot.copy(playerId = id),
                playerName = "Player ${slot.slotNumber}",
                freeFireUid = (10000 + cases * 100 + slot.slotNumber).toString()
            )
        }
        val pending = CsMatchOutcomeCalculator.calculate(record, members, teamRows)
        check(pending.isRosterComplete && !pending.isFinal && pending.winnerTeamNumber == null)

        val finalTeams = teamRows.map { team ->
            if (team.teamNumber == 1) team.copy(placementNumber = 1, booyah = true)
            else team.copy(placementNumber = 2, booyah = false)
        }
        val outcome = CsMatchOutcomeCalculator.calculate(record, members, finalTeams)
        check(outcome.isFinal && outcome.winnerTeamNumber == 1)
        check(outcome.teams.size == 2 && outcome.teams.first { it.isWinner }.teamNumber == 1)

        val report = ResultReport(
            recordId = recordId,
            recordName = "Test $format",
            generatedAtEpochMillis = 200L,
            players = emptyList(),
            scoringRuleLabel = "Booyah winner only; no BR scoring",
            tournamentMode = "CS",
            tournamentFormat = format,
            teams = outcome.teams.map { team ->
                ResultTeam(
                    teamNumber = team.teamNumber,
                    placementNumber = if (team.isWinner) 1 else 2,
                    placementPoints = 0,
                    members = team.members.map { row ->
                        ResultTeamMember(
                            playerId = row.slot.playerId.orEmpty(),
                            displayName = row.playerName.orEmpty(),
                            uid = row.freeFireUid.orEmpty(),
                            slotNumber = row.slot.slotNumber,
                            kills = 0
                        )
                    },
                    totalKills = 0,
                    killPoints = 0,
                    booyah = team.isWinner,
                    booyahPoints = 0,
                    totalPoints = 0
                )
            },
            winnerTeamNumber = outcome.winnerTeamNumber
        )
        ResultReportValidator.validateFinalReport(report)
        check(report.teams.all { it.totalPoints == 0 && it.placementPoints == 0 && it.killPoints == 0 })

        expectFailure("$format missing winner") {
            ResultReportValidator.validateFinalReport(report.copy(winnerTeamNumber = null))
        }
        expectFailure("$format wrong team member count") {
            ResultReportValidator.validateFinalReport(report.copy(teams = report.teams.map { it.copy(members = it.members.dropLast(1)) }))
        }
        expectFailure("$format duplicate UID") {
            val dupTeams = report.teams.map { team ->
                team.copy(members = team.members.mapIndexed { index, member ->
                    if (team.teamNumber == 2 && index == 0) member.copy(uid = report.teams.first().members.first().uid) else member
                })
            }
            ResultReportValidator.validateFinalReport(report.copy(teams = dupTeams))
        }
        expectFailure("$format BR points leakage") {
            ResultReportValidator.validateFinalReport(report.copy(teams = report.teams.map { it.copy(placementPoints = 1) }))
        }
        cases += 1
    }
    expectFailure("unsupported 5v5 CS format") { CsMatchLayout.playerCapacity("5V5") }
    check(!TournamentSlotLayout.supports("LONE_WOLF", "1V1"))
    println("PASS: CS 1v1/2v2/3v3/4v4 layout, roster validation, Booyah winner, result report, negative cases")
    println("PASS: 4 formats x 5+ checks; Lone Wolf remains outside Phase 6")
}
