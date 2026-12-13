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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.data.local.RecordTeamEntity
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.MatchStatValidator
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun BrTeamMatchStatisticsScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val teams by viewModel.teams.collectAsState()
    val ranking by viewModel.activeTeamRanking.collectAsState()
    val message by viewModel.message.collectAsState()
    val pendingWrites by viewModel.pendingWriteCount.collectAsState()
    val format = record?.tournamentFormat ?: BrTeamLayout.DUO
    val teamSize = BrTeamLayout.teamSize(format)
    val teamCount = BrTeamLayout.teamCount(format)
    val editable = record?.lifecycleStatus == RecordLifecycle.ACTIVE && record?.scoringVersion == 2
    val assignedCount = slots.count { it.slot.playerId != null }
    val killsComplete = slots.count { it.slot.playerId != null && it.slot.kills != null }
    val slotsByTeam = slots.filter { it.slot.teamNumber != null }.groupBy { it.slot.teamNumber }
    val teamsByNumber = teams.associateBy { it.teamNumber }

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("BR ${format} MATCH STATS", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading tournament…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.clip(CircleShape)) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(record?.recordName ?: "Tournament", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("$killsComplete / 48 KILLS")
                    Spacer(Modifier.weight(1f))
                    Text("${ranking?.teams?.size ?: 0} / $teamCount teams scored", color = ZfqColors.Muted, fontSize = 11.sp)
                }
                LinearProgressIndicator(
                    progress = { killsComplete / 48f },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = ZfqColors.Red,
                    trackColor = ZfqColors.SurfaceRaised
                )
                Text(
                    if (!editable) "Record ${record?.lifecycleStatus ?: "READ ONLY"} hai. Statistics read-only hain."
                    else "Har team ka placement enter karein aur har member ke kills alag save karein. Team points automatic calculate honge.",
                    color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("TEAM RESULTS & MEMBER KILLS", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(if (pendingWrites > 0) "SAVING…" else "AUTO-SAVED", color = if (pendingWrites > 0) ZfqColors.Gold else ZfqColors.Muted, fontSize = 11.sp)
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items((1..teamCount).toList(), key = { "br-team-stats-$it" }) { teamNumber ->
                val team = teamsByNumber[teamNumber] ?: RecordTeamEntity(
                    recordId = record?.id.orEmpty(), teamNumber = teamNumber, updatedAt = 0L
                )
                val members = slotsByTeam[teamNumber].orEmpty().sortedBy { it.slot.teamMemberPosition }
                BrTeamStatisticsCard(
                    team = team,
                    members = members,
                    teamSize = teamSize,
                    teamCount = teamCount,
                    enabled = editable,
                    onPlacementChange = { value ->
                        if (value != 1 && team.booyah) viewModel.updateTeamBooyah(teamNumber, false)
                        viewModel.updateTeamPlacement(teamNumber, value)
                    },
                    onBooyahChange = { viewModel.updateTeamBooyah(teamNumber, it) },
                    onKillsChange = { slotNumber, value -> viewModel.updateKills(slotNumber, value) }
                )
            }
        }

        message?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.SurfaceRaised, contentColor = ZfqColors.Text)
        ) { Text("BACK TO REVIEW", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
    }
}

@Composable
private fun BrTeamStatisticsCard(
    team: RecordTeamEntity,
    members: List<RecordSlotRow>,
    teamSize: Int,
    teamCount: Int,
    enabled: Boolean,
    onPlacementChange: (Int?) -> Unit,
    onBooyahChange: (Boolean) -> Unit,
    onKillsChange: (Int, Int?) -> Unit
) {
    var placementText by rememberSaveable(team.recordId, team.teamNumber) {
        mutableStateOf(team.placementNumber?.toString().orEmpty())
    }
    val placement = placementText.toIntOrNull()?.takeIf { it in 1..teamCount }
    val validKills = members.count { it.slot.playerId != null && it.slot.kills != null }
    val teamKills = members.sumOf { it.slot.kills ?: 0 }

    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, ZfqColors.Border, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("TEAM ${team.teamNumber.toString().padStart(2, '0')}", color = ZfqColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("$validKills / $teamSize KILLS", color = if (validKills == teamSize) ZfqColors.Green else ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = placementText,
                    onValueChange = { raw ->
                        val text = raw.filter(Char::isDigit).take(2)
                        placementText = text
                        when {
                            text.isBlank() -> onPlacementChange(null)
                            text.toIntOrNull() in 1..teamCount -> onPlacementChange(text.toInt())
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    singleLine = true,
                    label = { Text("TEAM PLACEMENT · 1–$teamCount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ZfqColors.Text,
                        unfocusedTextColor = ZfqColors.Text,
                        focusedBorderColor = ZfqColors.Gold,
                        unfocusedBorderColor = ZfqColors.Border,
                        focusedLabelColor = ZfqColors.Gold,
                        unfocusedLabelColor = ZfqColors.Muted
                    )
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(teamKills.toString(), color = ZfqColors.Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("TEAM KILLS", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = team.booyah,
                    onCheckedChange = onBooyahChange,
                    enabled = enabled && (placement == 1 || team.booyah),
                    colors = CheckboxDefaults.colors(
                        checkedColor = ZfqColors.Red,
                        uncheckedColor = ZfqColors.Muted,
                        checkmarkColor = ZfqColors.Text
                    ),
                    modifier = Modifier.width(42.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text("BOOYAH TEAM", color = ZfqColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(if (placement == 1) "+2 team bonus" else "Winner placement required", color = ZfqColors.Muted, fontSize = 11.sp)
                }
                if (team.booyah) Text("WINNER", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
            members.forEachIndexed { index, member ->
                BrTeamMemberKillsRow(
                    recordId = member.slot.recordId,
                    slot = member,
                    memberPosition = index + 1,
                    enabled = enabled,
                    onKillsChange = { onKillsChange(member.slot.slotNumber, it) }
                )
            }
        }
    }
}

@Composable
private fun BrTeamMemberKillsRow(
    recordId: String,
    slot: RecordSlotRow,
    memberPosition: Int,
    enabled: Boolean,
    onKillsChange: (Int?) -> Unit
) {
    var killsText by rememberSaveable(recordId, slot.slot.slotNumber) {
        mutableStateOf(slot.slot.kills?.toString().orEmpty())
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "MEMBER $memberPosition · ${slot.playerName ?: "Empty player slot"}",
                color = if (slot.playerName == null) ZfqColors.Muted else ZfqColors.Text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text("UID: ${slot.freeFireUid ?: "—"}", color = ZfqColors.Subtle, fontSize = 11.sp)
        }
        OutlinedTextField(
            value = killsText,
            onValueChange = { raw ->
                val text = raw.filter(Char::isDigit).take(3)
                killsText = text
                when {
                    text.isBlank() -> onKillsChange(null)
                    text.toIntOrNull() in 0..MatchStatValidator.MAX_KILLS && slot.slot.playerId != null -> onKillsChange(text.toInt())
                }
            },
            modifier = Modifier.width(88.dp),
            enabled = enabled && slot.slot.playerId != null,
            singleLine = true,
            label = { Text("KILLS") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ZfqColors.Text,
                unfocusedTextColor = ZfqColors.Text,
                focusedBorderColor = ZfqColors.Gold,
                unfocusedBorderColor = ZfqColors.Border,
                focusedLabelColor = ZfqColors.Gold,
                unfocusedLabelColor = ZfqColors.Muted
            )
        )
    }
}
