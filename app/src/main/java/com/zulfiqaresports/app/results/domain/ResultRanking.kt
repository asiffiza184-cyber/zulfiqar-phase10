package com.zulfiqaresports.app.results.domain

import com.zulfiqaresports.app.results.model.RankedPlayer
import com.zulfiqaresports.app.results.model.ResultPlayer

/** Ranking is based on total points only. Exact point ties share the same rank. */
object ResultRanking {
    private val comparator = compareByDescending<ResultPlayer> { it.totalPoints }
        .thenBy { it.eliminationNumber }
        .thenBy { it.uid }

    fun rank(players: List<ResultPlayer>): List<RankedPlayer> {
        val sorted = players.sortedWith(comparator)
        var currentRank = 0
        var previousPoints: Int? = null
        return sorted.mapIndexed { index, player ->
            if (previousPoints != player.totalPoints) currentRank = index + 1
            previousPoints = player.totalPoints
            RankedPlayer(rank = currentRank, player = player)
        }
    }
}
