package com.zulfiqaresports.app.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.local.LifetimePlayerStatsRow
import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.PlayerRecordHistoryRow
import com.zulfiqaresports.app.ui.components.EmptyState
import com.zulfiqaresports.app.ui.components.SurfaceCard
import com.zulfiqaresports.app.ui.theme.ZfqColors
import java.text.DateFormat
import java.util.Date

@Composable
fun PlayerProfileScreen(
    player: PlayerEntity?,
    lifetimeStats: LifetimePlayerStatsRow?,
    history: List<PlayerRecordHistoryRow>,
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit
) {
    var revealPhone by rememberSaveable(player?.id) { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back to players", tint = ZfqColors.Text)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("PLAYER PROFILE", color = ZfqColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Identity and performance history", color = ZfqColors.Muted, fontSize = 12.sp)
            }
        }

        if (player == null) {
            EmptyState("◎", "Loading player profile", "Local player details and record history are being loaded.", Modifier.padding(18.dp))
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, ZfqColors.Red.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                    colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(
                                modifier = Modifier.size(58.dp).clip(CircleShape).background(ZfqColors.SurfaceRaised),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = ZfqColors.Gold, modifier = Modifier.size(30.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(player.playerName, color = ZfqColors.Text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("FREE FIRE UID  ${player.freeFireUid}", color = ZfqColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        androidx.compose.material3.HorizontalDivider(color = ZfqColors.Border)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("PRIVATE MOBILE NUMBER", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (revealPhone) player.phoneNumber else maskPhone(player.phoneNumber),
                                    color = ZfqColors.Text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { copyPrivatePhone(context, player.phoneNumber) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy private phone number", tint = ZfqColors.Gold)
                                }
                                IconButton(onClick = { revealPhone = !revealPhone }) {
                                    Icon(
                                        if (revealPhone) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (revealPhone) "Hide phone number" else "Reveal phone number",
                                        tint = ZfqColors.Gold
                                    )
                                }
                            }
                            Text("Registered ${DateFormat.getDateInstance().format(Date(player.createdAt))}", color = ZfqColors.Subtle, fontSize = 11.sp)
                            if (player.isArchived) {
                                Text("ARCHIVED PLAYER", color = ZfqColors.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Text("LIFETIME PERFORMANCE", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                if (lifetimeStats == null) {
                    SurfaceCard {
                        Text("No match statistics yet", color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Is player ke totals record statistics enter hone ke baad yahan show honge.", color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ProfileMetric(lifetimeStats.totalPoints.toString(), "TOTAL POINTS", Modifier.weight(1f))
                            ProfileMetric(lifetimeStats.totalKills.toString(), "TOTAL KILLS", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ProfileMetric(lifetimeStats.totalEliminationPoints.toString(), "ELIMINATION POINTS", Modifier.weight(1f))
                            ProfileMetric(lifetimeStats.totalBooyah.toString(), "BOOYAH WINS", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ProfileMetric("${lifetimeStats.completedRecordCount}/${lifetimeStats.recordCount}", "COMPLETED RECORDS", Modifier.weight(1f))
                            ProfileMetric(history.mapNotNull { it.kills }.maxOrNull()?.toString() ?: "—", "BEST KILLS", Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("RECORD HISTORY", color = ZfqColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${history.size} RECORDS", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (history.isEmpty()) {
                item {
                    EmptyState("▤", "No record history", "Jab is player ko kisi record mein add kiya jayega aur match statistics enter hongi, history yahan show hogi.")
                }
            } else {
                items(history, key = { "${it.recordId}-${it.slotNumber}" }) { item ->
                    Card(
                        onClick = { onOpenRecord(item.recordId) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.recordName, color = ZfqColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.displayId} · Slot ${item.slotNumber}", color = ZfqColors.Muted, fontSize = 11.sp)
                                    val historicalIdentity = listOfNotNull(item.playerNameAtRecord, item.freeFireUidAtRecord).joinToString(" · ")
                                    if (historicalIdentity.isNotBlank()) {
                                        Text("Recorded as: $historicalIdentity", color = ZfqColors.Subtle, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Text(DateFormat.getDateInstance().format(Date(item.createdAt)), color = ZfqColors.Subtle, fontSize = 11.sp)
                            }
                            androidx.compose.material3.HorizontalDivider(color = ZfqColors.Border)
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                HistoryMetric("ELIMINATION", item.eliminationNumber?.toString() ?: "—")
                                HistoryMetric("KILLS", item.kills?.toString() ?: "—")
                                HistoryMetric("POINTS", if (item.eliminationNumber != null && item.kills != null) {
                                    (49 - item.eliminationNumber + item.kills + if (item.booyah == true) 2 else 0).toString()
                                } else "—")
                                HistoryMetric("BOOYAH", if (item.booyah == true) "YES" else if (item.booyah == false) "NO" else "—")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Text(value, color = ZfqColors.Text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HistoryMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun copyPrivatePhone(context: Context, phone: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText("Private mobile number", phone)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Private mobile number copied", Toast.LENGTH_SHORT).show()
}

private fun maskPhone(phone: String): String {
    if (phone.length <= 4) return "•".repeat(phone.length)
    return phone.take(2) + "•".repeat((phone.length - 4).coerceAtLeast(4)) + phone.takeLast(2)
}

