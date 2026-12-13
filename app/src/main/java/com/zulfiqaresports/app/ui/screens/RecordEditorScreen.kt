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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.domain.BrTeamLayout
import com.zulfiqaresports.app.domain.TournamentSlotLayout

@Composable
fun RecordEditorScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onReview: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBulkStatistics: () -> Unit = {}
) {
    val record by viewModel.activeRecord.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val message by viewModel.message.collectAsState()
    var selectedSlot by rememberSaveable { mutableIntStateOf(0) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showNewPlayer by rememberSaveable { mutableStateOf(false) }

    val filled = slots.count { it.slot.playerId != null }
    val mode = record?.tournamentMode ?: "BR"
    val modeTitle = when (mode) { "LONE_WOLF" -> "LONE WOLF"; "CS" -> "CS"; else -> "BR" }
    val format = record?.tournamentFormat ?: BrTeamLayout.SOLO
    val teamSize = TournamentSlotLayout.teamSize(mode, format)
    val teamCount = TournamentSlotLayout.teamCount(mode, format)
    val playerCapacity = TournamentSlotLayout.playerCapacity(mode, format)
    val isTeamFormat = TournamentSlotLayout.isGrouped(mode, format)
    val teamGroups = remember(slots, teamCount) {
        (1..teamCount).associateWith { teamNumber ->
            slots.filter { it.slot.teamNumber == teamNumber }.sortedBy { it.slot.teamMemberPosition }
        }
    }
    val editable = record?.lifecycleStatus == RecordLifecycle.ACTIVE

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised).border(1.dp, ZfqColors.Border, CircleShape)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (isTeamFormat) "$modeTitle ${format} TEAM SLOTS" else "BR SOLO PLAYER SLOTS", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading tournament…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised).border(1.dp, ZfqColors.Border, CircleShape)) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZfqColors.Surface).border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(record?.recordName ?: "Tournament", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (isTeamFormat) Text("$teamCount teams · $teamSize players per team", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            if (!editable) {
                Text("${record?.lifecycleStatus ?: "READ ONLY"} · Player assignments are locked", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusPill("$filled / $playerCapacity PLAYERS")
                Text("${playerCapacity - filled} slots remaining", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { if (playerCapacity > 0) filled / playerCapacity.toFloat() else 0f },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = ZfqColors.Red,
                trackColor = ZfqColors.SurfaceRaised
            )
        }

        Text(
            if (editable && isTeamFormat) "Har team ke member slot mein player assign karein. Player replacement history automatically save hoti hai."
            else if (editable) "Select a slot to add or replace a player. Changes save automatically."
            else "Yeh tournament read-only hai. Reopen karne ke baad hi player assignments change honge.",
            color = if (editable) ZfqColors.Muted else ZfqColors.Gold, fontSize = 11.sp, lineHeight = 16.sp
        )

        if (isTeamFormat) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .background(ZfqColors.Gold.copy(alpha = 0.08f))
                    .border(1.dp, ZfqColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(15.dp))
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StatusPill("TEAM SLOT SETUP")
                Text(
                    when (mode) {
                        "CS" -> "Dono CS teams ke roster yahan assign honge. Match Result page par Booyah winner select hoga."
                        "LONE_WOLF" -> "Dono Lone Wolf teams ke roster yahan assign honge. Match Result page par admin winning team select karega."
                        else -> "BR Duo/Squad rosters ready hain. Har team ka placement aur har member ke kills Match Statistics page par enter honge."
                    },
                    color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (!isTeamFormat) {
                items(slots, key = { "${it.slot.recordId}-${it.slot.slotNumber}" }) { slot ->
                    PlayerSlotCard(slot = slot, onClick = {
                        if (editable) {
                            selectedSlot = slot.slot.slotNumber
                            viewModel.updatePlayerSearch("")
                            showPicker = true
                        }
                    })
                }
            } else {
                items((1..teamCount).toList(), key = { "team-$it" }) { teamNumber ->
                    TeamSlotGroup(
                        teamNumber = teamNumber,
                        teamSlots = teamGroups[teamNumber].orEmpty(),
                        teamSize = teamSize,
                        onMemberClick = { slot ->
                            if (editable) {
                                selectedSlot = slot.slot.slotNumber
                                viewModel.updatePlayerSearch("")
                                showPicker = true
                            }
                        }
                    )
                }
            }
        }

        if (!message.isNullOrBlank()) {
            Text(message.orEmpty(), color = ZfqColors.Gold, fontSize = 11.sp, lineHeight = 16.sp, maxLines = 2)
        }

        if (!isTeamFormat) {
            OutlinedButton(
                onClick = onOpenBulkStatistics,
                modifier = Modifier.fillMaxWidth().height(45.dp)
            ) { Text("BULK STATISTICS · CSV", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
        }

        Button(
            onClick = onReview,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
        ) {
            Text(if (isTeamFormat) "REVIEW TEAMS & MEMBERS" else "REVIEW ALL $playerCapacity PLAYERS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }

    if (showPicker && editable) {
        PlayerPickerDialog(
            viewModel = viewModel,
            slotNumber = selectedSlot,
            currentSlot = slots.firstOrNull { it.slot.slotNumber == selectedSlot },
            onDismiss = { showPicker = false },
            onChoose = { player -> viewModel.assignExistingPlayer(selectedSlot, player); showPicker = false },
            onAddNew = { showPicker = false; showNewPlayer = true },
            onClear = { viewModel.clearSlot(selectedSlot); showPicker = false }
        )
    }

    if (showNewPlayer && editable) {
        NewPlayerForSlotDialog(
            slotNumber = selectedSlot,
            onDismiss = { showNewPlayer = false },
            onSave = { name, phone, uid ->
                viewModel.addNewPlayerToSlot(selectedSlot, name, phone, uid)
                showNewPlayer = false
            }
        )
    }
}

@Composable
private fun PlayerSlotCard(slot: RecordSlotRow, onClick: () -> Unit, positionLabel: String? = null) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().border(1.dp, ZfqColors.Border, RoundedCornerShape(13.dp)),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = if (slot.slot.playerId == null) ZfqColors.Surface else ZfqColors.SurfaceRaised)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(positionLabel ?: slot.slot.slotNumber.toString().padStart(2, '0'), color = ZfqColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(slot.playerName ?: "Empty player slot", color = if (slot.playerName == null) ZfqColors.Muted else ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(slot.freeFireUid?.let { "UID: $it" } ?: "Tap to select registered player or add new", color = ZfqColors.Subtle, fontSize = 11.sp)
            }
            Icon(
                imageVector = if (slot.slot.playerId == null) Icons.Outlined.PersonAddAlt1 else Icons.Outlined.SwapHoriz,
                contentDescription = if (slot.slot.playerId == null) "Add player" else "Replace player",
                tint = if (slot.slot.playerId == null) ZfqColors.Gold else ZfqColors.Muted
            )
        }
    }
}

@Composable
private fun TeamSlotGroup(
    teamNumber: Int,
    teamSlots: List<RecordSlotRow>,
    teamSize: Int,
    onMemberClick: (RecordSlotRow) -> Unit
) {
    val assigned = teamSlots.count { it.slot.playerId != null }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ZfqColors.Surface)
            .border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("TEAM ${teamNumber.toString().padStart(2, '0')}", color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("$teamSize member positions", color = ZfqColors.Subtle, fontSize = 11.sp)
            }
            StatusPill("$assigned / $teamSize")
        }
        teamSlots.forEach { member ->
            val position = member.slot.teamMemberPosition ?: member.slot.slotNumber
            PlayerSlotCard(slot = member, positionLabel = "P$position", onClick = { onMemberClick(member) })
        }
    }
}

@Composable
private fun PlayerPickerDialog(
    viewModel: RecordWorkflowViewModel,
    slotNumber: Int,
    currentSlot: RecordSlotRow?,
    onDismiss: () -> Unit,
    onChoose: (PlayerEntity) -> Unit,
    onAddNew: () -> Unit,
    onClear: () -> Unit
) {
    val players by viewModel.availablePlayers.collectAsState()
    val query by viewModel.playerSearchQuery.collectAsState()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth(0.92f).clip(RoundedCornerShape(20.dp)).background(ZfqColors.Surface).border(1.dp, ZfqColors.Border, RoundedCornerShape(20.dp)).padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SELECT PLAYER · SLOT $slotNumber", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (currentSlot?.playerName != null) {
                Text("Current: ${currentSlot.playerName}", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updatePlayerSearch,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search name, mobile or UID", color = ZfqColors.Subtle, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ZfqColors.Text,
                    unfocusedTextColor = ZfqColors.Text,
                    focusedBorderColor = ZfqColors.Red,
                    unfocusedBorderColor = ZfqColors.Border,
                    cursorColor = ZfqColors.Red
                )
            )
            Button(
                onClick = onAddNew,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("REGISTER A NEW PLAYER", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Text("EXISTING PLAYERS", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            if (players.isEmpty()) {
                Text("No available registered players found. You can add a new player above.", color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 270.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(players, key = { it.id }) { player ->
                        Card(
                            onClick = { onChoose(player) },
                            colors = CardDefaults.cardColors(containerColor = ZfqColors.Background),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(player.playerName, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("UID: ${player.freeFireUid}", color = ZfqColors.Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            if (currentSlot?.slot?.playerId != null) {
                TextButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
                    Text("REMOVE PLAYER FROM THIS SLOT", color = ZfqColors.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("CLOSE", color = ZfqColors.Muted)
            }
        }
    }
}

@Composable
private fun NewPlayerForSlotDialog(
    slotNumber: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by rememberSaveable(slotNumber) { mutableStateOf("") }
    var phone by rememberSaveable(slotNumber) { mutableStateOf("") }
    var uid by rememberSaveable(slotNumber) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZfqColors.Surface,
        title = { Text("REGISTER PLAYER · SLOT $slotNumber", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerField(value = name, onValueChange = { name = it.take(60) }, label = "Player name")
                PlayerField(value = phone, onValueChange = { phone = it.take(16) }, label = "Mobile number", keyboardType = KeyboardType.Phone)
                PlayerField(value = uid, onValueChange = { uid = it.filter(Char::isDigit).take(20) }, label = "Free Fire UID", keyboardType = KeyboardType.Number)
                Text("All fields are required. The player will also be saved in the main Player Database.", color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, phone, uid) }, enabled = name.isNotBlank() && phone.isNotBlank() && uid.isNotBlank()) {
                Text("SAVE & ADD", color = ZfqColors.Gold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = ZfqColors.Muted) } }
    )
}

@Composable
private fun PlayerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ZfqColors.Text,
            unfocusedTextColor = ZfqColors.Text,
            focusedLabelColor = ZfqColors.Gold,
            unfocusedLabelColor = ZfqColors.Muted,
            focusedBorderColor = ZfqColors.Red,
            unfocusedBorderColor = ZfqColors.Border,
            cursorColor = ZfqColors.Red
        )
    )
}
