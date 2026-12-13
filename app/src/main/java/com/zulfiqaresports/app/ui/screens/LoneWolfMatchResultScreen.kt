package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun LoneWolfMatchResultScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewResults: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    val outcome by viewModel.activeLoneWolfOutcome.collectAsState()
    val message by viewModel.message.collectAsState()
    val editable = record?.lifecycleStatus == RecordLifecycle.ACTIVE

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised).border(1.dp, ZfqColors.Border, CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("LONE WOLF MATCH RESULT", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading match…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised).border(1.dp, ZfqColors.Border, CircleShape)) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZfqColors.Surface)
                .border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(record?.recordName ?: "Lone Wolf Tournament", color = ZfqColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("LONE WOLF · ${record?.tournamentFormat ?: "—"}", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "Admin manually winning team select karega. Koi BR points ya CS Booyah rule apply nahi hota.",
                color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp
            )
            outcome?.let {
                Text("Roster: ${it.assignedCount}/${it.playerCapacity} players", color = if (it.isRosterComplete) ZfqColors.Gold else ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(outcome?.teams.orEmpty(), key = { it.teamNumber }) { team ->
                Card(
                    modifier = Modifier.fillMaxWidth().border(
                        if (team.isWinner) 1.5.dp else 1.dp,
                        if (team.isWinner) ZfqColors.Gold else ZfqColors.Border,
                        RoundedCornerShape(15.dp)
                    ),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(containerColor = if (team.isWinner) ZfqColors.Gold.copy(alpha = 0.08f) else ZfqColors.Surface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("TEAM ${team.teamNumber}", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                Text("${team.members.size} player slots", color = ZfqColors.Muted, fontSize = 11.sp)
                            }
                            if (team.isWinner) Text("WINNING TEAM", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                        team.members.forEachIndexed { index, member ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("P${index + 1}", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Column(Modifier.weight(1f).padding(start = 9.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(member.playerName ?: "Empty player slot", color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("UID: ${member.freeFireUid ?: "—"}", color = ZfqColors.Subtle, fontSize = 11.sp)
                                }
                            }
                        }
                        Button(
                            onClick = { viewModel.selectLoneWolfWinner(team.teamNumber) },
                            enabled = editable && outcome?.isRosterComplete == true && !team.isWinner,
                            modifier = Modifier.fillMaxWidth().height(45.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (team.isWinner) ZfqColors.Gold else ZfqColors.Red,
                                contentColor = if (team.isWinner) ZfqColors.Background else ZfqColors.Text,
                                disabledContainerColor = ZfqColors.SurfaceRaised,
                                disabledContentColor = ZfqColors.Subtle
                            )
                        ) {
                            Text(if (team.isWinner) "WINNING TEAM SELECTED" else "SELECT TEAM ${team.teamNumber} AS WINNER", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        message?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2)
        }
        Button(
            onClick = onViewResults,
            enabled = outcome?.isFinal == true,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, disabledContainerColor = ZfqColors.SurfaceRaised)
        ) {
            Text("REVIEW LONE WOLF RESULT", color = ZfqColors.Text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        if (!editable) Text("Match editing locked hai. Result change karne ke liye tournament reopen karein.", color = ZfqColors.Gold, fontSize = 11.sp)
    }
}
