package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.settings.OptionalFeature
import com.zulfiqaresports.app.settings.OptionalFeatureFlags
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun FeatureManagementScreen(
    flags: OptionalFeatureFlags,
    onFeatureChanged: (OptionalFeature, Boolean) -> Unit,
    onRestoreDefaults: () -> Unit,
    onBack: () -> Unit
) {
    var pendingChange by remember { mutableStateOf<Pair<OptionalFeature, Boolean>?>(null) }
    var showResetConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Feature management", "Choose which optional tools stay available", onBack)
        SettingsInfoCard(
            "OPTIONAL MODULES",
            "Turn tools on or off to keep your workspace simple. Turning a module off hides its controls; it does not delete records, backups or installed app code.",
            accent = ZfqColors.Gold
        )

        FeatureToggleCard(
            title = "Server management",
            description = "Show or hide server export, connection and administration pages.",
            enabled = flags.serverManagementEnabled,
            icon = Icons.Outlined.Cloud,
            onToggle = { pendingChange = OptionalFeature.SERVER_MANAGEMENT to it }
        )
        FeatureToggleCard(
            title = "CSV import and export",
            description = "Show or hide BR Solo bulk-statistics CSV tools.",
            enabled = flags.csvToolsEnabled,
            icon = Icons.Outlined.FileOpen,
            onToggle = { pendingChange = OptionalFeature.CSV_TOOLS to it }
        )
        FeatureToggleCard(
            title = "Automatic backups",
            description = "Enable or disable scheduled encrypted snapshots. Manual portable backup remains available.",
            enabled = flags.automaticBackupsEnabled,
            icon = Icons.Outlined.Backup,
            onToggle = { pendingChange = OptionalFeature.AUTOMATIC_BACKUPS to it }
        )

        SettingsSectionLabel("Protected core features")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ALWAYS AVAILABLE", color = ZfqColors.Green, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Tournaments · Players · Team slots · Scoring · Results · Reports · Local database · Manual encrypted backup · Restore · Activity history",
                    color = ZfqColors.Text,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Text(
                    "These core functions cannot be disabled or removed from this page.",
                    color = ZfqColors.Muted,
                    fontSize = 11.sp
                )
            }
        }
        TextButton(onClick = { showResetConfirmation = true }, modifier = Modifier.fillMaxWidth()) {
            Text("RESTORE OPTIONAL DEFAULTS", color = ZfqColors.Gold, fontWeight = FontWeight.Bold)
        }
    }

    pendingChange?.let { (feature, enabled) ->
        AlertDialog(
            onDismissRequest = { pendingChange = null },
            containerColor = ZfqColors.Surface,
            title = { Text(if (enabled) "Enable this feature?" else "Disable this feature?", color = ZfqColors.Text) },
            text = {
                Text(
                    when (feature) {
                        OptionalFeature.SERVER_MANAGEMENT -> "Server controls will ${if (enabled) "return to" else "be hidden from"} the app menus. Disabling signs this device out; the server address remains saved."
                        OptionalFeature.CSV_TOOLS -> "CSV import and export controls in BR Solo bulk entry will ${if (enabled) "be shown" else "be hidden"}. Existing match data is unchanged."
                        OptionalFeature.AUTOMATIC_BACKUPS -> if (enabled) "Automatic backup controls will be available again. Re-enable the schedule from Backup & Restore when ready." else "Scheduled backup work will be cancelled. Existing automatic snapshots and portable backups will not be deleted."
                    },
                    color = ZfqColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { onFeatureChanged(feature, enabled); pendingChange = null }) {
                    Text(if (enabled) "ENABLE" else "DISABLE", color = ZfqColors.Gold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingChange = null }) { Text("CANCEL", color = ZfqColors.Muted) } }
        )
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            containerColor = ZfqColors.Surface,
            title = { Text("Restore optional defaults?", color = ZfqColors.Text) },
            text = { Text("All optional tools will be made available again. Core data and saved records will not change.", color = ZfqColors.Muted) },
            confirmButton = {
                TextButton(onClick = { onRestoreDefaults(); showResetConfirmation = false }) {
                    Text("RESTORE", color = ZfqColors.Gold)
                }
            },
            dismissButton = { TextButton(onClick = { showResetConfirmation = false }) { Text("CANCEL", color = ZfqColors.Muted) } }
        )
    }
}

@Composable
private fun FeatureToggleCard(
    title: String,
    description: String,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onToggle(!enabled) },
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = ZfqColors.Gold)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = ZfqColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(description, color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                Text(if (enabled) "ENABLED" else "DISABLED", color = if (enabled) ZfqColors.Green else ZfqColors.Subtle, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}
