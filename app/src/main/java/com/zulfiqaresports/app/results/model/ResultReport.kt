package com.zulfiqaresports.app.results.model

/** Public-safe result model: player identity and match performance only. */
data class ResultPlayer(
    val playerId: String,
    val displayName: String,
    val uid: String,
    val eliminationNumber: Int,
    val eliminationPoints: Int,
    val kills: Int,
    val killPoints: Int,
    val booyah: Boolean,
    val booyahPoints: Int,
    val totalPoints: Int
)

data class ResultTeamMember(
    val playerId: String,
    val displayName: String,
    val uid: String,
    val slotNumber: Int,
    val kills: Int
)

data class ResultTeam(
    val teamNumber: Int,
    val placementNumber: Int,
    val placementPoints: Int,
    val members: List<ResultTeamMember>,
    val totalKills: Int,
    val killPoints: Int,
    val booyah: Boolean,
    val booyahPoints: Int,
    val totalPoints: Int
)

data class ResultReport(
    val recordId: String,
    val recordName: String,
    val generatedAtEpochMillis: Long,
    val players: List<ResultPlayer>,
    val scoringRuleLabel: String = "Elimination points + kill points + Booyah bonus",
    val tournamentMode: String = "BR",
    val tournamentFormat: String = "SOLO",
    val teams: List<ResultTeam> = emptyList(),
    val winnerTeamNumber: Int? = null
)

data class RankedPlayer(
    val rank: Int,
    val player: ResultPlayer
)

enum class ReportAudience {
    PUBLIC,
    ADMIN
}
