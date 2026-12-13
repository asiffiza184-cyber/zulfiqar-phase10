package com.zulfiqaresports.app.security.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.screens.SettingsInfoCard
import com.zulfiqaresports.app.ui.screens.SettingsPageHeader
import com.zulfiqaresports.app.ui.screens.SettingsSectionLabel
import com.zulfiqaresports.app.ui.screens.SettingsValueRow
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun RestoreConfirmScreen(
    backup: DecodedBackup,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    isApplying: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Confirm restore", "Check this backup before replacing local data", onCancel)
        SettingsInfoCard(
            "RESTORE WILL REPLACE LOCAL DATA",
            "Players, records, match statistics, scoring rules and local activity history will be replaced by the contents of this backup. Do not continue unless this is the file you intend to restore.",
            accent = ZfqColors.Red
        )
        SettingsSectionLabel("Backup details")
        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = ZfqColors.Surface),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsValueRow("Created", backup.exportedAtUtc)
                SettingsValueRow("App version", backup.appVersion)
                SettingsValueRow("Database schema", backup.schemaVersion.toString())
                SettingsValueRow("Backup entries", backup.entries.size.toString())
            }
        }
        SettingsInfoCard(
            "SAFETY CHECK",
            "The backup has passed file decryption and data validation. A verified safety snapshot of the current database is created immediately before restore. The database replacement runs in a transaction; a failed transaction is rolled back.",
            accent = ZfqColors.Green
        )
        Button(
            onClick = onConfirm,
            enabled = !isApplying,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
        ) { Text(if (isApplying) "RESTORING DATABASE…" else "CONFIRM & RESTORE DATABASE", fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = onCancel, enabled = !isApplying, modifier = Modifier.fillMaxWidth()) {
            Text("CANCEL — KEEP CURRENT DATA", color = ZfqColors.Gold, fontWeight = FontWeight.Bold)
        }
        Text(
            "Legacy synchronization metadata may remain in the backup for a possible future server edition. This offline app does not send or receive it.",
            color = ZfqColors.Subtle,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}
