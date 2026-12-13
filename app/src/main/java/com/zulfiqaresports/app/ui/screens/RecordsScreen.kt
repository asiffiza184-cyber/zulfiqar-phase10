package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import com.zulfiqaresports.app.data.local.RecordListRow
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.components.MainBottomBar
import com.zulfiqaresports.app.ui.components.ScreenTitleBar
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class RecordFilter { ALL, ACTIVE, FINALIZED, ARCHIVED, COMPLETE }

@Composable
fun RecordsScreen(
    viewModel: RecordWorkflowViewModel,
    onOpenRecord: (String) -> Unit,
    onOpenSettings: () -> Unit,
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onNewRecord: () -> Unit
) {
    val records by viewModel.records.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(RecordFilter.ALL) }

    val filtered = records.filter { row ->
        val matchesQuery = query.isBlank() || row.record.recordName.contains(query, ignoreCase = true) ||
            row.record.displayId.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            RecordFilter.ALL -> true
            RecordFilter.ACTIVE -> row.record.lifecycleStatus == "ACTIVE"
            RecordFilter.FINALIZED -> row.record.lifecycleStatus == "FINALIZED"
            RecordFilter.ARCHIVED -> row.record.lifecycleStatus == "ARCHIVED"
            RecordFilter.COMPLETE -> row.resultComplete
        }
        matchesQuery && matchesFilter
    }

    Scaffold(
        containerColor = ZfqColors.Background,
        bottomBar = { MainBottomBar(selectedTab, onTabSelected) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item { ScreenTitleBar("Matches", "Saved match records and their progress", onOpenSettings) }
            item {
                Button(
                    onClick = onNewRecord,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text("  CREATE NEW RECORD", fontWeight = FontWeight.Bold)
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(70) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search record name or ID", fontSize = 13.sp, color = ZfqColors.Subtle) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = ZfqColors.Muted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ZfqColors.Text,
                        unfocusedTextColor = ZfqColors.Text,
                        focusedBorderColor = ZfqColors.Red,
                        unfocusedBorderColor = ZfqColors.Border,
                        cursorColor = ZfqColors.Red,
                        focusedContainerColor = ZfqColors.Surface,
                        unfocusedContainerColor = ZfqColors.Surface
                    )
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${filtered.size} OF ${records.size} RECORDS", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(selected = filter == RecordFilter.ALL, onClick = { filter = RecordFilter.ALL }, label = { Text("All") })
                        FilterChip(selected = filter == RecordFilter.ACTIVE, onClick = { filter = RecordFilter.ACTIVE }, label = { Text("Active") })
                        FilterChip(selected = filter == RecordFilter.FINALIZED, onClick = { filter = RecordFilter.FINALIZED }, label = { Text("Locked") })
                        FilterChip(selected = filter == RecordFilter.ARCHIVED, onClick = { filter = RecordFilter.ARCHIVED }, label = { Text("Archived") })
                        FilterChip(selected = filter == RecordFilter.COMPLETE, onClick = { filter = RecordFilter.COMPLETE }, label = { Text("Ready") })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        symbol = "▤",
                        title = if (records.isEmpty()) "No saved matches" else "No matching records",
                        message = if (records.isEmpty()) "Create a tournament and choose its mode and format to generate the correct player slots." else "Search terms ya selected filter ko change karke dobara dekhein."
                    )
                }
            } else {
                items(filtered, key = { it.record.id }) { row ->
                    RecordCard(row = row, onClick = { onOpenRecord(row.record.id) })
                }
            }
        }
    }
}

@Composable
private fun RecordCard(row: RecordListRow, onClick: () -> Unit) {
    val date = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(row.record.createdAt))
    val isWinnerMode = row.record.tournamentMode in setOf("CS", "LONE_WOLF")
    val isBrTeam = row.record.tournamentMode == "BR" && row.record.tournamentFormat in setOf("DUO", "SQUAD")
    val progressCount = if (isWinnerMode) row.filledCount else row.statsCompleteCount
    val progress = (progressCount / row.playerCapacity.toFloat()).coerceIn(0f, 1f)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = RoundedCornerShape(17.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(row.record.recordName, color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(row.record.displayId, color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${row.record.tournamentMode.replace('_', ' ')} · ${row.record.tournamentFormat}",
                        color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    when (row.record.lifecycleStatus) {
                        "FINALIZED" -> "LOCKED"
                        "ARCHIVED" -> "ARCHIVED"
                        else -> if (row.resultComplete) if (isWinnerMode) "WINNER SELECTED" else "STATS ENTERED" else "IN PROGRESS"
                    },
                    color = when (row.record.lifecycleStatus) {
                        "FINALIZED" -> ZfqColors.Green
                        "ARCHIVED" -> ZfqColors.Red
                        else -> if (row.resultComplete) ZfqColors.Green else ZfqColors.Gold
                    }, fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Open record", tint = ZfqColors.Gold)
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = if (row.resultComplete) ZfqColors.Green else ZfqColors.Red,
                trackColor = ZfqColors.SurfaceRaised
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${row.filledCount}/${row.playerCapacity} players", color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (isWinnerMode) "  ·  ${if (row.resultComplete) "Winner selected" else "Winner pending"}"
                    else if (isBrTeam) "  ·  ${row.statsCompleteCount}/${row.playerCapacity} kills entered"
                    else "  ·  ${row.statsCompleteCount}/${row.playerCapacity} stats",
                    color = ZfqColors.Muted, fontSize = 12.sp
                )
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(date, color = ZfqColors.Subtle, fontSize = 11.sp)
            }
        }
    }
}
