package com.zulfiqaresports.app.security.audit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.ZulfiqarDatabase
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.screens.SettingsInfoCard
import com.zulfiqaresports.app.ui.screens.SettingsPageHeader
import com.zulfiqaresports.app.ui.theme.ZfqColors
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActivityFilter(val label: String) {
    ALL("All"), RECORDS("Records"), PLAYERS("Players"), BACKUP("Backup"), EXPORTS("Exports")
}

@Composable
fun LocalActivityScreen(
    database: ZulfiqarDatabase,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events by database.adminAuditLogDao().observeLatest(300).collectAsState(initial = emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ActivityFilter.ALL.name) }
    val selectedFilter = ActivityFilter.valueOf(filter)
    val filtered = events.filter { event ->
        val categoryMatch = when (selectedFilter) {
            ActivityFilter.ALL -> true
            ActivityFilter.RECORDS -> event.targetType == "record" || event.action.contains("record", true)
            ActivityFilter.PLAYERS -> event.targetType == "player" || event.action.contains("player", true)
            ActivityFilter.BACKUP -> event.action.contains("backup", true) || event.action.contains("restore", true)
            ActivityFilter.EXPORTS -> event.action.contains("export", true)
        }
        val queryMatch = query.isBlank() || listOfNotNull(event.action, event.actorId, event.actorRole, event.targetId, event.targetType)
            .any { it.contains(query.trim(), ignoreCase = true) }
        categoryMatch && queryMatch
    }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsPageHeader("Activity history", "Recent actions recorded on this device", onBack)
        SettingsInfoCard(
            "LOCAL AUDIT LOG",
            "The log helps review important player, record, export and backup actions. Phone numbers, passwords, passphrases and tokens must not be recorded here.",
            accent = ZfqColors.Green
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(70) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search action, player or record ID", color = ZfqColors.Subtle) },
            shape = RoundedCornerShape(13.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ZfqColors.Text,
                unfocusedTextColor = ZfqColors.Text,
                focusedBorderColor = ZfqColors.Red,
                unfocusedBorderColor = ZfqColors.Border,
                focusedContainerColor = ZfqColors.Surface,
                unfocusedContainerColor = ZfqColors.Surface,
                cursorColor = ZfqColors.Red
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActivityFilter.entries.forEach { item ->
                FilterChip(
                    selected = selectedFilter == item,
                    onClick = { filter = item.name },
                    label = { Text(item.label, fontSize = 11.sp) }
                )
            }
        }
        Text("${filtered.size} EVENTS SHOWN", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        if (filtered.isEmpty()) {
            EmptyState("◎", "No activity found", if (events.isEmpty()) "Actions will appear here as you work with players, records, results and backups." else "Change the search text or activity filter.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(filtered, key = { it.eventId }) { event ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(prettyAction(event.action), color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${event.actorId} · ${event.actorRole.replace('_', ' ')}", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatLocalAuditTime(event.createdAtEpochMillis), color = ZfqColors.Muted, fontSize = 11.sp)
                            if (event.targetType != null) {
                                Text(
                                    listOfNotNull(event.targetType.replaceFirstChar { it.uppercase() }, event.targetId).joinToString(" · "),
                                    color = ZfqColors.Muted,
                                    fontSize = 11.sp
                                )
                            }
                            safeMetadataSummary(event.safeMetadataJson)?.let {
                                Text(it, color = ZfqColors.Subtle, fontSize = 11.sp, lineHeight = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun prettyAction(action: String): String = action
    .replace('.', ' ')
    .replace('_', ' ')
    .split(' ')
    .filter(String::isNotBlank)
    .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }

private fun safeMetadataSummary(json: String): String? = runCatching {
    val objectValue = JSONObject(json)
    val labels = objectValue.keys().asSequence().take(5).mapNotNull { key ->
        val value = objectValue.opt(key) ?: return@mapNotNull null
        if (value == JSONObject.NULL) null else "${key.replace('_', ' ')}: $value"
    }.toList()
    labels.takeIf { it.isNotEmpty() }?.joinToString(" · ")?.take(180)
}.getOrNull()

private fun formatLocalAuditTime(epochMillis: Long): String =
    SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(epochMillis))
