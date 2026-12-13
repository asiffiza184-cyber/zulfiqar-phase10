package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.BrRankedTeam
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun BrTeamRankingScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenFinalReport: () -> Unit,
    onFinalize: () -> Unit,
    onReopen: (String) -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    val ranking by viewModel.activeTeamRanking.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val message by viewModel.message.collectAsState()
    var showFinalizeConfirm by rememberSaveable { mutableStateOf(false) }
    var showArchiveConfirm by rememberSaveable { mutableStateOf(false) }
    var showRestoreConfirm by rememberSaveable { mutableStateOf(false) }
    var showReopenDialog by rememberSaveable { mutableStateOf(false) }
    var reopenReason by rememberSaveable { mutableStateOf("") }

    val current = ranking
    val lifecycle = record?.lifecycleStatus ?: RecordLifecycle.ACTIVE
    val format = record?.tournamentFormat ?: BrTeamLayout.DUO
    val teamCount = BrTeamLayout.teamCount(format)
    val rankedByNumber = current?.teams.orEmpty().associateBy { it.teamNumber }
    val slotsByTeam = slots.filter { it.slot.teamNumber != null }.groupBy { it.slot.teamNumber }
    val teamsByNumber = teams.associateBy { it.teamNumber }
    val placementsComplete = teams.count { it.placementNumber != null }

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(Modifier.weight(1f)) {
                Text("BR TEAM RANKING", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading tournament…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
        }

        if (current == null) {
            Text("Team ranking load ho rahi hai…", color = ZfqColors.Muted, fontSize = 12.sp)
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(current.record.recordName, color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    StatusPill(
                        when {
                            lifecycle == RecordLifecycle.FINALIZED -> "FINALIZED · LOCKED"
                            lifecycle == RecordLifecycle.ARCHIVED -> "ARCHIVED · READ ONLY"
                            current.isFinal -> "READY TO FINALIZE · $teamCount/$teamCount TEAMS"
                            else -> "PROVISIONAL · $placementsComplete/$teamCount PLACEMENTS"
                        }
                    )
                    LinearProgressIndicator(
                        progress = { current.completeCount / 48f },
                        modifier = Modifier.fillMaxWidth().clip(CircleShape),
                        color = ZfqColors.Red,
                        trackColor = ZfqColors.SurfaceRaised
                    )
                    Text(
                        "Players: ${current.assignedCount}/48 · Member kills: ${current.completeCount}/48 · Team placements: $placementsComplete/$teamCount",
                        color = ZfqColors.Muted, fontSize = 11.sp
                    )
                    Text(
                        "Score = team placement points + all member kills + one +2 Booyah team bonus.",
                        color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp
                    )
                    if (!current.isFinal && lifecycle == RecordLifecycle.ACTIVE) {
                        Text(
                            "Final result ke liye har member ke kills, har team ka unique placement aur placement 1 par ek Booyah team required hai.",
                            color = ZfqColors.Gold, fontSize = 11.sp, lineHeight = 16.sp
                        )
                    }
                    if (current.isFinal && lifecycle != RecordLifecycle.ARCHIVED) {
                        Button(onClick = onOpenFinalReport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red)) {
                            Text("OPEN TEAM RESULTS & EXPORT", color = ZfqColors.Text, fontWeight = FontWeight.Bold)
                        }
                    }
                    when (lifecycle) {
                        RecordLifecycle.ACTIVE -> {
                            Button(
                                onClick = { showFinalizeConfirm = true },
                                enabled = current.isFinal,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Gold, contentColor = ZfqColors.Background)
                            ) { Text("FINALIZE & LOCK", fontWeight = FontWeight.Black) }
                            OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("ARCHIVE TOURNAMENT", color = ZfqColors.Red)
                            }
                        }
                        RecordLifecycle.FINALIZED -> {
                            Text("Editing locked. Reopening requires a reason and creates an activity log entry.", color = ZfqColors.Muted, fontSize = 11.sp)
                            OutlinedButton(onClick = { showReopenDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("REOPEN WITH REASON", color = ZfqColors.Gold)
                            }
                            OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("ARCHIVE TOURNAMENT", color = ZfqColors.Red)
                            }
                        }
                        RecordLifecycle.ARCHIVED -> {
                            Button(onClick = { showRestoreConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("RESTORE TOURNAMENT")
                            }
                        }
                    }
                }
            }
        }

        message?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items((1..teamCount).toList(), key = { "br-ranked-team-$it" }) { teamNumber ->
                val members = slotsByTeam[teamNumber].orEmpty().sortedBy { it.slot.teamMemberPosition }
                BrRankedTeamCard(
                    teamNumber = teamNumber,
                    team = rankedByNumber[teamNumber],
                    members = members,
                    booyah = teamsByNumber[teamNumber]?.booyah == true
                )
            }
        }
    }

    if (showFinalizeConfirm) AlertDialog(
        onDismissRequest = { showFinalizeConfirm = false },
        title = { Text("Finalize team results?") },
        text = { Text("All 48 player kills, unique team placements aur Booyah winner verify hain. Finalize ke baad normal editing lock ho jayegi.") },
        confirmButton = { TextButton(onClick = { showFinalizeConfirm = false; onFinalize() }) { Text("FINALIZE") } },
        dismissButton = { TextButton(onClick = { showFinalizeConfirm = false }) { Text("CANCEL") } }
    )
    if (showArchiveConfirm) AlertDialog(
        onDismissRequest = { showArchiveConfirm = false },
        title = { Text("Archive tournament?") },
        text = { Text("Tournament active list se archived ho jayega. Data delete nahi hoga.") },
        confirmButton = { TextButton(onClick = { showArchiveConfirm = false; onArchive() }) { Text("ARCHIVE") } },
        dismissButton = { TextButton(onClick = { showArchiveConfirm = false }) { Text("CANCEL") } }
    )
    if (showRestoreConfirm) AlertDialog(
        onDismissRequest = { showRestoreConfirm = false },
        title = { Text("Restore tournament?") },
        text = { Text("Tournament previous lifecycle state mein restore hoga.") },
        confirmButton = { TextButton(onClick = { showRestoreConfirm = false; onRestore() }) { Text("RESTORE") } },
        dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("CANCEL") } }
    )
    if (showReopenDialog) AlertDialog(
        onDismissRequest = { showReopenDialog = false },
        title = { Text("Reopen finalized tournament") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reason required (5–240 characters).")
                OutlinedTextField(value = reopenReason, onValueChange = { reopenReason = it.take(240) }, modifier = Modifier.fillMaxWidth(), label = { Text("Reason") }, minLines = 2)
            }
        },
        confirmButton = { TextButton(enabled = reopenReason.trim().length in 5..240, onClick = { showReopenDialog = false; onReopen(reopenReason); reopenReason = "" }) { Text("REOPEN") } },
        dismissButton = { TextButton(onClick = { showReopenDialog = false }) { Text("CANCEL") } }
    )
}

@Composable
private fun BrRankedTeamCard(teamNumber: Int, team: BrRankedTeam?, members: List<RecordSlotRow>, booyah: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, ZfqColors.Border, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("TEAM ${teamNumber.toString().padStart(2, '0')}", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text(if (team == null) "PENDING" else "#${team.rank}", color = if (team?.rank == 1) ZfqColors.Gold else ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (team != null) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("PLACE ${team.placementNumber} · ${team.totalKills} KILLS${if (booyah) " · BOOYAH" else ""}", color = ZfqColors.Muted, fontSize = 11.sp)
                    Text("${team.totalPoints} PTS", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
                Text("Placement +${team.placementPoints}  ·  Kills +${team.killPoints}  ·  Booyah +${team.booyahPoints}", color = ZfqColors.Subtle, fontSize = 11.sp)
            } else {
                Text("Placement ya tamam member kills pending hain.", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            members.forEachIndexed { index, member ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("${index + 1}. ${member.playerName ?: "Empty slot"}", color = ZfqColors.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("UID: ${member.freeFireUid ?: "—"}", color = ZfqColors.Subtle, fontSize = 11.sp)
                    }
                    Text("${member.slot.kills ?: "—"} K", color = ZfqColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
