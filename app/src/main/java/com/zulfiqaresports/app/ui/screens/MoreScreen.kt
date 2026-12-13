package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zulfiqaresports.app.ui.components.MainBottomBar
import com.zulfiqaresports.app.ui.components.ZfqActionCard
import com.zulfiqaresports.app.ui.components.ZfqPageHeader
import com.zulfiqaresports.app.ui.components.ZfqSectionHeading
import com.zulfiqaresports.app.ui.theme.ZfqColors

/** Secondary destinations live here so the primary navigation stays focused. */
@Composable
fun MoreScreen(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDatabase: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenServer: () -> Unit,
    onOpenScoringRules: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    serverManagementEnabled: Boolean
) {
    Scaffold(
        containerColor = ZfqColors.Background,
        bottomBar = { MainBottomBar(selectedTab, onTabSelected) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item {
                ZfqPageHeader(
                    title = "More",
                    subtitle = "Data, tools and app controls"
                )
            }
            item { ZfqSectionHeading("Workspace") }
            item {
                ZfqActionCard(
                    title = "Database",
                    description = "View local players, saved records and storage details.",
                    icon = Icons.Outlined.Storage,
                    onClick = onOpenDatabase
                )
            }
            item {
                ZfqActionCard(
                    title = "Activity history",
                    description = "Review recorded changes and administrative actions.",
                    icon = Icons.Outlined.History,
                    onClick = onOpenActivity
                )
            }
            item {
                ZfqActionCard(
                    title = "Backup & restore",
                    description = "Create an encrypted backup or verify a restore file.",
                    icon = Icons.Outlined.Backup,
                    onClick = onOpenBackup
                )
            }
            item { ZfqSectionHeading("Configuration") }
            item {
                ZfqActionCard(
                    title = "Settings",
                    description = "Manage appearance, preferences and app configuration.",
                    icon = Icons.Outlined.Settings,
                    onClick = onOpenSettings,
                    accent = ZfqColors.Red
                )
            }
            if (serverManagementEnabled) {
                item {
                    ZfqActionCard(
                        title = "Server management",
                        description = "Export the bundled server package and manage its connection.",
                        icon = Icons.Outlined.Cloud,
                        onClick = onOpenServer
                    )
                }
            }
            item {
                ZfqActionCard(
                    title = "Scoring rules",
                    description = "Review the separate BR, CS and Lone Wolf result rules.",
                    icon = Icons.Outlined.Calculate,
                    onClick = onOpenScoringRules
                )
            }
            item {
                ZfqActionCard(
                    title = "Privacy & security",
                    description = "Review local data protection and security information.",
                    icon = Icons.Outlined.Lock,
                    onClick = onOpenPrivacy
                )
            }
            item {
                ZfqActionCard(
                    title = "About ZFQ",
                    description = "App version and project information.",
                    icon = Icons.Outlined.Info,
                    onClick = onOpenAbout
                )
            }
            item {
                Text(
                    text = "Each item opens its own page. Core records remain separate from optional app controls.",
                    color = ZfqColors.Subtle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }
        }
    }
}
