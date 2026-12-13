package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun LocalStorageScreen(
    playerCount: Int,
    recordCount: Int,
    automaticBackupCount: Int,
    schemaVersion: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Local database", "Your ZFQ data stored on this device", onBack)
        SettingsInfoCard(
            "OFFLINE STORAGE ACTIVE",
            "The app reads and writes local data using Room + SQLite. Records remain available without mobile data or Wi-Fi.",
            accent = ZfqColors.Green,
            leadingIcon = Icons.Outlined.Storage
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StorageMetricCard("$playerCount", "Registered players", Modifier.weight(1f))
            StorageMetricCard("$recordCount", "Saved records", Modifier.weight(1f))
        }
        SettingsSectionLabel("Database details")
        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = ZfqColors.Surface),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsValueRow("Database engine", "Room + SQLite")
                SettingsValueRow("Database file", "zfq_local_database.db")
                SettingsValueRow("Schema version", schemaVersion.toString())
                SettingsValueRow("Storage scope", "App-private")
                SettingsValueRow("Internet required", "No", ZfqColors.Green)
            }
        }
        SettingsSectionLabel("Backup status")
        SettingsInfoCard(
            "AUTOMATIC BACKUPS",
            "$automaticBackupCount of 7 retained encrypted snapshots are currently present in this installation. Open Backup & Restore to inspect the last run, change the schedule, or create a fresh backup.",
            accent = ZfqColors.Green,
            leadingIcon = Icons.Outlined.Lock
        )
        SettingsInfoCard(
            "IMPORTANT DATA LIMITATION",
            "The live SQLite database is stored in Android's private app sandbox, but it is not SQLCipher-encrypted at rest in this release. Uninstalling the app or clearing app data can remove local records and installation-bound automatic backups. Keep a portable encrypted backup outside this device. Use the Android document picker to save or restore that file.",
            accent = ZfqColors.Red
        )
    }
}

@androidx.compose.runtime.Composable
private fun StorageMetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    androidx.compose.material3.Card(
        modifier = modifier,
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(17.dp)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.material3.Text(value, color = ZfqColors.Gold, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            androidx.compose.material3.Text(label, color = ZfqColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
