package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.BuildConfig
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenScoringRules: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenActivityLog: () -> Unit,
    onOpenLocalStorage: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenFeatureManagement: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenServerConnection: () -> Unit,
    serverManagementEnabled: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        SettingsPageHeader("Settings", "Essential app controls", onBack)

        SettingsSectionLabel("Local data", "Your offline database and recovery tools.")
        SettingsActionCard(
            "Local database", "View saved player and tournament counts and database details",
            Icons.Outlined.Storage, onOpenLocalStorage
        )
        SettingsActionCard(
            "Backup & restore", "Create a portable encrypted backup or restore verified data",
            Icons.Outlined.Backup, onOpenBackup
        )

        SettingsSectionLabel("Tournament rules")
        SettingsActionCard(
            "Scoring rules", "Review the separate BR, CS and Lone Wolf result rules",
            Icons.Outlined.Calculate, onOpenScoringRules, accent = ZfqColors.Gold
        )

        SettingsSectionLabel("App controls")
        SettingsActionCard(
            "App preferences", "Choose startup page and player UID visibility",
            Icons.Outlined.Tune, onOpenPreferences, accent = ZfqColors.Red
        )
        SettingsActionCard(
            "Feature management", "Enable or hide optional tools; core records stay protected",
            Icons.Outlined.Extension, onOpenFeatureManagement, accent = ZfqColors.Gold
        )
        if (serverManagementEnabled) {
            SettingsActionCard(
                "Server management", "Export the bundled server and manage an optional connection",
                Icons.Outlined.Cloud, onOpenServerConnection
            )
        }

        SettingsSectionLabel("Security & information")
        SettingsActionCard(
            "Activity history", "Review recorded player, match, backup and admin changes",
            Icons.Outlined.History, onOpenActivityLog, accent = ZfqColors.Gold
        )
        SettingsActionCard(
            "Privacy & security", "Understand local data storage and backup protection",
            Icons.Outlined.Lock, onOpenPrivacy, accent = ZfqColors.Green
        )
        SettingsActionCard(
            "About ZFQ", "App version and compatibility information",
            Icons.Outlined.Info, onOpenAbout
        )
        Text(
            "Version ${BuildConfig.VERSION_NAME}",
            color = ZfqColors.Subtle,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 3.dp, bottom = 7.dp)
        )
    }
}
