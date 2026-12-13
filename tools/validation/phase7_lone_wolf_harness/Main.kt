import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.LoneWolfMatchLayout
import com.zulfiqaresports.app.domain.LoneWolfMatchOutcomeCalculator
import com.zulfiqaresports.app.domain.TournamentSlotLayout
import com.zulfiqaresports.app.results.domain.ResultReportValidator
import com.zulfiqaresports.app.results.model.ResultReport
import com.zulfiqaresports.app.results.model.ResultTeam
import com.zulfiqaresports.app.results.model.ResultTeamMember

private fun expectFailure(label: String, block: () -> Unit) {
    check(runCatching(block).isFailure) { "$label should have failed validation" }
}

fun main() {
    var checks = 0
    for ((format, size) in listOf("1V1" to 1, "2V2" to 2)) {
        val id = "lw-$format"
        val record = RecordEntity(id, "LONE_WOLF", format)
        val slots = TournamentSlotLayout.createSlots("LONE_WOLF", format, id, 100L)
        val teams = TournamentSlotLayout.createTeams("LONE_WOLF", format, id, 100L)
        check(TournamentSlotLayout.supports("LONE_WOLF", format))
        check(TournamentSlotLayout.isGrouped("LONE_WOLF", format))
        check(slots.size == size * 2)
        check(teams.map { it.teamNumber }.toSet() == setOf(1, 2))
        check(TournamentSlotLayout.hasValidLayout("LONE_WOLF", format, slots))
        check(slots.filter { it.teamNumber == 1 }.size == size)
        check(slots.filter { it.teamNumber == 2 }.size == size)
        checks += 6

        val assigned = slots.map { slot ->
            RecordSlotRow(
                slot = slot.copy(playerId = "$id-player-${slot.slotNumber}"),
                playerName = "Player ${slot.slotNumber}",
                freeFireUid = (10000 + slot.slotNumber + if (format == "2V2") 100 else 0).toString()
            )
        }
        val pending = LoneWolfMatchOutcomeCalculator.calculate(record, assigned, teams)
        check(pending.isRosterComplete && !pending.isFinal && pending.winnerTeamNumber == null)
        checks++

        val finalTeams = teams.map { team ->
            if (team.teamNumber == 2) team.copy(placementNumber = 1, booyah = false)
            else team.copy(placementNumber = 2, booyah = false)
        }
        val final = LoneWolfMatchOutcomeCalculator.calculate(record, assigned, finalTeams)
        check(final.isFinal && final.winnerTeamNumber == 2)
        check(final.teams.single { it.isWinner }.teamNumber == 2)
        checks += 2

        val report = ResultReport(
            recordId = id,
            recordName = "Lone Wolf $format",
            generatedAtEpochMillis = 200L,
            players = emptyList(),
            scoringRuleLabel = "Winner manually selected by admin. No BR/CS points or Booyah.",
            tournamentMode = "LONE_WOLF",
            tournamentFormat = format,
            teams = final.teams.map { team ->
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
                    booyah = false,
                    booyahPoints = 0,
                    totalPoints = 0
                )
            },
            winnerTeamNumber = final.winnerTeamNumber
        )
        ResultReportValidator.validateFinalReport(report)
        checks++
        expectFailure("$format report with Booyah") {
            ResultReportValidator.validateFinalReport(report.copy(teams = report.teams.map { it.copy(booyah = it.teamNumber == 2) }))
        }
        expectFailure("$format report with BR points") {
            ResultReportValidator.validateFinalReport(report.copy(teams = report.teams.map { it.copy(placementPoints = 2) }))
        }
        expectFailure("$format report with duplicate UID") {
            val changed = report.teams.map { team ->
                team.copy(members = team.members.map { member ->
                    if (team.teamNumber == 2 && member.slotNumber == size + 1) member.copy(uid = report.teams.first().members.first().uid) else member
                })
            }
            ResultReportValidator.validateFinalReport(report.copy(teams = changed))
        }
        expectFailure("$format report with missing winner") {
            ResultReportValidator.validateFinalReport(report.copy(winnerTeamNumber = null))
        }
        val booyahOutcome = LoneWolfMatchOutcomeCalculator.calculate(
            record, assigned, finalTeams.map { it.copy(booyah = it.teamNumber == 2) }
        )
        check(!booyahOutcome.isFinal)
        expectFailure("$format unsupported format") { LoneWolfMatchLayout.playerCapacity("3V3") }
        checks += 6
    }
    expectFailure("wrong tournament mode") {
        LoneWolfMatchOutcomeCalculator.calculate(RecordEntity("br", "BR", "SOLO"), emptyList(), emptyList())
    }
    check(!TournamentSlotLayout.supports("LONE_WOLF", "3V3"))
    checks += 2
    println("PASS: Kotlin Lone Wolf 1V1 and 2V2 layouts, manual winner, no-Booyah rule, reports and negative cases ($checks assertions)")
}
