package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow

data class RankedPlayer(
    val rank: Int,
    val slotNumber: Int,
    val playerId: String,
    val playerName: String,
    val uid: String,
    val kills: Int,
    val eliminationNumber: Int,
    val booyah: Boolean,
    val eliminationPoints: Int,
    val killPoints: Int,
    val booyahPoints: Int,
    val totalPoints: Int
)

data class RecordRanking(
    val record: RecordEntity,
    val assignedCount: Int,
    val completeCount: Int,
    val isFinal: Boolean,
    val isLegacy: Boolean,
    val duplicateEliminationNumbers: Set<Int>,
    val players: List<RankedPlayer>
)

/** The single source of truth for all current-match scores and ranking. */
object ScoreCalculator {
    private const val CURRENT_SCORING_VERSION = 2
    private const val PLAYER_CAPACITY = 48

    fun calculate(record: RecordEntity, slots: List<RecordSlotRow>): RecordRanking {
        val assigned = slots.filter { it.slot.playerId != null }

        // Historical weighted records are retained in the database but are not silently
        // reinterpreted with the new scoring rules, because their elimination order is unknown.
        if (record.scoringVersion != CURRENT_SCORING_VERSION) {
            return RecordRanking(
                record = record,
                assignedCount = assigned.size,
                completeCount = 0,
                isFinal = false,
                isLegacy = true,
                duplicateEliminationNumbers = emptySet(),
                players = emptyList()
            )
        }

        val complete = assigned.filter { row ->
            val kills = row.slot.kills
            val eliminationNumber = row.slot.eliminationNumber
            kills != null && eliminationNumber != null &&
                MatchStatValidator.isValid(kills, eliminationNumber) &&
                !row.playerName.isNullOrBlank() &&
                row.freeFireUid?.matches(Regex("^[0-9]{5,20}$")) == true
        }

        val duplicateNumbers = complete.groupingBy { it.slot.eliminationNumber!! }
            .eachCount().filterValues { it > 1 }.keys

        val scored = complete.map { row ->
            val kills = row.slot.kills!!
            val eliminationNumber = row.slot.eliminationNumber!!
            val booyah = row.slot.booyah == true
            val eliminationPoints = MatchStatValidator.eliminationPoints(eliminationNumber)
            val killPoints = kills * MatchStatValidator.KILL_POINTS_PER_KILL
            val booyahPoints = if (booyah && eliminationNumber == 1) MatchStatValidator.BOOYAH_BONUS_POINTS else 0
            RankedPlayer(
                rank = 0,
                slotNumber = row.slot.slotNumber,
                playerId = row.slot.playerId.orEmpty(),
                playerName = row.playerName.orEmpty(),
                uid = row.freeFireUid.orEmpty(),
                kills = kills,
                eliminationNumber = eliminationNumber,
                booyah = booyah,
                eliminationPoints = eliminationPoints,
                killPoints = killPoints,
                booyahPoints = booyahPoints,
                totalPoints = eliminationPoints + killPoints + booyahPoints
            )
        }.sortedWith(compareByDescending<RankedPlayer> { it.totalPoints }.thenBy { it.uid })

        var previousTotal: Int? = null
        var currentRank = 0
        val ranked = scored.mapIndexed { index, player ->
            if (previousTotal != player.totalPoints) currentRank = index + 1
            previousTotal = player.totalPoints
            player.copy(rank = currentRank)
        }

        val validSlotLayout = slots.size == PLAYER_CAPACITY &&
            slots.map { it.slot.slotNumber }.toSet() == (1..PLAYER_CAPACITY).toSet()
        val uniquePlayers = assigned.mapNotNull { it.slot.playerId }.toSet().size == PLAYER_CAPACITY
        val uniqueUids = complete.mapNotNull { it.freeFireUid }.toSet().size == PLAYER_CAPACITY
        val eliminationNumbers = complete.mapNotNull { it.slot.eliminationNumber }
        val allEliminationNumbersPresent = eliminationNumbers.size == PLAYER_CAPACITY &&
            eliminationNumbers.toSet() == (1..PLAYER_CAPACITY).toSet() && duplicateNumbers.isEmpty()
        val booyahWinners = complete.filter { it.slot.booyah == true }
        val validBooyah = booyahWinners.size == 1 && booyahWinners.single().slot.eliminationNumber == 1
        val isFinal = validSlotLayout && assigned.size == PLAYER_CAPACITY &&
            complete.size == PLAYER_CAPACITY && uniquePlayers && uniqueUids &&
            allEliminationNumbersPresent && validBooyah

        return RecordRanking(
            record = record,
            assignedCount = assigned.size,
            completeCount = complete.size,
            isFinal = isFinal,
            isLegacy = false,
            duplicateEliminationNumbers = duplicateNumbers,
            players = ranked
        )
    }
}
