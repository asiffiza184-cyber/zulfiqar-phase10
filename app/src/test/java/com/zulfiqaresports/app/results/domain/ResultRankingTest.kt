package com.zulfiqaresports.app.results.domain

import com.zulfiqaresports.app.results.model.ResultPlayer
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultRankingTest {
    private fun player(id: String, total: Int, elimination: Int, kills: Int = 0) = ResultPlayer(
        playerId = id, displayName = "Player $id", uid = "UID$id", eliminationNumber = elimination,
        eliminationPoints = 49 - elimination, kills = kills, killPoints = kills,
        booyah = elimination == 1, booyahPoints = if (elimination == 1) 2 else 0, totalPoints = total)

    @Test fun totalPointsArePrimaryRankingKey() {
        val ranked = ResultRanking.rank(listOf(player("A", 40, 20, 0), player("B", 60, 30, 0)))
        assertEquals("B", ranked.first().player.playerId)
    }
    @Test fun exactTotalPointTiesShareRank() {
        val ranked = ResultRanking.rank(listOf(player("A", 12, 47, 10), player("B", 12, 48, 11), player("C", 11, 48, 10)))
        assertEquals(listOf(1, 1, 3), ranked.map { it.rank })
    }
}
