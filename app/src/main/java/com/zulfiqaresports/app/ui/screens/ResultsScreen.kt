package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.zulfiqaresports.app.data.local.LifetimePlayerStatsRow
import com.zulfiqaresports.app.data.local.RecordListRow
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.components.MainBottomBar
import com.zulfiqaresports.app.ui.components.ScreenTitleBar
import com.zulfiqaresports.app.ui.components.StatusPill
import com.zulfiqaresports.app.ui.components.SurfaceCard
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun ResultsScreen(
    viewModel: RecordWorkflowViewModel,
    onOpenRanking: (String) -> Unit,
    onOpenSettings: () -> Unit,
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val records by viewModel.records.collectAsState()
    val lifetime by viewModel.lifetimeLeaderboard.collectAsState()
    var leaderboardQuery by rememberSaveable { mutableStateOf("") }
    val digitQuery = leaderboardQuery.filter(Char::isDigit)
    val filteredLifetime = lifetime.withIndex().filter { indexed ->
        val row = indexed.value
        leaderboardQuery.isBlank() || row.playerName.contains(leaderboardQuery, ignoreCase = true) ||
            (digitQuery.isNotEmpty() && row.freeFireUid.contains(digitQuery))
    }

    Scaffold(
        containerColor = ZfqColors.Background,
        bottomBar = { MainBottomBar(selectedTab, onTabSelected) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item { ScreenTitleBar("Results & Rankings", "Record scores and lifetime player totals", onOpenSettings) }
            item { StatusPill("AUTOMATIC PERFORMANCE SCORING") }
            item {
                Text("RECORD RANKINGS", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            if (records.isEmpty()) {
                item {
                    EmptyState(
                        symbol = "♜",
                        title = "No records available",
                        message = "Create a record and enter player statistics. Its calculated ranking will appear here."
                    )
                }
            } else {
                items(records, key = { "ranking-${it.record.id}" }) { row ->
                    RankingRecordCard(row, onClick = { onOpenRanking(row.record.id) })
                }
            }
            item {
                Column(modifier = Modifier.padding(top = 9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("BR SOLO LIFETIME PLAYER LEADERBOARD", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Text("BR Solo player points; CS and team formats use their own results", color = ZfqColors.Muted, fontSize = 11.sp)
                }
            }
            item {
                OutlinedTextField(
                    value = leaderboardQuery,
                    onValueChange = { leaderboardQuery = it.take(70) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search player name or UID", fontSize = 13.sp, color = ZfqColors.Subtle) },
                    leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.Search, contentDescription = null, tint = ZfqColors.Muted) },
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
            if (lifetime.isEmpty()) {
                item {
                    SurfaceCard {
                        Text("No lifetime statistics yet", color = ZfqColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("BR Solo player totals build from saved Solo records. CS match outcomes and BR team placements are shown in their tournament results.", color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            } else if (filteredLifetime.isEmpty()) {
                item { EmptyState("◎", "No matching player", "Name ya UID ke kuch aur digits se search karein.") }
            } else {
                items(filteredLifetime, key = { "life-${it.value.playerId}" }) { indexed ->
                    LifetimePlayerCard(rank = indexed.index + 1, row = indexed.value)
                }
            }
        }
    }
}

@Composable
private fun RankingRecordCard(row: RecordListRow, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(row.record.recordName, color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(row.record.displayId, color = ZfqColors.Gold, fontSize = 11.sp)
                Text("${row.record.tournamentMode.replace('_', ' ')} · ${row.record.tournamentFormat}", color = ZfqColors.Subtle, fontSize = 11.sp)
                Text(
                    if (row.record.tournamentMode in setOf("CS", "LONE_WOLF")) "${row.filledCount}/${row.playerCapacity} players · ${if (row.resultComplete) "Winner selected" else "Winner pending"}"
                    else "${row.filledCount}/${row.playerCapacity} players · ${row.statsCompleteCount}/${row.playerCapacity} complete",
                    color = ZfqColors.Muted, fontSize = 11.sp
                )
            }
            Text("VIEW  ›", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LifetimePlayerCard(rank: Int, row: LifetimePlayerStatsRow) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#$rank", color = if (rank == 1) ZfqColors.Gold else ZfqColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Column(modifier = Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(row.playerName, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("UID: ${row.freeFireUid}", color = ZfqColors.Muted, fontSize = 11.sp)
                Text("${row.recordCount} records · ${row.completedRecordCount} complete", color = ZfqColors.Subtle, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${row.totalPoints} PTS", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("${row.totalKills} KILLS", color = ZfqColors.Text, fontSize = 11.sp)
                Text("${row.totalBooyah} BOOYAH", color = ZfqColors.Muted, fontSize = 11.sp)
            }
        }
    }
}

