package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.RecordListRow
import com.zulfiqaresports.app.ui.players.PlayerRegistryViewModel
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.components.BrandHeader
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.components.MainBottomBar
import com.zulfiqaresports.app.ui.components.SectionHeading
import com.zulfiqaresports.app.ui.components.SurfaceCard
import com.zulfiqaresports.app.ui.components.ZfqMetricCard
import com.zulfiqaresports.app.ui.components.ZfqPrimaryButton
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun HomeScreen(
    recordViewModel: RecordWorkflowViewModel,
    playerViewModel: PlayerRegistryViewModel,
    onNewRecord: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenRecord: (String) -> Unit,
    onOpenPlayers: () -> Unit,
    selectedTabName: String,
    onTabSelected: (String) -> Unit
) {
    val records by recordViewModel.records.collectAsState()
    val players by playerViewModel.players.collectAsState()

    Scaffold(
        containerColor = ZfqColors.Background,
        bottomBar = {
            MainBottomBar(
                selectedDestinationName = selectedTabName,
                onDestinationSelected = onTabSelected
            )
        }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { BrandHeader(onOpenSettings = onOpenSettings) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "TOURNAMENT MANAGEMENT",
                        color = ZfqColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.1.sp
                    )
                    Text(
                        "Your matches and players,\nin one organized place.",
                        color = ZfqColors.Text,
                        fontSize = 25.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Manage player records and match performance. Rankings are calculated from saved statistics.",
                        color = ZfqColors.Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ZfqColors.Red.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(ZfqColors.Red.copy(alpha = 0.16f), ZfqColors.Surface, ZfqColors.Surface)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("START HERE", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                            Spacer(Modifier.weight(1f))
                            Text("01 / MATCH", color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Text("Create a new match record", color = ZfqColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Choose BR, CS or another tournament format to generate its player slots.", color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 18.sp)
                        ZfqPrimaryButton(
                            text = "NEW MATCH",
                            onClick = onNewRecord,
                            leadingIcon = Icons.Outlined.Add,
                            trailingIcon = Icons.Outlined.ArrowForward
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShortcutCard(
                        title = "All matches",
                        subtitle = "Browse saved matches",
                        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = ZfqColors.Gold) },
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRecords
                    )
                    ShortcutCard(
                        title = "Player database",
                        subtitle = "Find a player profile",
                        icon = { Icon(Icons.Outlined.Groups, contentDescription = null, tint = ZfqColors.Gold) },
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPlayers
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading("OVERVIEW")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZfqMetricCard(records.size.toString(), "Saved matches", Modifier.weight(1f))
                        ZfqMetricCard(players.size.toString(), "Registered players", Modifier.weight(1f), accent = ZfqColors.Text)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading("RECENT MATCHES", "VIEW ALL", onOpenRecords)
                    if (records.isEmpty()) {
                        EmptyState(
                            symbol = "⌁",
                            title = "No matches yet",
                            message = "Create your first tournament and its selected format slots will appear here."
                        )
                    } else {
                        records.take(3).forEach { row ->
                            RecentRecordCard(row = row, onClick = { onOpenRecord(row.record.id) })
                        }
                    }
                }
            }

            item {
                Text(
                    "Performance data only • No live game connection",
                    color = ZfqColors.Subtle,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = modifier.border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            icon()
            Text(title, color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun RecentRecordCard(row: RecordListRow, onClick: () -> Unit) {
    val isWinnerMode = row.record.tournamentMode in setOf("CS", "LONE_WOLF")
    val isBrTeam = row.record.tournamentMode == "BR" && row.record.tournamentFormat in setOf("DUO", "SQUAD")
    val progressCount = if (isWinnerMode) row.filledCount else row.statsCompleteCount
    val progress = (progressCount / row.playerCapacity.toFloat()).coerceIn(0f, 1f)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().border(1.dp, ZfqColors.Border, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(row.record.recordName, color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(row.record.displayId, color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("${row.record.tournamentMode.replace('_', ' ')} · ${row.record.tournamentFormat}", color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    if (row.resultComplete) if (isWinnerMode) "WINNER SELECTED" else "COMPLETE" else "IN PROGRESS",
                    color = if (row.resultComplete) ZfqColors.Green else ZfqColors.Gold,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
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
            }
        }
    }
}
