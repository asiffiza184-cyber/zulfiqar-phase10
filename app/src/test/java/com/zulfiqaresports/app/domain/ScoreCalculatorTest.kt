package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import org.junit.Assert.*
import org.junit.Test

class ScoreCalculatorTest {
    @Test fun eliminationNumberMapsToPlacementPoints() {
        assertEquals(1, MatchStatValidator.eliminationPoints(48))
        assertEquals(2, MatchStatValidator.eliminationPoints(47))
        assertEquals(3, MatchStatValidator.eliminationPoints(46))
        assertEquals(48, MatchStatValidator.eliminationPoints(1))
    }

    @Test fun killPointsAndBooyahBonusAreAddedAutomatically() {
        val result = ScoreCalculator.calculate(currentRecord(), listOf(
            player(1, "Winner", 8, 1, true), player(2, "Second", 12, 2, false)
        ))
        assertEquals(58, result.players.first { it.playerName == "Winner" }.totalPoints)
        assertEquals(14, result.players.first { it.playerName == "Second" }.totalPoints)
    }

    @Test fun totalPointsDetermineRankingAndExactTiesShareRank() {
        val result = ScoreCalculator.calculate(currentRecord(), listOf(
            player(1, "A", 10, 47, false), // 2 + 10 = 12
            player(2, "B", 11, 48, false), // 1 + 11 = 12
            player(3, "C", 0, 46, false)
        ))
        assertEquals(12, result.players[0].totalPoints)
        assertEquals(result.players[0].rank, result.players[1].rank)
        assertEquals(3, result.players[2].rank)
    }

    @Test fun incompleteEntriesStayOutOfCalculatedRanking() {
        val result = ScoreCalculator.calculate(currentRecord(), listOf(
            player(1, "Complete", 3, 20, false), player(2, "Pending", null, null, null)
        ))
        assertEquals(1, result.completeCount)
        assertEquals(1, result.players.size)
        assertFalse(result.isFinal)
    }

    @Test fun finalFortyEightPlayerMatchRequiresAllUniqueEliminationNumbersAndOneWinner() {
        val rows = (1..48).map { slot ->
            val elimination = 49 - slot
            player(slot, "Player $slot", slot % 9, elimination, elimination == 1)
        }
        val result = ScoreCalculator.calculate(currentRecord(), rows)
        assertEquals(48, result.assignedCount)
        assertEquals(48, result.completeCount)
        assertTrue(result.isFinal)
    }

    @Test fun duplicateEliminationNumberPreventsFinalRanking() {
        val rows = (1..48).map { slot -> player(slot, "Player $slot", slot % 9, if (slot == 2) 47 else 49 - slot, slot == 48) }
        val result = ScoreCalculator.calculate(currentRecord(), rows)
        assertFalse(result.isFinal)
        assertTrue(result.duplicateEliminationNumbers.isNotEmpty())
    }

    @Test fun booyahIsAllowedOnlyForEliminationNumberOne() {
        val result = ScoreCalculator.calculate(currentRecord(), listOf(
            player(1, "Invalid", 5, 2, true), player(2, "Winner", 2, 1, false)
        ))
        assertFalse(result.isFinal)
        assertEquals(0, result.players.first { it.playerName == "Invalid" }.booyahPoints)
    }

    @Test fun oldRecordsRemainHistoricalAndAreNotRecalculated() {
        val legacy = ScoreCalculator.calculate(RecordEntity("old", "OLD", "Old record", 1, 1),
            listOf(player(1, "Old player", 20, 1, true)))
        assertTrue(legacy.isLegacy)
        assertTrue(legacy.players.isEmpty())
        assertFalse(legacy.isFinal)
    }

    private fun currentRecord() = RecordEntity("record-1", "ZFQ-TEST", "Test record", 1, 1,
        killsWeight = 100, damageWeight = 0, survivalWeight = 0, scoringVersion = 2)

    private fun player(slot: Int, name: String, kills: Int?, elimination: Int?, booyah: Boolean?) = RecordSlotRow(
        slot = RecordPlayerSlotEntity(recordId = "record-1", slotNumber = slot, playerId = "player-$slot",
            assignedAt = 1L, updatedAt = 1L, kills = kills, booyah = booyah, statsUpdatedAt = 1L,
            eliminationNumber = elimination),
        playerName = name, freeFireUid = (10000 + slot).toString())
}
