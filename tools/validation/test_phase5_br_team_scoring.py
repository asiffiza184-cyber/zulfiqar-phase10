#!/usr/bin/env python3
"""Contract checks for BR Duo/Squad team scoring, finalization and result exports."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

scoring = read("app/src/main/java/com/zulfiqaresports/app/domain/BrTeamScoring.kt")
layout = read("app/src/main/java/com/zulfiqaresports/app/domain/BrTeamLayout.kt")
repo = read("app/src/main/java/com/zulfiqaresports/app/data/RecordRepository.kt")
dao = read("app/src/main/java/com/zulfiqaresports/app/data/local/RecordDao.kt")
view_model = read("app/src/main/java/com/zulfiqaresports/app/ui/records/RecordWorkflowViewModel.kt")
match_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/MatchStatisticsScreen.kt")
team_stats_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/BrTeamMatchStatisticsScreen.kt")
team_rank_screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/BrTeamRankingScreen.kt")
report_model = read("app/src/main/java/com/zulfiqaresports/app/results/model/ResultReport.kt")
report_validator = read("app/src/main/java/com/zulfiqaresports/app/results/domain/ResultReportValidator.kt")
png = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPngRenderer.kt")
pdf = read("app/src/main/java/com/zulfiqaresports/app/results/render/ResultPdfRenderer.kt")
database = read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt")
backup = read("app/src/main/java/com/zulfiqaresports/app/security/backup/RoomDatabaseBackupAdapter.kt")

checks: list[tuple[str, bool]] = []
def check(label: str, ok: bool) -> None:
    checks.append((label, bool(ok)))

check("Duo and Squad capacity remains 48 players (24×2 / 12×4)", "PLAYER_CAPACITY = 48" in layout and "DUO -> 2" in layout and "SQUAD -> 4" in layout)
check("Team placement points scale is 24→1 for Duo and 12→1 for Squad", "teamCount + 1 - placement" in scoring and "fun teamCount(format: String)" in layout)
check("All member kills are aggregated as one team kill total", "val teamKills = memberScores.sumOf { it.kills }" in scoring and "killPoints = teamKills * KILL_POINTS_PER_KILL" in scoring)
check("One +2 Booyah bonus is applied at team level", "BOOYAH_BONUS_POINTS = 2" in scoring and "if (team.booyah) BOOYAH_BONUS_POINTS else 0" in scoring)
check("Team ties share the same rank", "if (previousPoints != team.totalPoints) currentRank = index + 1" in scoring)
check("Final team result requires all 48 unique players and UIDs", "allPlayersAssigned" in scoring and "allUidsUnique" in scoring)
check("Final team result requires every member kill and unique placement", "allKillsEntered" in scoring and "allPlacementsValid" in scoring and "duplicatePlacements.isEmpty()" in scoring)
check("Exactly one Booyah team at placement one is required", "booyahTeams.size == 1" in scoring and "booyahTeams.single().placementNumber == 1" in scoring)
check("Solo finalization still uses the unchanged Solo calculator", "ScoreCalculator.calculate(record, slotRows)" in repo and "BrTeamScoring.calculate(record, slotRows" in repo)
check("ViewModel does not run Solo ranking engine on Duo/Squad records", 'it.tournamentFormat == BrTeamLayout.SOLO' in view_model and "ScoreCalculator.calculate(it, currentSlots)" in view_model)
check("Individual elimination and Booyah writes are blocked on team formats", "Individual elimination number sirf BR Solo" in repo and "Individual Booyah player sirf BR Solo" in repo)
check("Duo/Squad placements and Booyah are saved transactionally and audited", "suspend fun saveTeamPlacement" in repo and "suspend fun saveTeamBooyah" in repo and 'audit("br_team.placement_updated"' in repo)
check("Team kills use the existing player-slot save queue", "repository.saveKills(recordId, slotNumber, value)" in view_model and "fun updateKills" in view_model)
check("Team match-entry page dispatches separately from Solo entry", "BrTeamMatchStatisticsScreen" in match_screen and "@Composable\nprivate fun SoloMatchStatisticsScreen" in match_screen)
check("Team entry and ranking use lazy team lists", "LazyColumn" in team_stats_screen and "LazyColumn" in team_rank_screen)
check("Team report model carries member and team point breakdowns", all(x in report_model for x in ["data class ResultTeamMember", "data class ResultTeam(", "placementPoints", "totalKills", "booyahPoints"]))
check("Team report validator verifies team sizes, UIDs and totals", '"DUO", "SQUAD" -> validateTeam(report)' in report_validator and "members.size == teamSize" in report_validator and "team.totalPoints ==" in report_validator)
check("PNG and PDF renderers support dedicated team reports", "renderTeamReport(report" in png and "writeTeamReport(report" in pdf)
check("Team result rows persist in non-destructive Room schema 12 migration", "version = ZFQ_DATABASE_SCHEMA_VERSION" in database and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in database and "MIGRATION_11_12" in database and "CREATE TABLE IF NOT EXISTS `record_teams`" in database)
check("Backups include team rows and reconstruct them from schemas 7–11", "TEAMS to teamsToJson" in backup and "backup.schemaVersion < 12" in backup and "BrTeamLayout.createTeams" in backup)
check("Match list progress counts Duo/Squad member kills", "records.tournament_format IN ('DUO', 'SQUAD')" in dao and "record_player_slots.kills BETWEEN 0 AND 999" in dao)
check("Solo-only CSV bulk writes reject team formats at repository boundary", 'record.tournamentFormat == BrTeamLayout.SOLO' in repo and "Duo/Squad ke liye team statistics screen use karein" in repo)

failed = [label for label, ok in checks if not ok]
for label, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {label}")
print(f"\nBR team scoring contract: {len(checks) - len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
