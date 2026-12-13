package com.zulfiqaresports.app.security.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.security.backup.auto.AutomaticBackupStatus
import com.zulfiqaresports.app.ui.screens.SettingsInfoCard
import com.zulfiqaresports.app.ui.screens.SettingsPageHeader
import com.zulfiqaresports.app.ui.screens.SettingsSectionLabel
import com.zulfiqaresports.app.ui.theme.ZfqColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** File selection and restore confirmation remain owned by the host Activity. */
@Composable
fun BackupScreen(
    canCreateBackup: Boolean,
    canRestoreBackup: Boolean,
    automaticStatus: AutomaticBackupStatus,
    onBack: () -> Unit,
    onCreateBackup: (CharArray) -> Unit,
    onRestoreBackup: (CharArray) -> Unit,
    onAutomaticBackupEnabledChange: (Boolean, Int) -> Unit,
    onRunAutomaticBackupNow: () -> Unit,
    onRestoreLatestAutomaticBackup: () -> Unit,
    onRefreshAutomaticBackupStatus: () -> Unit,
    modifier: Modifier = Modifier,
    automaticBackupToolsEnabled: Boolean = true
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var selectedInterval by remember(automaticStatus.intervalHours) { mutableStateOf(automaticStatus.intervalHours) }
    val passphraseValid = password.length >= 12
    val statusColor = when (automaticStatus.lastResult.uppercase(Locale.ROOT)) {
        "SUCCESS" -> ZfqColors.Green
        "FAILED" -> ZfqColors.Red
        "QUEUED" -> ZfqColors.Gold
        else -> ZfqColors.Muted
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Backup & restore", "Protect your local player and record data", onBack)
        SettingsInfoCard(
            "TWO BACKUP TYPES",
            "Automatic snapshots are protected by this installation's Android Keystore and are removed when the app is uninstalled or app data is cleared. Portable backups use your own passphrase and can be moved to another device.",
            accent = ZfqColors.Green
        )

        if (automaticBackupToolsEnabled) {
            SettingsSectionLabel("Automatic local backup", "Kept inside this app installation. Last seven verified snapshots are retained.")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(17.dp),
                colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
            ) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("SCHEDULE", color = ZfqColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (automaticStatus.enabled) "ENABLED" else "DISABLED",
                        color = if (automaticStatus.enabled) ZfqColors.Green else ZfqColors.Subtle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    if (automaticStatus.enabled) "${automaticStatus.frequencyLabel} encrypted snapshots"
                    else "Automatic backup is turned off",
                    color = ZfqColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedInterval == 24, onClick = { selectedInterval = 24 }, label = { Text("Daily") })
                    FilterChip(selected = selectedInterval == 168, onClick = { selectedInterval = 168 }, label = { Text("Weekly") })
                }
                Button(
                    onClick = { onAutomaticBackupEnabledChange(true, selectedInterval) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
                ) { Text(if (automaticStatus.enabled) "SAVE BACKUP SCHEDULE" else "ENABLE AUTOMATIC BACKUP", fontWeight = FontWeight.Bold) }
                if (automaticStatus.enabled) {
                    OutlinedButton(onClick = { onAutomaticBackupEnabledChange(false, selectedInterval) }, modifier = Modifier.fillMaxWidth()) {
                        Text("DISABLE AUTOMATIC BACKUP", color = ZfqColors.Red, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(onClick = onRunAutomaticBackupNow, enabled = canCreateBackup, modifier = Modifier.fillMaxWidth()) {
                    Text("RUN BACKUP NOW", color = ZfqColors.Gold, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onRestoreLatestAutomaticBackup,
                    enabled = canRestoreBackup && automaticStatus.backupCount > 0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("VERIFY & RESTORE LATEST", color = ZfqColors.Gold, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onRefreshAutomaticBackupStatus, modifier = Modifier.fillMaxWidth()) {
                    Text("REFRESH STATUS", color = ZfqColors.Muted)
                }
                androidx.compose.material3.HorizontalDivider(color = ZfqColors.Border)
                BackupDetailRow("Saved snapshots", "${automaticStatus.backupCount} / 7")
                BackupDetailRow("Last run", automaticStatus.lastRunEpochMillis?.let(::formatBackupTime) ?: "Never")
                BackupDetailRow("Result", automaticStatus.lastResult, statusColor)
                automaticStatus.lastErrorCode?.let { BackupDetailRow("Error code", it, ZfqColors.Red) }
                automaticStatus.latestFileName?.let { BackupDetailRow("Latest file", it) }
                if (automaticStatus.latestFileBytes > 0L) BackupDetailRow("Latest size", formatBackupBytes(automaticStatus.latestFileBytes))
            }
        }
            SettingsInfoCard(
                "SCHEDULE TIMING",
                "Android may defer daily or weekly work to save battery. Use Run Backup Now when you need an immediate snapshot.",
                accent = ZfqColors.Gold
            )
        } else {
            SettingsInfoCard(
                "AUTOMATIC BACKUPS DISABLED",
                "Scheduled snapshots are disabled in Feature Management. Existing snapshots are preserved. Portable encrypted backup and restore remain available.",
                accent = ZfqColors.Gold
            )
        }

        SettingsSectionLabel("PORTABLE ENCRYPTED BACKUP", "For reinstall, transfer or recovery on another device.")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)
        ) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("BACKUP PASSPHRASE", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                Text("Use at least 12 characters. The app cannot recover a forgotten passphrase.", color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; confirmation = "" },
                    label = { Text("Passphrase (12+ characters)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = backupFieldColors()
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirm passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = backupFieldColors()
                )
                if (confirmation.isNotEmpty() && password != confirmation) {
                    Text("Passphrases do not match.", color = ZfqColors.Red, fontSize = 12.sp)
                }
                Button(
                    enabled = canCreateBackup && passphraseValid && password == confirmation,
                    onClick = {
                        val chars = password.toCharArray()
                        password = ""
                        confirmation = ""
                        onCreateBackup(chars)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
                ) { Text("CREATE PORTABLE BACKUP", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    enabled = canRestoreBackup && passphraseValid,
                    onClick = {
                        val chars = password.toCharArray()
                        password = ""
                        confirmation = ""
                        onRestoreBackup(chars)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("SELECT BACKUP TO RESTORE", color = ZfqColors.Gold, fontWeight = FontWeight.Bold) }
            }
        }
        SettingsInfoCard(
            "RESTORE SAFETY",
            "The selected file is decrypted and validated before any database change. A safety snapshot is created before the current Room database is replaced. Keep portable backup files and passphrases separately from the phone.",
            accent = ZfqColors.Green
        )
        SettingsInfoCard(
            "DATABASE ENCRYPTION STATUS",
            "Backup files are encrypted. The live Room/SQLite database itself is not SQLCipher-encrypted at rest in this release and remains in Android app-private storage.",
            accent = ZfqColors.Red
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BackupDetailRow(label: String, value: String, color: androidx.compose.ui.graphics.Color = ZfqColors.Text) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ZfqColors.Muted, fontSize = 12.sp)
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
    }
}

@Composable
private fun backupFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = ZfqColors.Text,
    unfocusedTextColor = ZfqColors.Text,
    focusedBorderColor = ZfqColors.Red,
    unfocusedBorderColor = ZfqColors.Border,
    focusedLabelColor = ZfqColors.Gold,
    cursorColor = ZfqColors.Red,
    focusedContainerColor = ZfqColors.Background,
    unfocusedContainerColor = ZfqColors.Background
)

private fun formatBackupTime(epochMillis: Long): String =
    SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(epochMillis))

private fun formatBackupBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.2f MB".format(Locale.US, bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(Locale.US, bytes / 1024.0)
    else -> "$bytes bytes"
}
