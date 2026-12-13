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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.settings.AppPreferenceStore
import com.zulfiqaresports.app.ui.theme.ZfqColors

private data class StartScreenOption(val id: String, val label: String, val description: String)

@Composable
fun AppPreferencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { AppPreferenceStore(context) }
    var startScreen by rememberSaveable { mutableStateOf(store.startDestination) }
    var showPlayerUids by rememberSaveable { mutableStateOf(store.showPlayerUids) }
    val options = listOf(
        StartScreenOption("HOME", "Home", "Open the dashboard when the app starts"),
        StartScreenOption("RECORDS", "Matches", "Open saved tournament records"),
        StartScreenOption("PLAYERS", "Players", "Open the player database"),
        StartScreenOption("RESULTS", "Results", "Open rankings and lifetime statistics")
    )

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        SettingsPageHeader("App preferences", "A few useful workspace choices", onBack)
        SettingsSectionLabel("Startup page", "Choose the main page shown after a fresh app launch.")
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
            shape = RoundedCornerShape(17.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                options.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            startScreen = option.id
                            store.startDestination = option.id
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(option.label, color = ZfqColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(option.description, color = ZfqColors.Muted, fontSize = 12.sp)
                        }
                        RadioButton(selected = startScreen == option.id, onClick = {
                            startScreen = option.id
                            store.startDestination = option.id
                        })
                    }
                    if (index != options.lastIndex) HorizontalDivider(color = ZfqColors.Border)
                }
            }
        }
        SettingsSectionLabel("Player list", "Control which identity details appear in the local list.")
        PreferenceSwitchCard(
            title = "Show Free Fire UID",
            subtitle = "Display each player's UID on database cards. Phone numbers remain masked.",
            checked = showPlayerUids,
            onCheckedChange = {
                showPlayerUids = it
                store.showPlayerUids = it
            }
        )
        SettingsInfoCard(
            "READABLE DISPLAY",
            "Player rows keep their comfortable spacing and readable text size. Compact, cramped row mode has been removed.",
            accent = ZfqColors.Green
        )
    }
}

@Composable
private fun PreferenceSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = RoundedCornerShape(17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = ZfqColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
