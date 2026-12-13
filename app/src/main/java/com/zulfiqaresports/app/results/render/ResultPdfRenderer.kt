package com.zulfiqaresports.app.results.render

import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.zulfiqaresports.app.results.domain.ReportFormatters
import com.zulfiqaresports.app.results.domain.ResultRanking
import com.zulfiqaresports.app.results.model.ReportAudience
import com.zulfiqaresports.app.results.model.ResultReport
import java.io.OutputStream

/** Creates a paginated A4 PDF. With 48 players this normally produces three pages. */
object ResultPdfRenderer {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val ROWS_PER_PAGE = 20
    private const val LEFT = 34f

    private const val BLACK = 0xFF16161B.toInt()
    private const val RED = 0xFFE04450.toInt()
    private const val GOLD = 0xFFB58A31.toInt()
    private const val GREY = 0xFF686873.toInt()
    private const val LIGHT = 0xFFF0F0F3.toInt()

    fun write(report: ResultReport, audience: ReportAudience, output: OutputStream, brandEmblem: Bitmap? = null) {
        if (report.tournamentMode == "CS" || report.tournamentMode == "LONE_WOLF") {
            writeCsTeamReport(report, audience, output, brandEmblem)
            return
        }
        if (report.tournamentFormat == "DUO" || report.tournamentFormat == "SQUAD") {
            writeTeamReport(report, audience, output, brandEmblem)
            return
        }
        val ranked = ResultRanking.rank(report.players)
        val document = PdfDocument()
        try {
            val pageCount = ((ranked.size + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE).coerceAtLeast(1)
            repeat(pageCount) { pageIndex ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(android.graphics.Color.WHITE)

                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 12f, fill(RED))
                canvas.drawText("ZULFIQAR E SPORTS", LEFT, 56f, paint(19f, BLACK, true))
                canvas.drawText(report.recordName.take(58), LEFT, 81f, paint(12f, BLACK, true))
                canvas.drawText("Record ID: ${report.recordId.take(34)}", LEFT, 101f, paint(8.5f, GREY))
                canvas.drawText("Generated: ${ReportFormatters.generatedAt(report.generatedAtEpochMillis)}", LEFT, 115f, paint(8.5f, GREY))
                val copyLabel = if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"
                canvas.drawText(copyLabel, PAGE_WIDTH - 34f, 56f, paint(8.5f, RED, true).apply { textAlign = Paint.Align.RIGHT })
                brandEmblem?.let {
                    canvas.drawBitmap(
                        it,
                        null,
                        RectF(493f, 72f, 553f, 132f),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    )
                }

                val tableTop = 145f
                canvas.drawRoundRect(RectF(LEFT, tableTop, PAGE_WIDTH - LEFT, tableTop + 27f), 5f, 5f, fill(RED))
                val header = paint(7.1f, android.graphics.Color.WHITE, true)
                canvas.drawText("RANK", 42f, tableTop + 17f, header)
                canvas.drawText("PLAYER", 83f, tableTop + 17f, header)
                canvas.drawText("UID", 224f, tableTop + 17f, header)
                canvas.drawText("ELIM", 337f, tableTop + 17f, header)
                canvas.drawText("K", 382f, tableTop + 17f, header)
                canvas.drawText("BOOYAH", 407f, tableTop + 17f, header)
                canvas.drawText("POINTS", 526f, tableTop + 17f, header)

                val start = pageIndex * ROWS_PER_PAGE
                val end = minOf(start + ROWS_PER_PAGE, ranked.size)
                ranked.subList(start, end).forEachIndexed { localIndex, item ->
                    val y = tableTop + 27f + localIndex * 29f
                    if (localIndex % 2 == 0) {
                        canvas.drawRoundRect(RectF(LEFT, y, PAGE_WIDTH - LEFT, y + 25f), 3f, 3f, fill(LIGHT))
                    }
                    val row = paint(7.4f, BLACK)
                    val rankColor = when (item.rank) {
                        1 -> GOLD
                        2 -> 0xFF6C7A87.toInt()
                        3 -> 0xFF9B684B.toInt()
                        else -> BLACK
                    }
                    canvas.drawText(item.rank.toString(), 45f, y + 16f, paint(7.4f, rankColor, true))
                    canvas.drawText(item.player.displayName.take(22), 83f, y + 16f, row)
                    canvas.drawText(item.player.uid.take(20), 224f, y + 16f, row)
                    canvas.drawText(item.player.eliminationNumber.toString(), 342f, y + 16f, row)
                    canvas.drawText(item.player.kills.toString(), 384f, y + 16f, row)
                    canvas.drawText(if (item.player.booyah) "+2" else "-", 411f, y + 16f, paint(7.2f, if (item.player.booyah) 0xFF26834A.toInt() else GREY, true))
                    canvas.drawText(item.player.totalPoints.toString(), 526f, y + 16f, paint(7.4f, GOLD, true))
                }

                val footerY = 785f
                canvas.drawLine(LEFT, footerY - 14f, PAGE_WIDTH - LEFT, footerY - 14f, paint(0.7f, 0xFFD8D8DE.toInt()))
                canvas.drawText("Scoring: ${report.scoringRuleLabel.take(70)}", LEFT, footerY, paint(7.2f, GREY))
                canvas.drawText("Page ${pageIndex + 1} of $pageCount", PAGE_WIDTH - LEFT, footerY, paint(7.2f, GREY).apply { textAlign = Paint.Align.RIGHT })
                document.finishPage(page)
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun writeCsTeamReport(report: ResultReport, audience: ReportAudience, output: OutputStream, brandEmblem: Bitmap?) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 12f, fill(RED))
            canvas.drawText("ZULFIQAR E SPORTS", LEFT, 56f, paint(19f, BLACK, true))
            canvas.drawText(report.recordName.take(58), LEFT, 81f, paint(12f, BLACK, true))
            canvas.drawText("Tournament ID: ${report.recordId.take(34)}", LEFT, 101f, paint(8.5f, GREY))
            val modeTitle = if (report.tournamentMode == "CS") "CLASH SQUAD" else "LONE WOLF"
            canvas.drawText("$modeTitle ${report.tournamentFormat} · ${if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"}", LEFT, 115f, paint(8.5f, RED, true))
            brandEmblem?.let {
                canvas.drawBitmap(it, null, RectF(493f, 72f, 553f, 132f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
            canvas.drawRoundRect(RectF(LEFT, 145f, PAGE_WIDTH - LEFT, 190f), 6f, 6f, fill(RED))
            canvas.drawText(
                if (report.tournamentMode == "CS") "WINNER: TEAM ${report.winnerTeamNumber ?: "—"} · BOOYAH"
                else "WINNER: TEAM ${report.winnerTeamNumber ?: "—"} · ADMIN SELECTED",
                48f, 173f, paint(11f, android.graphics.Color.WHITE, true)
            )

            var top = 215f
            report.teams.sortedBy { it.placementNumber }.forEach { team ->
                val cardHeight = 74f + team.members.size * 27f
                canvas.drawRoundRect(RectF(LEFT, top, PAGE_WIDTH - LEFT, top + cardHeight), 7f, 7f, fill(LIGHT))
                val teamLabel = if (team.placementNumber == 1 && report.tournamentMode == "CS") "BOOYAH WINNER" else if (team.placementNumber == 1) "WINNER" else "RUNNER-UP"
                canvas.drawText("TEAM ${team.teamNumber} · $teamLabel", 48f, top + 24f, paint(9.5f, if (team.placementNumber == 1) GOLD else BLACK, true))
                team.members.sortedBy { it.slotNumber }.forEachIndexed { index, member ->
                    val y = top + 49f + index * 27f
                    canvas.drawText("P${index + 1}", 52f, y, paint(7.8f, RED, true))
                    canvas.drawText(member.displayName.take(26), 90f, y, paint(8f, BLACK))
                    canvas.drawText("UID: ${member.uid.take(20)}", 335f, y, paint(7.5f, GREY))
                }
                top += cardHeight + 12f
            }
            canvas.drawLine(LEFT, 785f, PAGE_WIDTH - LEFT, 785f, paint(0.7f, 0xFFD8D8DE.toInt()))
            canvas.drawText(report.scoringRuleLabel.take(80), LEFT, 802f, paint(7.2f, GREY))
            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun writeTeamReport(report: ResultReport, audience: ReportAudience, output: OutputStream, brandEmblem: Bitmap?) {
        val ranked = report.teams.sortedWith(compareByDescending<com.zulfiqaresports.app.results.model.ResultTeam> { it.totalPoints }.thenBy { it.teamNumber })
        var currentRank = 0
        var previousPoints: Int? = null
        val rankedWithPosition = ranked.mapIndexed { index, team ->
            if (previousPoints != team.totalPoints) currentRank = index + 1
            previousPoints = team.totalPoints
            currentRank to team
        }
        val document = PdfDocument()
        try {
            val pageCount = ((rankedWithPosition.size + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE).coerceAtLeast(1)
            repeat(pageCount) { pageIndex ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(android.graphics.Color.WHITE)
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 12f, fill(RED))
                canvas.drawText("ZULFIQAR E SPORTS", LEFT, 56f, paint(19f, BLACK, true))
                canvas.drawText(report.recordName.take(58), LEFT, 81f, paint(12f, BLACK, true))
                canvas.drawText("Tournament ID: ${report.recordId.take(34)}", LEFT, 101f, paint(8.5f, GREY))
                canvas.drawText("BR ${report.tournamentFormat} · ${if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"}", LEFT, 115f, paint(8.5f, RED, true))
                brandEmblem?.let {
                    canvas.drawBitmap(it, null, RectF(493f, 72f, 553f, 132f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                }
                val tableTop = 145f
                canvas.drawRoundRect(RectF(LEFT, tableTop, PAGE_WIDTH - LEFT, tableTop + 27f), 5f, 5f, fill(RED))
                val header = paint(7.1f, android.graphics.Color.WHITE, true)
                canvas.drawText("RANK", 42f, tableTop + 17f, header)
                canvas.drawText("TEAM / MEMBERS", 83f, tableTop + 17f, header)
                canvas.drawText("PLACE", 345f, tableTop + 17f, header)
                canvas.drawText("KILLS", 397f, tableTop + 17f, header)
                canvas.drawText("BOOYAH", 438f, tableTop + 17f, header)
                canvas.drawText("POINTS", 526f, tableTop + 17f, header)
                val start = pageIndex * ROWS_PER_PAGE
                val end = minOf(start + ROWS_PER_PAGE, rankedWithPosition.size)
                rankedWithPosition.subList(start, end).forEachIndexed { localIndex, (rank, team) ->
                    val y = tableTop + 27f + localIndex * 29f
                    if (localIndex % 2 == 0) canvas.drawRoundRect(RectF(LEFT, y, PAGE_WIDTH - LEFT, y + 25f), 3f, 3f, fill(LIGHT))
                    canvas.drawText(rank.toString(), 45f, y + 16f, paint(7.4f, if (rank == 1) GOLD else BLACK, true))
                    val members = team.members.joinToString(" · ") { "${it.displayName.take(11)} (${it.kills})" }.take(39)
                    canvas.drawText("T${team.teamNumber}: $members", 83f, y + 16f, paint(6.4f, BLACK))
                    canvas.drawText(team.placementNumber.toString(), 355f, y + 16f, paint(7.4f, BLACK))
                    canvas.drawText(team.totalKills.toString(), 404f, y + 16f, paint(7.4f, BLACK))
                    canvas.drawText(if (team.booyah) "+2" else "—", 446f, y + 16f, paint(7.2f, if (team.booyah) 0xFF26834A.toInt() else GREY, true))
                    canvas.drawText(team.totalPoints.toString(), 526f, y + 16f, paint(7.4f, GOLD, true))
                }
                val footerY = 785f
                canvas.drawLine(LEFT, footerY - 14f, PAGE_WIDTH - LEFT, footerY - 14f, paint(0.7f, 0xFFD8D8DE.toInt()))
                val pageKills = ranked.sumOf { it.totalKills }
                canvas.drawText("Teams: ${ranked.size} · Total kills: $pageKills · ${report.scoringRuleLabel.take(48)}", LEFT, footerY, paint(7.0f, GREY))
                canvas.drawText("Page ${pageIndex + 1} of $pageCount", PAGE_WIDTH - LEFT, footerY, paint(7.2f, GREY).apply { textAlign = Paint.Align.RIGHT })
                document.finishPage(page)
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun paint(size: Float, color: Int, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        else android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
}
