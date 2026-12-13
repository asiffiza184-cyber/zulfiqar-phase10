package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun PrivacySecurityScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Privacy & security", "What stays on this device and how it is protected", onBack)
        SettingsInfoCard(
            "OFFLINE MODE",
            "The app stores and edits records locally first. The companion server source ZIP is bundled in the app and can be exported from Settings → Server Management. A server can be tested and signed into only from that section. This phase does not upload player or match records; data synchronization will be enabled only after its separate integration and testing phase.",
            accent = ZfqColors.Green,
            leadingIcon = Icons.Outlined.CheckCircle
        )
        SettingsSectionLabel("Data storage")
        SettingsInfoCard(
            "LOCAL DATABASE",
            "Player profiles, records, match statistics and scoring rules are stored in the app-private Room + SQLite database. Other ordinary apps cannot normally read this private app data.",
            leadingIcon = Icons.Outlined.Storage
        )
        SettingsInfoCard(
            "LIVE DATABASE ENCRYPTION",
            "The live SQLite database is not SQLCipher-encrypted at rest in this release. App-private storage is a protection boundary, but it is not the same as database encryption. Do not treat it as protection against a rooted or compromised device.",
            accent = ZfqColors.Red,
            leadingIcon = Icons.Outlined.Info
        )
        SettingsSectionLabel("Personal server session")
        SettingsInfoCard(
            "ONE-TIME SIGN-IN · NO APP LOCK",
            "Signing in from Server Management stores access and refresh tokens encrypted with Android Keystore. The short access token is renewed silently while the server session remains valid. The app does not ask for a password, PIN or fingerprint when it launches.",
            accent = ZfqColors.Green,
            leadingIcon = Icons.Outlined.Security
        )
        SettingsSectionLabel("Private information")
        SettingsInfoCard(
            "PHONE NUMBERS",
            "Phone numbers are masked in player cards and omitted from public PNG/PDF results. The full number is only available through the player profile's reveal/copy controls.",
            leadingIcon = Icons.Outlined.Lock
        )
        SettingsInfoCard(
            "SCREEN CAPTURE",
            "The app enables Android FLAG_SECURE to reduce ordinary screenshots and recent-app previews. This is a platform mitigation, not a guarantee against every capture method or modified device.",
            leadingIcon = Icons.Outlined.Security
        )
        SettingsSectionLabel("Backup protection")
        SettingsInfoCard(
            "AUTOMATIC BACKUPS",
            "Scheduled local snapshots are encrypted using a key protected by Android Keystore. They belong to this installation and can be lost when app data is cleared or the app is uninstalled.",
            accent = ZfqColors.Green
        )
        SettingsInfoCard(
            "PORTABLE BACKUPS",
            "Portable .zfqbackup files use a passphrase-based encrypted format. Keep the file and its passphrase separately. A forgotten passphrase cannot be recovered by this offline app.",
            accent = ZfqColors.Green
        )
        SettingsInfoCard(
            "CLIPBOARD LIMITATION",
            "Android 13 and later can mark copied phone numbers as sensitive. Older Android versions, including Android 8.1, do not provide the same clipboard-preview protection.",
            accent = ZfqColors.Gold
        )
    }
}
