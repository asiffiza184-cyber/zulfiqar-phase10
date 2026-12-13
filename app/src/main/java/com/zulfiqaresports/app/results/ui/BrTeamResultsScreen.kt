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
import com.zulfiqaresports.app.results.model.ResultReport

private data class RankedTeamResult(val rank: Int, val team: com.zulfiqaresports.app.results.model.ResultTeam)

@Composable
fun BrTeamResultsScreen(
    report: ResultReport,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ranked = remember(report.teams) {
        val sorted = report.teams.sortedWith(compareByDescending<com.zulfiqaresports.app.results.model.ResultTeam> { it.totalPoints }.thenBy { it.teamNumber })
        var currentRank = 0
        var previousPoints: Int? = null
        sorted.mapIndexed { index, team ->
            if (previousPoints != team.totalPoints) currentRank = index + 1
            previousPoints = team.totalPoints
            RankedTeamResult(currentRank, team)
        }
    }
    val teamCount = report.teams.size
    val totalKills = report.teams.sumOf { it.totalKills }
    val totalPoints = report.teams.sumOf { it.totalPoints }

    Surface(modifier = modifier.fillMaxSize(), color = Color(0xFF0B0B0F)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("ZULFIQAR E SPORTS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("BR ${report.tournamentFormat} · FINAL TEAM RESULTS", color = Color(0xFFE04450), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17171E)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(report.recordName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Tournament ID: ${report.recordId}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TeamSummary("TEAMS", "$teamCount/$teamCount")
                        TeamSummary("TOTAL KILLS", totalKills.toString())
                        TeamSummary("TEAM POINTS", totalPoints.toString())
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportPng, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE04450))) {
                    Text("EXPORT PNG", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                    Text("EXPORT PDF", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(ranked, key = { it.team.teamNumber }) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17171E)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("#${item.rank}", color = if (item.rank == 1) Color(0xFFE2B957) else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text("TEAM ${item.team.teamNumber.toString().padStart(2, '0')}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("PLACEMENT ${item.team.placementNumber}${if (item.team.booyah) " · BOOYAH" else ""}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                                }
                                Text("${item.team.totalPoints} PTS", color = Color(0xFFE2B957), fontSize = 15.sp, fontWeight = FontWeight.Black)
                            }
                            Text("Placement +${item.team.placementPoints}  ·  Kills +${item.team.killPoints}  ·  Booyah +${item.team.booyahPoints}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                            item.team.members.forEachIndexed { index, member ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text("${index + 1}. ${member.displayName}", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("UID: ${member.uid}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                                    }
                                    Text("${member.kills} K", color = Color(0xFFE2B957), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Text(report.scoringRuleLabel, color = Color(0xFFA8A8B1), fontSize = 11.sp)
        }
    }
}

@Composable
private fun TeamSummary(label: String, value: String) {
    Column {
        Text(label, color = Color(0xFFA8A8B1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color(0xFFE2B957), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
