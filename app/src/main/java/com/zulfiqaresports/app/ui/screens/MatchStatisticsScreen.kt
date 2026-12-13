package com.zulfiqaresports.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.MatchStatValidator
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun MatchStatisticsScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    if (record?.tournamentMode == "BR" && record?.tournamentFormat in setOf("DUO", "SQUAD")) {
        BrTeamMatchStatisticsScreen(viewModel = viewModel, onBack = onBack, onOpenSettings = onOpenSettings)
    } else {
        SoloMatchStatisticsScreen(viewModel = viewModel, onBack = onBack, onOpenSettings = onOpenSettings)
    }
}

@Composable
private fun SoloMatchStatisticsScreen(
    viewModel: RecordWorkflowViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val record by viewModel.activeRecord.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val message by viewModel.message.collectAsState()
    val pendingWrites by viewModel.pendingWriteCount.collectAsState()
    val ranking by viewModel.activeRanking.collectAsState()
    val assignedSlots = slots.filter { it.slot.playerId != null }
    val completeCount = ranking?.completeCount ?: 0
    val editable = record?.lifecycleStatus == RecordLifecycle.ACTIVE && record?.scoringVersion == 2

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised)
                    .border(1.dp, ZfqColors.Border, CircleShape)
            ) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text) }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("MATCH STATISTICS", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(record?.displayId ?: "Loading record…", color = ZfqColors.Muted, fontSize = 11.sp)
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.clip(CircleShape).background(ZfqColors.SurfaceRaised)
                    .border(1.dp, ZfqColors.Border, CircleShape)
            ) { Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text) }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(record?.recordName ?: "Record", color = ZfqColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("$completeCount / 48 COMPLETE")
                    Spacer(Modifier.weight(1f))
                    Text("${48 - completeCount} remaining", color = ZfqColors.Muted, fontSize = 11.sp)
                }
                LinearProgressIndicator(
                    progress = { completeCount / 48f },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = ZfqColors.Red,
                    trackColor = ZfqColors.SurfaceRaised
                )
                Text(
                    when {
                        ranking?.isLegacy == true -> "Yeh historical record read-only hai. Iski saved history preserve hai; naye results ke liye naya record banayein."
                        editable -> "Elimination number aur kills enter karein. Har update automatically local database mein save hota hai; points app khud calculate karti hai."
                        else -> "Record ${record?.lifecycleStatus ?: "READ ONLY"} hai. Statistics read-only hain. Edit ke liye record ko reopen karein."
                    },
                    color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("PLAYER PERFORMANCE", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Spacer(Modifier.weight(1f))
            Text(
                if (pendingWrites > 0) "SAVING $pendingWrites…" else "AUTO-SAVED",
                color = if (pendingWrites > 0) ZfqColors.Gold else ZfqColors.Muted,
                fontSize = 11.sp, fontWeight = FontWeight.Bold
            )
        }

        if (ranking?.isLegacy == true) {
            Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("HISTORICAL RECORD", color = ZfqColors.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Is record ko us waqt save kiye gaye results ke saath preserve kiya gaya hai. Missing elimination data ko guess nahi kiya jayega.", color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(assignedSlots, key = { "stats-${it.slot.recordId}-${it.slot.slotNumber}" }) { slot ->
                    MatchStatsCard(
                        slot = slot,
                        onKillsChange = { value -> viewModel.updateKills(slot.slot.slotNumber, value) },
                        onEliminationChange = { value -> viewModel.updateEliminationNumber(slot.slot.slotNumber, value) },
                        onBooyahChange = { value -> viewModel.updateBooyah(slot.slot.slotNumber, value) },
                        onClearBooyah = { viewModel.clearBooyah(slot.slot.slotNumber) },
                        enabled = editable
                    )
                }
            }
        }

        AnimatedVisibility(visible = !message.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
            Text(message.orEmpty(), color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.SurfaceRaised, contentColor = ZfqColors.Text)
        ) { Text("BACK TO PLAYER REVIEW", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
    }
}

@Composable
private fun MatchStatsCard(
    slot: RecordSlotRow,
    onKillsChange: (Int?) -> Unit,
    onEliminationChange: (Int?) -> Unit,
    onBooyahChange: (Boolean) -> Unit,
    onClearBooyah: () -> Unit,
    enabled: Boolean
) {
    val slotNumber = slot.slot.slotNumber
    val recordId = slot.slot.recordId
    var killsText by rememberSaveable(recordId, slotNumber) { mutableStateOf(slot.slot.kills?.toString().orEmpty()) }
    var eliminationText by rememberSaveable(recordId, slotNumber) { mutableStateOf(slot.slot.eliminationNumber?.toString().orEmpty()) }
    val kills = killsText.toIntOrNull()?.takeIf { it in 0..MatchStatValidator.MAX_KILLS }
    val elimination = eliminationText.toIntOrNull()?.takeIf { it in 1..48 }
    val complete = kills != null && elimination != null
    val eliminationPoints = elimination?.let { 49 - it } ?: 0
    val killPoints = kills ?: 0
    val booyahPoints = if (slot.slot.booyah == true) MatchStatValidator.BOOYAH_BONUS_POINTS else 0
    val preview = if (complete) eliminationPoints + killPoints + booyahPoints else null

    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize()
            .border(1.dp, ZfqColors.Border, RoundedCornerShape(13.dp)),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(slotNumber.toString().padStart(2, '0'), color = ZfqColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(slot.playerName ?: "Player", color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("UID: ${slot.freeFireUid.orEmpty()}", color = ZfqColors.Subtle, fontSize = 11.sp)
                }
                Text(if (complete) "SAVED" else "PENDING", color = if (complete) ZfqColors.Green else ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatNumberField(
                    value = eliminationText,
                    label = "ELIMINATION NO.",
                    maxLength = 2,
                    modifier = Modifier.weight(1.15f),
                    enabled = enabled,
                    onValueChange = { text ->
                        eliminationText = text
                        if (text.isBlank()) onEliminationChange(null)
                        else text.toIntOrNull()?.takeIf { it in 1..48 }?.let(onEliminationChange)
                    }
                )
                StatNumberField(
                    value = killsText,
                    label = "KILLS",
                    maxLength = 3,
                    modifier = Modifier.weight(0.85f),
                    enabled = enabled,
                    onValueChange = { text ->
                        killsText = text
                        if (text.isBlank()) onKillsChange(null)
                        else text.toIntOrNull()?.takeIf { it in 0..MatchStatValidator.MAX_KILLS }?.let(onKillsChange)
                    }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Checkbox(
                    checked = slot.slot.booyah == true,
                    onCheckedChange = onBooyahChange,
                    enabled = enabled && elimination == 1 || enabled && slot.slot.booyah == true,
                    colors = CheckboxDefaults.colors(
                        checkedColor = ZfqColors.Red,
                        uncheckedColor = ZfqColors.Muted,
                        checkmarkColor = ZfqColors.Text
                    ),
                    modifier = Modifier.width(34.dp)
                )
                Text("BOOYAH", color = ZfqColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (elimination != 1 && slot.slot.booyah != true) {
                    Text("(elimination no. 1 only)", color = ZfqColors.Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                if (slot.slot.booyah != null) {
                    TextButton(onClick = onClearBooyah, enabled = enabled) {
                        Text("CLEAR", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(ZfqColors.Background).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ELIM ${if (elimination == null) "—" else eliminationPoints}  +  KILLS ${if (kills == null) "—" else killPoints}  +  BOOYAH $booyahPoints", color = ZfqColors.Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                AnimatedContent(
                    targetState = preview,
                    transitionSpec = {
                        (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 5 }) togetherWith
                            fadeOut(tween(100))
                    },
                    label = "automatic-points-preview"
                ) { points ->
                    Text(points?.toString() ?: "—", color = ZfqColors.Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun StatNumberField(
    value: String,
    label: String,
    maxLength: Int,
    modifier: Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter(Char::isDigit).take(maxLength)) },
        modifier = modifier,
        enabled = enabled,
        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = ZfqColors.Text),
        shape = RoundedCornerShape(9.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = ZfqColors.Text,
            unfocusedTextColor = ZfqColors.Text,
            disabledTextColor = ZfqColors.Muted,
            focusedBorderColor = ZfqColors.Red,
            unfocusedBorderColor = ZfqColors.Border,
            disabledBorderColor = ZfqColors.Border,
            focusedLabelColor = ZfqColors.Gold,
            unfocusedLabelColor = ZfqColors.Muted,
            cursorColor = ZfqColors.Red
        )
    )
}
