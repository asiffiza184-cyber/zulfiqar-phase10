package com.zulfiqaresports.app.results.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.results.model.ResultReport

@Composable
fun CsTeamResultsScreen(
    report: ResultReport,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize(), color = Color(0xFF0B0B0F)) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("ZULFIQAR E SPORTS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${if (report.tournamentMode == "CS") "CLASH SQUAD" else "LONE WOLF"} · ${report.tournamentFormat} · FINAL RESULT", color = Color(0xFFE04450), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17171E)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(report.recordName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Tournament ID: ${report.recordId}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                    Text("WINNER: TEAM ${report.winnerTeamNumber}", color = Color(0xFFE2B957), fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text(
                        if (report.tournamentMode == "CS") "Booyah decides the match winner. No BR points are applied."
                        else "Tournament admin manually selected the winner. No BR/CS points or Booyah are applied.",
                        color = Color(0xFFA8A8B1), fontSize = 11.sp
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportPng, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE04450))) {
                    Text("EXPORT PNG", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                    Text("EXPORT PDF", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            report.teams.sortedBy { it.placementNumber }.forEach { team ->
                Card(
                    modifier = Modifier.fillMaxWidth().border(if (team.placementNumber == 1) 1.5.dp else 1.dp, if (team.placementNumber == 1) Color(0xFFE2B957) else Color(0xFF30303A), RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = if (team.placementNumber == 1) Color(0xFF332B19) else Color(0xFF17171E)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("TEAM ${team.teamNumber}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (team.placementNumber == 1) if (report.tournamentMode == "CS") "BOOYAH WINNER" else "WINNER" else "RUNNER-UP",
                                    color = if (team.placementNumber == 1) Color(0xFFE2B957) else Color(0xFFA8A8B1), fontSize = 11.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            Text(if (team.placementNumber == 1) "WINNER" else "2ND", color = if (team.placementNumber == 1) Color(0xFFE2B957) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        team.members.sortedBy { it.slotNumber }.forEachIndexed { index, member ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("P${index + 1}", color = Color(0xFFE2B957), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Column(Modifier.weight(1f).padding(start = 9.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(member.displayName, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("UID: ${member.uid}", color = Color(0xFFA8A8B1), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(report.scoringRuleLabel, color = Color(0xFFA8A8B1), fontSize = 11.sp)
        }
    }
}
