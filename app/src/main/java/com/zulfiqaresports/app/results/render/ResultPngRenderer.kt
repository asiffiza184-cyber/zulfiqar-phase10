package com.zulfiqaresports.app.results.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.zulfiqaresports.app.results.domain.ReportFormatters
import com.zulfiqaresports.app.results.domain.ResultRanking
import com.zulfiqaresports.app.results.model.ReportAudience
import com.zulfiqaresports.app.results.model.ResultReport

/** Renders one tall, shareable result image for all 48 players. */
object ResultPngRenderer {
    private const val WIDTH = 1440
    private const val HEADER_HEIGHT = 420
    private const val ROW_HEIGHT = 58
    private const val FOOTER_HEIGHT = 116

    private const val BACKGROUND = 0xFF0B0B0F.toInt()
    private const val PANEL = 0xFF17171E.toInt()
    private const val PANEL_ALT = 0xFF202029.toInt()
    private const val RED = 0xFFE04450.toInt()
    private const val GOLD = 0xFFE2B957.toInt()
    private const val WHITE = 0xFFF5F5F7.toInt()
    private const val MUTED = 0xFFA8A8B1.toInt()
    private const val GREEN = 0xFF69C58A.toInt()

    fun render(report: ResultReport, audience: ReportAudience, brandEmblem: Bitmap? = null): Bitmap {
        if (report.tournamentMode == "CS" || report.tournamentMode == "LONE_WOLF") return renderCsTeamReport(report, audience, brandEmblem)
        if (report.tournamentFormat == "DUO" || report.tournamentFormat == "SQUAD") {
            return renderTeamReport(report, audience, brandEmblem)
        }
        val ranked = ResultRanking.rank(report.players)
        val height = HEADER_HEIGHT + (ranked.size * ROW_HEIGHT) + FOOTER_HEIGHT
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BACKGROUND)

        val titlePaint = paint(58f, WHITE, bold = true)
        val subtitlePaint = paint(27f, MUTED)
        val labelPaint = paint(21f, MUTED, bold = true)
        val rowPaint = paint(23f, WHITE)
        val smallPaint = paint(19f, MUTED)
        val scorePaint = paint(23f, GOLD, bold = true)
        val centerPaint = paint(22f, WHITE, bold = true).apply { textAlign = Paint.Align.CENTER }

        canvas.drawRoundRect(RectF(36f, 28f, WIDTH - 36f, 330f), 28f, 28f, fill(PANEL))
        canvas.drawRoundRect(RectF(36f, 28f, 52f, 330f), 8f, 8f, fill(RED))
        canvas.drawText("ZULFIQAR E SPORTS", 88f, 112f, titlePaint)
        canvas.drawText(report.recordName.take(58), 90f, 166f, paint(34f, WHITE, bold = true))
        canvas.drawText("Record ID: ${report.recordId.take(48)}", 90f, 220f, subtitlePaint)
        canvas.drawText("Generated: ${ReportFormatters.generatedAt(report.generatedAtEpochMillis)}", 90f, 264f, subtitlePaint)
        val audienceLabel = if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"
        canvas.drawText(audienceLabel, 90f, 307f, paint(20f, RED, bold = true))
        brandEmblem?.let {
            val target = RectF(1190f, 48f, 1340f, 198f)
            canvas.drawBitmap(it, null, target, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        val tableTop = 354f
        canvas.drawRoundRect(RectF(36f, tableTop, WIDTH - 36f, tableTop + 48f), 12f, 12f, fill(RED))
        val headerBaseline = tableTop + 32f
        canvas.drawText("RANK", 58f, headerBaseline, labelPaint.apply { color = WHITE })
        canvas.drawText("PLAYER", 158f, headerBaseline, labelPaint)
        canvas.drawText("FREE FIRE UID", 520f, headerBaseline, labelPaint)
        canvas.drawText("ELIMINATION", 900f, headerBaseline, labelPaint)
        canvas.drawText("KILLS", 1050f, headerBaseline, labelPaint)
        canvas.drawText("BOOYAH", 1160f, headerBaseline, labelPaint)
        canvas.drawText("TOTAL POINTS", 1290f, headerBaseline, labelPaint)
        labelPaint.color = MUTED

        ranked.forEachIndexed { index, item ->
            val top = tableTop + 58f + index * ROW_HEIGHT
            val bottom = top + ROW_HEIGHT - 5f
            val background = if (index % 2 == 0) PANEL else PANEL_ALT
            canvas.drawRoundRect(RectF(36f, top, WIDTH - 36f, bottom), 9f, 9f, fill(background))

            val rankColor = when (item.rank) {
                1 -> GOLD
                2 -> 0xFFC7D0D9.toInt()
                3 -> 0xFFCD936B.toInt()
                else -> WHITE
            }
            val rankPaint = paint(23f, rankColor, bold = true).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(item.rank.toString(), 87f, top + 36f, rankPaint)
            canvas.drawText(item.player.displayName.take(24), 158f, top + 36f, rowPaint)
            canvas.drawText(item.player.uid.take(22), 520f, top + 36f, smallPaint)
            canvas.drawText(item.player.eliminationNumber.toString(), 940f, top + 36f, centerPaint)
            canvas.drawText(item.player.kills.toString(), 1060f, top + 36f, centerPaint)
            canvas.drawText(if (item.player.booyah) "+2" else "—", 1175f, top + 36f, paint(18f, if (item.player.booyah) GREEN else MUTED, bold = true).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText(item.player.totalPoints.toString(), 1320f, top + 36f, scorePaint)
        }

        val footerTop = HEADER_HEIGHT + ranked.size * ROW_HEIGHT
        canvas.drawRoundRect(
            RectF(36f, footerTop.toFloat(), WIDTH - 36f, (footerTop + FOOTER_HEIGHT - 12).toFloat()),
            18f, 18f, fill(PANEL)
        )
        val killsTotal = ranked.sumOf { it.player.kills }
        val pointsTotal = ranked.sumOf { it.player.totalPoints }
        val booyahCount = ranked.count { it.player.booyah }
        canvas.drawText("PLAYERS: ${ranked.size}/48", 64f, footerTop + 52f, subtitlePaint)
        canvas.drawText("TOTAL KILLS: $killsTotal", 440f, footerTop + 52f, subtitlePaint)
        canvas.drawText("TOTAL POINTS: $pointsTotal", 850f, footerTop + 52f, subtitlePaint)
        canvas.drawText("BOOYAH WINNER: $booyahCount  ·  ${report.scoringRuleLabel.take(64)}", 64f, footerTop + 88f, smallPaint)

        return bitmap
    }

    private fun renderCsTeamReport(report: ResultReport, audience: ReportAudience, brandEmblem: Bitmap?): Bitmap {
        val teamCardHeight = 118 + (report.teams.maxOfOrNull { it.members.size } ?: 0) * 42
        val headerHeight = 350
        val footerHeight = 100
        val height = headerHeight + report.teams.size * (teamCardHeight + 16) + footerHeight
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BACKGROUND)
        canvas.drawRoundRect(RectF(36f, 28f, WIDTH - 36f, 310f), 28f, 28f, fill(PANEL))
        canvas.drawRoundRect(RectF(36f, 28f, 52f, 310f), 8f, 8f, fill(RED))
        canvas.drawText("ZULFIQAR E SPORTS", 88f, 112f, paint(58f, WHITE, bold = true))
        canvas.drawText(report.recordName.take(58), 90f, 166f, paint(34f, WHITE, bold = true))
        canvas.drawText("Tournament ID: ${report.recordId.take(48)}", 90f, 220f, paint(25f, MUTED))
        val modeTitle = if (report.tournamentMode == "CS") "CLASH SQUAD" else "LONE WOLF"
        canvas.drawText("$modeTitle ${report.tournamentFormat} · ${if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"}", 90f, 272f, paint(20f, RED, bold = true))
        brandEmblem?.let {
            canvas.drawBitmap(it, null, RectF(1190f, 48f, 1340f, 198f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        var top = 332f
        report.teams.sortedBy { it.placementNumber }.forEach { team ->
            val cardBottom = top + teamCardHeight
            canvas.drawRoundRect(
                RectF(36f, top, WIDTH - 36f, cardBottom), 18f, 18f,
                fill(if (team.placementNumber == 1) PANEL_ALT else PANEL)
            )
            if (team.placementNumber == 1) canvas.drawRoundRect(RectF(36f, top, 50f, cardBottom), 7f, 7f, fill(GOLD))
            canvas.drawText("TEAM ${team.teamNumber.toString().padStart(2, '0')}", 82f, top + 42f, paint(30f, WHITE, bold = true))
            val winnerLabel = if (team.placementNumber == 1 && report.tournamentMode == "CS") "BOOYAH WINNER" else if (team.placementNumber == 1) "WINNER" else "RUNNER-UP"
            canvas.drawText(winnerLabel, 82f, top + 77f, paint(20f, if (team.placementNumber == 1) GOLD else MUTED, bold = true))
            var memberY = top + 118f
            team.members.sortedBy { it.slotNumber }.forEachIndexed { index, member ->
                canvas.drawText("P${index + 1}", 86f, memberY, paint(18f, GOLD, bold = true))
                canvas.drawText(member.displayName.take(28), 150f, memberY, paint(19f, WHITE, bold = true))
                canvas.drawText("UID: ${member.uid.take(20)}", 720f, memberY, paint(17f, MUTED))
                memberY += 42f
            }
            top = cardBottom + 16f
        }
        val footerTop = top + 2f
        canvas.drawRoundRect(RectF(36f, footerTop, WIDTH - 36f, footerTop + footerHeight - 12), 18f, 18f, fill(PANEL))
        canvas.drawText("WINNING TEAM: ${report.winnerTeamNumber ?: "—"}", 64f, footerTop + 52f, paint(25f, GOLD, bold = true))
        canvas.drawText(report.scoringRuleLabel.take(90), 560f, footerTop + 52f, paint(17f, MUTED))
        return bitmap
    }

    private fun renderTeamReport(report: ResultReport, audience: ReportAudience, brandEmblem: Bitmap?): Bitmap {
        val ranked = report.teams.sortedWith(compareByDescending<com.zulfiqaresports.app.results.model.ResultTeam> { it.totalPoints }.thenBy { it.teamNumber })
        var currentRank = 0
        var previousPoints: Int? = null
        val rankedWithPosition = ranked.mapIndexed { index, team ->
            if (previousPoints != team.totalPoints) currentRank = index + 1
            previousPoints = team.totalPoints
            currentRank to team
        }
        val teamRowHeight = 76
        val teamHeaderHeight = 370
        val footerHeight = 116
        val height = teamHeaderHeight + rankedWithPosition.size * teamRowHeight + footerHeight
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BACKGROUND)
        val subtitlePaint = paint(25f, MUTED)
        val labelPaint = paint(20f, WHITE, bold = true)
        canvas.drawRoundRect(RectF(36f, 28f, WIDTH - 36f, 330f), 28f, 28f, fill(PANEL))
        canvas.drawRoundRect(RectF(36f, 28f, 52f, 330f), 8f, 8f, fill(RED))
        canvas.drawText("ZULFIQAR E SPORTS", 88f, 112f, paint(58f, WHITE, bold = true))
        canvas.drawText(report.recordName.take(58), 90f, 166f, paint(34f, WHITE, bold = true))
        canvas.drawText("Tournament ID: ${report.recordId.take(48)}", 90f, 220f, subtitlePaint)
        canvas.drawText("Generated: ${ReportFormatters.generatedAt(report.generatedAtEpochMillis)}", 90f, 264f, subtitlePaint)
        canvas.drawText("BR ${report.tournamentFormat} · ${if (audience == ReportAudience.PUBLIC) "PUBLIC RESULT" else "ADMIN COPY"}", 90f, 307f, paint(20f, RED, bold = true))
        brandEmblem?.let {
            canvas.drawBitmap(it, null, RectF(1190f, 48f, 1340f, 198f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        val tableTop = 354f
        canvas.drawRoundRect(RectF(36f, tableTop, WIDTH - 36f, tableTop + 48f), 12f, 12f, fill(RED))
        val baseline = tableTop + 32f
        canvas.drawText("RANK", 58f, baseline, labelPaint)
        canvas.drawText("TEAM / MEMBERS", 150f, baseline, labelPaint)
        canvas.drawText("PLACE", 830f, baseline, labelPaint)
        canvas.drawText("KILLS", 980f, baseline, labelPaint)
        canvas.drawText("BOOYAH", 1100f, baseline, labelPaint)
        canvas.drawText("POINTS", 1260f, baseline, labelPaint)
        rankedWithPosition.forEachIndexed { index, (rank, team) ->
            val top = tableTop + 58f + index * teamRowHeight
            canvas.drawRoundRect(RectF(36f, top, WIDTH - 36f, top + teamRowHeight - 5f), 9f, 9f, fill(if (index % 2 == 0) PANEL else PANEL_ALT))
            val rankColor = if (rank == 1) GOLD else WHITE
            canvas.drawText(rank.toString(), 87f, top + 29f, paint(23f, rankColor, bold = true).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText("TEAM ${team.teamNumber.toString().padStart(2, '0')}", 150f, top + 27f, paint(22f, WHITE, bold = true))
            val membersLine = team.members.joinToString(" · ") { "${it.displayName.take(15)} (${it.kills})" }.take(82)
            canvas.drawText(membersLine, 150f, top + 55f, paint(16f, MUTED))
            canvas.drawText(team.placementNumber.toString(), 860f, top + 39f, paint(21f, WHITE, bold = true).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText(team.totalKills.toString(), 1000f, top + 39f, paint(21f, WHITE, bold = true).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText(if (team.booyah) "+2" else "—", 1140f, top + 39f, paint(19f, if (team.booyah) GREEN else MUTED, bold = true).apply { textAlign = Paint.Align.CENTER })
            canvas.drawText(team.totalPoints.toString(), 1300f, top + 39f, paint(23f, GOLD, bold = true).apply { textAlign = Paint.Align.CENTER })
        }
        val footerTop = teamHeaderHeight + rankedWithPosition.size * teamRowHeight
        canvas.drawRoundRect(RectF(36f, footerTop.toFloat(), WIDTH - 36f, (footerTop + footerHeight - 12).toFloat()), 18f, 18f, fill(PANEL))
        val totalKills = ranked.sumOf { it.totalKills }
        val totalPoints = ranked.sumOf { it.totalPoints }
        canvas.drawText("TEAMS: ${ranked.size}", 64f, footerTop + 52f, subtitlePaint)
        canvas.drawText("TOTAL KILLS: $totalKills", 440f, footerTop + 52f, subtitlePaint)
        canvas.drawText("TOTAL TEAM POINTS: $totalPoints", 850f, footerTop + 52f, subtitlePaint)
        canvas.drawText(report.scoringRuleLabel.take(100), 64f, footerTop + 88f, paint(16f, MUTED))
        return bitmap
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
