package com.zulfiqaresports.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvCodec
import com.zulfiqaresports.app.data.csv.MatchStatisticsCsvRow
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.RecordLifecycle
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.theme.ZfqColors

private data class BulkDraft(val slotNumber: Int, val playerId: String?, val playerName: String, val uid: String,
    val kills: String, val elimination: String, val booyah: Boolean?)

@Composable
fun BulkStatisticsScreen(record: RecordEntity?, slots: List<RecordSlotRow>, message: String?, onBack: () -> Unit,
    onSave: (List<MatchStatisticsCsvRow>) -> Unit, onImportCsv: () -> Unit, onExportCsv: (String, String) -> Unit, csvToolsEnabled: Boolean = true) {
    val recordId = record?.id
    val initial = remember(recordId, slots) { slots.sortedBy { it.slot.slotNumber }.map { row ->
        BulkDraft(row.slot.slotNumber, row.slot.playerId, row.playerName.orEmpty(), row.freeFireUid.orEmpty(),
            row.slot.kills?.toString().orEmpty(), row.slot.eliminationNumber?.toString().orEmpty(), row.slot.booyah)
    } }
    var drafts by remember(recordId, slots) { mutableStateOf(initial) }
    var validationMessage by remember(recordId) { mutableStateOf<String?>(null) }
    val locked = record == null || record.lifecycleStatus != RecordLifecycle.ACTIVE || record.scoringVersion != 2
    val assigned = drafts.count { it.playerId != null }
    fun update(slot: Int, transform: (BulkDraft) -> BulkDraft) { drafts = drafts.map { if (it.slotNumber == slot) transform(it) else it }; validationMessage = null }
    fun toRows(): List<MatchStatisticsCsvRow>? {
        val invalid = drafts.firstOrNull { row -> row.playerId != null &&
            ((row.kills.isNotBlank() && (row.kills.toIntOrNull()?.let { it !in 0..999 } != false)) ||
             (row.elimination.isNotBlank() && (row.elimination.toIntOrNull()?.let { it !in 1..48 } != false)) ||
             (row.booyah == true && row.elimination.toIntOrNull() != 1)) }
        if (invalid != null) { validationMessage = "Slot ${invalid.slotNumber}: kills 0–999, elimination 1–48; Booyah sirf number 1."; return null }
        val rows = drafts.filter { it.playerId != null }.map { row -> MatchStatisticsCsvRow(row.slotNumber, row.playerName, row.uid,
            row.kills.toIntOrNull(), row.elimination.toIntOrNull(), row.booyah) }
        val eliminations = rows.mapNotNull { it.eliminationNumber }
        if (eliminations.size != eliminations.toSet().size) { validationMessage = "Har player ka elimination number unique hona chahiye."; return null }
        if (rows.count { it.booyah == true } > 1) { validationMessage = "Ek match mein sirf ek Booyah winner ho sakta hai."; return null }
        return rows
    }

    Column(Modifier.fillMaxSize().background(ZfqColors.Background).padding(horizontal = 13.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text) }
            Column(Modifier.weight(1f)) { Text("BULK MATCH ENTRY", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold); Text(record?.displayId ?: "No record selected", color = ZfqColors.Muted, fontSize = 11.sp) }
            StatusPill(if (locked) "READ ONLY" else "OFFLINE")
        }
        Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface), shape = RoundedCornerShape(15.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(record?.recordName ?: "Record", color = ZfqColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("$assigned assigned players · ${drafts.size}/48 slots", color = ZfqColors.Muted, fontSize = 11.sp)
                Text(if (locked) "Yeh historical ya locked record hai; data read-only hai." else "Kills aur elimination number enter karein. Points aur ranking automatically calculate honge.", color = if (locked) ZfqColors.Gold else ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        if (csvToolsEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                OutlinedButton(onClick = onImportCsv, enabled = !locked && assigned > 0) { Text("IMPORT CSV") }
                OutlinedButton(enabled = record != null && assigned > 0, onClick = { val rows = toRows() ?: return@OutlinedButton; onExportCsv(MatchStatisticsCsvCodec.encodeRows(rows), "${record?.displayId ?: "zfq-record"}-match-results.csv") }) { Text("EXPORT CSV") }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("PLAYER", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f)); Text("KILLS · ELIMINATION", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(drafts, key = { it.slotNumber }) { row ->
                Card(modifier = Modifier.animateContentSize(), colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface), shape = RoundedCornerShape(13.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(row.slotNumber.toString().padStart(2, '0'), color = ZfqColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Column(Modifier.weight(1f).padding(start = 9.dp)) { Text(if (row.playerId == null) "Empty slot" else row.playerName, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (row.uid.isBlank()) "No player assigned" else "UID: ${row.uid}", color = ZfqColors.Subtle, fontSize = 11.sp) }
                            TextButton(enabled = !locked && row.playerId != null && row.elimination.toIntOrNull() == 1, onClick = { update(row.slotNumber) { it.copy(booyah = it.booyah != true) } }) {
                                Text("BOOYAH ${if (row.booyah == true) "YES" else "—"}", color = if (row.booyah == true) ZfqColors.Gold else ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            BulkNumberField("KILLS", row.kills, 3, !locked && row.playerId != null, Modifier.weight(1f)) { v -> update(row.slotNumber) { it.copy(kills = v) } }
                            BulkNumberField("ELIMINATION 1–48", row.elimination, 2, !locked && row.playerId != null, Modifier.weight(1.3f)) { v -> update(row.slotNumber) { it.copy(elimination = v, booyah = if (v.toIntOrNull() == 1) it.booyah else false) } }
                        }
                    }
                }
            }
        }
        validationMessage?.let { Text(it, color = ZfqColors.Red, fontSize = 11.sp) }
        message?.let { Text(it, color = ZfqColors.Gold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Button(onClick = { toRows()?.let(onSave) }, enabled = !locked && assigned > 0, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)) { Text("SAVE ALL RESULTS", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun BulkNumberField(label: String, value: String, maxLength: Int, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = { onChange(it.filter(Char::isDigit).take(maxLength)) }, modifier = modifier,
        enabled = enabled, label = { Text(label, fontSize = 11.sp, maxLines = 1) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = ZfqColors.Text), shape = RoundedCornerShape(9.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = ZfqColors.Text, unfocusedTextColor = ZfqColors.Text,
            focusedBorderColor = ZfqColors.Red, unfocusedBorderColor = ZfqColors.Border, disabledTextColor = ZfqColors.Muted, disabledBorderColor = ZfqColors.Border))
}
