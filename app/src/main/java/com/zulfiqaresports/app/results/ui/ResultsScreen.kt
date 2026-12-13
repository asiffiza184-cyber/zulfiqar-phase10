package com.zulfiqaresports.app.results.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.results.domain.ResultRanking
import com.zulfiqaresports.app.results.model.ResultReport

private val ScreenBlack = Color(0xFF0B0B0F)
private val CardBlack = Color(0xFF17171E)
private val Crimson = Color(0xFFE04450)
private val Gold = Color(0xFFE2B957)
private val SecondaryText = Color(0xFFA8A8B1)

@Composable
fun ResultsScreen(
    report: ResultReport,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (report.tournamentMode == "CS" || report.tournamentMode == "LONE_WOLF") {
        CsTeamResultsScreen(report, onExportPng, onExportPdf, modifier)
        return
    }
    if (report.tournamentFormat == "DUO" || report.tournamentFormat == "SQUAD") {
        BrTeamResultsScreen(report, onExportPng, onExportPdf, modifier)
        return
    }
    val rankedPlayers = remember(report.players) { ResultRanking.rank(report.players) }
    val isComplete = report.players.size == 48
    val totalKills = rankedPlayers.sumOf { it.player.kills }
    val totalPoints = rankedPlayers.sumOf { it.player.totalPoints }
    val booyahCount = rankedPlayers.count { it.player.booyah }

    Surface(modifier = modifier.fillMaxSize(), color = ScreenBlack) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ZULFIQAR E SPORTS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("FINAL RESULTS", color = Crimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Text("${rankedPlayers.size}/48", color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Card(colors = CardDefaults.cardColors(containerColor = CardBlack), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(report.recordName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Record ID: ${report.recordId}", color = SecondaryText, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        SummaryValue("TOTAL POINTS", totalPoints.toString())
                        SummaryValue("TOTAL KILLS", totalKills.toString())
                        SummaryValue("BOOYAH", booyahCount.toString())
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportPng, enabled = isComplete, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Crimson)) {
                    Text("EXPORT PNG", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onExportPdf, enabled = isComplete, modifier = Modifier.weight(1f)) {
                    Text("EXPORT PDF", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            if (!isComplete) Text("Final export unlocks when all 48 player results are complete.", color = Gold, fontSize = 11.sp)

            Row(modifier = Modifier.fillMaxWidth().background(Crimson).padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                HeaderCell("RANK", Modifier.weight(0.45f))
                HeaderCell("PLAYER / UID", Modifier.weight(1.55f))
                HeaderCell("ELIM", Modifier.weight(0.45f))
                HeaderCell("K", Modifier.weight(0.25f))
                HeaderCell("B", Modifier.weight(0.25f))
                HeaderCell("PTS", Modifier.weight(0.4f))
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(rankedPlayers, key = { it.player.playerId }) { item ->
                    Row(modifier = Modifier.fillMaxWidth().background(CardBlack).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.rank.toString(), modifier = Modifier.weight(0.45f), color = when (item.rank) { 1 -> Gold; 2 -> Color.LightGray; 3 -> Color(0xFFCD936B); else -> Color.White }, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Column(modifier = Modifier.weight(1.55f)) {
                            Text(item.player.displayName, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("UID: ${item.player.uid}", color = SecondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(item.player.eliminationNumber.toString(), modifier = Modifier.weight(0.45f), color = Color.White, fontSize = 11.sp)
                        Text(item.player.kills.toString(), modifier = Modifier.weight(0.25f), color = Color.White, fontSize = 11.sp)
                        Text(if (item.player.booyah) "+2" else "—", modifier = Modifier.weight(0.25f), color = if (item.player.booyah) Gold else SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(item.player.totalPoints.toString(), modifier = Modifier.weight(0.4f), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(report.scoringRuleLabel, color = SecondaryText, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String) {
    Column {
        Text(label, color = SecondaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HeaderCell(label: String, modifier: Modifier) {
    Text(label, modifier = modifier, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
