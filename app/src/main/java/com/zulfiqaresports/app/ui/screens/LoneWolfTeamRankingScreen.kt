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
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun LoneWolfTeamRankingScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenFinalReport: () -> Unit,
    onFinalize: () -> Unit,
    onReopen: (String) -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    val outcome by viewModel.activeLoneWolfOutcome.collectAsState()
    val message by viewModel.message.collectAsState()
    val lifecycle = record?.lifecycleStatus ?: RecordLifecycle.ACTIVE
    var showFinalizeConfirm by rememberSaveable { mutableStateOf(false) }
    var showArchiveConfirm by rememberSaveable { mutableStateOf(false) }
    var showRestoreConfirm by rememberSaveable { mutableStateOf(false) }
    var showReopenDialog by rememberSaveable { mutableStateOf(false) }
    var reopenReason by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised).border(1.dp, ZfqColors.Border, CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("LONE WOLF TEAM RESULTS", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading result…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZfqColors.Surface)
                .border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(record?.recordName ?: "Lone Wolf Tournament", color = ZfqColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("LONE WOLF · ${record?.tournamentFormat ?: "—"}", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(if (outcome?.isFinal == true) "Winner: Team ${outcome?.winnerTeamNumber}" else "Winner pending — select the winning team first.", color = if (outcome?.isFinal == true) ZfqColors.Gold else ZfqColors.Muted, fontSize = 12.sp)
            Text("Winner is manually recorded by admin. No BR/CS points are calculated.", color = ZfqColors.Muted, fontSize = 11.sp)
        }

        outcome?.teams.orEmpty().forEach { team ->
            Card(
                modifier = Modifier.fillMaxWidth().border(if (team.isWinner) 1.5.dp else 1.dp, if (team.isWinner) ZfqColors.Gold else ZfqColors.Border, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = if (team.isWinner) ZfqColors.Gold.copy(alpha = 0.08f) else ZfqColors.Surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("TEAM ${team.teamNumber}", color = ZfqColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text(if (team.isWinner) "WINNER" else if (outcome?.isFinal == true) "RUNNER-UP" else "PENDING", color = if (team.isWinner) ZfqColors.Gold else ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    team.members.forEachIndexed { index, member ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}.", color = ZfqColors.Gold, fontSize = 11.sp)
                            Column(Modifier.weight(1f).padding(start = 7.dp)) {
                                Text(member.playerName ?: "Empty slot", color = ZfqColors.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("UID: ${member.freeFireUid ?: "—"}", color = ZfqColors.Subtle, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        message?.takeIf { it.isNotBlank() }?.let { Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2) }
        if (outcome?.isFinal == true && lifecycle != RecordLifecycle.ARCHIVED) {
            Button(onClick = onOpenFinalReport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red)) {
                Text("OPEN LONE WOLF RESULT REPORT", color = ZfqColors.Text, fontWeight = FontWeight.Bold)
            }
        }
        when (lifecycle) {
            RecordLifecycle.ACTIVE -> {
                Button(onClick = { showFinalizeConfirm = true }, enabled = outcome?.isFinal == true, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Gold, contentColor = ZfqColors.Background)) {
                    Text("FINALIZE & LOCK", fontWeight = FontWeight.Black)
                }
                OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text("ARCHIVE TOURNAMENT", color = ZfqColors.Red) }
            }
            RecordLifecycle.FINALIZED -> {
                Text("Editing locked. Reopening requires a reason and creates an activity log entry.", color = ZfqColors.Muted, fontSize = 11.sp)
                OutlinedButton(onClick = { showReopenDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("REOPEN WITH REASON", color = ZfqColors.Gold) }
                OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text("ARCHIVE TOURNAMENT", color = ZfqColors.Red) }
            }
            RecordLifecycle.ARCHIVED -> OutlinedButton(onClick = { showRestoreConfirm = true }, modifier = Modifier.fillMaxWidth()) { Text("RESTORE TOURNAMENT") }
        }
    }

    if (showFinalizeConfirm) AlertDialog(
        onDismissRequest = { showFinalizeConfirm = false },
        title = { Text("Finalize Lone Wolf result?") },
        text = { Text("Dono teams ka roster aur manually selected winner verify hai. Tournament finalize hone ke baad normal editing lock ho jayegi.") },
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
        text = { Text("Tournament restore ho jayega.") },
        confirmButton = { TextButton(onClick = { showRestoreConfirm = false; onRestore() }) { Text("RESTORE") } },
        dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("CANCEL") } }
    )
    if (showReopenDialog) AlertDialog(
        onDismissRequest = { showReopenDialog = false },
        title = { Text("Reopen finalized Lone Wolf tournament") },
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
