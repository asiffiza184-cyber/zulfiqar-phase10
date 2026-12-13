package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.domain.RankedPlayer
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors
import java.util.Locale

@Composable
fun RecordRankingScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFinalReport: () -> Unit = {},
    onFinalize: () -> Unit = {},
    onReopen: (String) -> Unit = {},
    onArchive: () -> Unit = {},
    onRestore: () -> Unit = {}
) {
    val ranking by viewModel.activeRanking.collectAsState()
    val message by viewModel.message.collectAsState()
    var showFinalizeConfirm by rememberSaveable { mutableStateOf(false) }
    var showArchiveConfirm by rememberSaveable { mutableStateOf(false) }
    var showRestoreConfirm by rememberSaveable { mutableStateOf(false) }
    var showReopenDialog by rememberSaveable { mutableStateOf(false) }
    var reopenReason by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AUTOMATIC RANKING", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(ranking?.record?.displayId ?: "Loading record…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.clip(CircleShape)) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
            }
        }

        if (ranking == null) {
            EmptyState("…", "Loading ranking", "Saved record performance is being read from the local database.")
        } else {
            val current = ranking!!
            val lifecycle = current.record.lifecycleStatus
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .background(ZfqColors.Surface)
                    .border(1.dp, ZfqColors.Border, RoundedCornerShape(15.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(current.record.recordName, color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                StatusPill(when {
                    current.isLegacy -> "HISTORICAL · READ ONLY"
                    lifecycle == RecordLifecycle.FINALIZED -> "FINALIZED · LOCKED"
                    lifecycle == RecordLifecycle.ARCHIVED -> "ARCHIVED · READ ONLY"
                    current.isFinal -> "READY TO FINALIZE · 48/48"
                    else -> "PROVISIONAL · ${current.completeCount}/48 COMPLETE"
                })
                LinearProgressIndicator(
                    progress = { current.completeCount / 48f },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = ZfqColors.Red,
                    trackColor = ZfqColors.SurfaceRaised
                )
                Text("Players assigned: ${current.assignedCount}/48 · Complete statistics: ${current.completeCount}/48", color = ZfqColors.Muted, fontSize = 11.sp)
                Text(
                    if (current.isLegacy) "Historical results preserved · scoring is not recalculated"
                    else "Players assigned: ${current.assignedCount}/48 · Complete entries: ${current.completeCount}/48",
                    color = ZfqColors.Muted, fontSize = 11.sp
                )
                if (current.isLegacy) {
                    Text(
                        "Yeh record purane scoring format mein save hua tha. Original data preserve hai; missing elimination numbers guess nahi kiye jayenge.",
                        color = ZfqColors.Gold, fontSize = 11.sp, lineHeight = 16.sp
                    )
                } else if (!current.isFinal) {
                    Text(
                        "Final ranking ke liye har player ka unique elimination number 1–48, kills aur sirf ek Booyah winner required hai.",
                        color = ZfqColors.Gold, fontSize = 11.sp, lineHeight = 16.sp
                    )
                }
                if (current.isFinal && !current.isLegacy) {
                    Button(
                        onClick = onOpenFinalReport,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
                    ) { Text("OPEN RESULTS & EXPORT", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                }

                when (lifecycle) {
                    RecordLifecycle.ACTIVE -> {
                        Button(
                            onClick = { showFinalizeConfirm = true },
                            enabled = current.isFinal && !current.isLegacy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Gold, contentColor = ZfqColors.Background)
                        ) { Text("FINALIZE & LOCK RECORD", fontWeight = FontWeight.Black, fontSize = 11.sp) }
                        OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("ARCHIVE RECORD", color = ZfqColors.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                    RecordLifecycle.FINALIZED -> {
                        Text("Normal editing is disabled. Reopening requires a reason and is written to local activity history.", color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                        OutlinedButton(onClick = { showReopenDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("REOPEN WITH REASON", color = ZfqColors.Gold, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { showArchiveConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("ARCHIVE RECORD", color = ZfqColors.Red, fontWeight = FontWeight.Bold)
                        }
                    }
                    RecordLifecycle.ARCHIVED -> {
                        Text("Archived records are read-only and excluded from active work. Restore returns the previous lifecycle state.", color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                        Button(onClick = { showRestoreConfirm = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)) {
                            Text("RESTORE RECORD", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            message?.let { Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${current.players.size} RANKED PLAYERS", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(if (current.isLegacy) "HISTORICAL" else "AUTO POINTS", color = ZfqColors.Subtle, fontSize = 11.sp)
            }
            if (current.players.isEmpty()) {
                EmptyState(
                    if (current.isLegacy) "▤" else "◎",
                    if (current.isLegacy) "Historical record" else "No calculated scores",
                    if (current.isLegacy) "Purani history database mein safe hai. Naye scoring records ke liye Home se new record banayein."
                    else "Elimination number aur kills enter karne ke baad app automatically points calculate karegi."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) { items(current.players, key = { it.playerId }) { RankedPlayerCard(it) } }
            }
        }
    }

    if (showFinalizeConfirm) AlertDialog(
        onDismissRequest = { showFinalizeConfirm = false },
        containerColor = ZfqColors.Surface,
        title = { Text("Finalize and lock?", color = ZfqColors.Text) },
        text = { Text("48 players aur tamam statistics complete hain. Finalize karne ke baad normal editing band ho jayegi.", color = ZfqColors.Muted) },
        confirmButton = { TextButton(onClick = { showFinalizeConfirm = false; onFinalize() }) { Text("FINALIZE", color = ZfqColors.Gold) } },
        dismissButton = { TextButton(onClick = { showFinalizeConfirm = false }) { Text("CANCEL", color = ZfqColors.Muted) } }
    )
    if (showArchiveConfirm) AlertDialog(
        onDismissRequest = { showArchiveConfirm = false },
        containerColor = ZfqColors.Surface,
        title = { Text("Archive this record?", color = ZfqColors.Text) },
        text = { Text("Record active list se archived state mein chala jayega. Data delete nahi hoga aur baad mein restore ho sakta hai.", color = ZfqColors.Muted) },
        confirmButton = { TextButton(onClick = { showArchiveConfirm = false; onArchive() }) { Text("ARCHIVE", color = ZfqColors.Red) } },
        dismissButton = { TextButton(onClick = { showArchiveConfirm = false }) { Text("CANCEL", color = ZfqColors.Muted) } }
    )
    if (showRestoreConfirm) AlertDialog(
        onDismissRequest = { showRestoreConfirm = false },
        containerColor = ZfqColors.Surface,
        title = { Text("Restore record?", color = ZfqColors.Text) },
        text = { Text("Record apni previous Active ya Finalized state mein restore ho jayega.", color = ZfqColors.Muted) },
        confirmButton = { TextButton(onClick = { showRestoreConfirm = false; onRestore() }) { Text("RESTORE", color = ZfqColors.Gold) } },
        dismissButton = { TextButton(onClick = { showRestoreConfirm = false }) { Text("CANCEL", color = ZfqColors.Muted) } }
    )
    if (showReopenDialog) AlertDialog(
        onDismissRequest = { showReopenDialog = false },
        containerColor = ZfqColors.Surface,
        title = { Text("Reopen finalized record", color = ZfqColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reason required (5–240 characters). Reopen action local activity history mein record hogi.", color = ZfqColors.Muted, fontSize = 12.sp)
                OutlinedTextField(value = reopenReason, onValueChange = { reopenReason = it.take(240) }, modifier = Modifier.fillMaxWidth(), label = { Text("Reason") }, minLines = 2)
            }
        },
        confirmButton = { TextButton(enabled = reopenReason.trim().length in 5..240, onClick = { showReopenDialog = false; onReopen(reopenReason); reopenReason = "" }) { Text("REOPEN", color = ZfqColors.Gold) } },
        dismissButton = { TextButton(onClick = { showReopenDialog = false }) { Text("CANCEL", color = ZfqColors.Muted) } }
    )
}

@Composable
private fun RankedPlayerCard(player: RankedPlayer) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (player.rank == 1) "#1" else "#${player.rank}", color = if (player.rank == 1) ZfqColors.Gold else ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Column(modifier = Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(player.playerName, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("UID: ${player.uid} · SLOT ${player.slotNumber}", color = ZfqColors.Muted, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(player.totalPoints.toString(), color = ZfqColors.Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text("POINTS", color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Metric("ELIMINATION", player.eliminationNumber.toString(), player.eliminationPoints)
                Metric("KILLS", player.kills.toString(), player.killPoints)
                Metric("BOOYAH", if (player.booyah) "YES" else "—", player.booyahPoints)
            }
            if (player.booyah) Text("BOOYAH WINNER", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, points: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = ZfqColors.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text("+$points pts", color = ZfqColors.Muted, fontSize = 11.sp)
    }
}
