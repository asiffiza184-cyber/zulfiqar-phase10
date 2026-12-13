package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.R
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SettingsPageHeader("About ZFQ", "App details and project information", onBack)
        Image(
            painter = painterResource(R.drawable.zfq_emblem_ui),
            contentDescription = "Official ZFQ crowned lion logo",
            modifier = Modifier.padding(top = 8.dp).size(150.dp).clip(RoundedCornerShape(22.dp)).background(Color.Black)
        )
        Text("ZULFIQAR E SPORTS", color = ZfqColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text("OFFLINE-FIRST · v0.31.0-major-scoring", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        SettingsInfoCard(
            "WHAT THIS APP DOES",
            "An admin-operated database collector and automatic match-performance calculator for the ZFQ community. The actual Free Fire match is managed manually outside this app."
        )
        SettingsSectionLabel("Core modules")
        AboutFeature(Icons.Outlined.Groups, "Player registry", "Player identities, 48-slot records and record history.")
        AboutFeature(Icons.Outlined.Calculate, "Performance calculator", "Elimination position, kills and Booyah bonus with automatic points and ranking.")
        AboutFeature(Icons.Outlined.Storage, "Local data", "Room + SQLite storage with CSV, PNG, PDF and encrypted backup tools.")
        SettingsInfoCard(
            "SERVER PACKAGE & CONNECTIVITY",
            "The companion Python server source is bundled inside this app and can be exported from Settings → Server Management. Hosted HTTPS deployment and authenticated server monitoring are supported; Termux remains same-device localhost. Player and match record synchronization is still disabled. Local Room + SQLite remains the source of truth.",
            accent = ZfqColors.Gold
        )
        SettingsValueRowLocal("Application ID", "com.zulfiqaresports.app")
        SettingsValueRowLocal("Minimum Android", "Android 8.1 · API 26")
        SettingsValueRowLocal("Current storage", "Room + SQLite")
        Text("ZFQ · Private admin workspace", color = ZfqColors.Subtle, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp))
    }
}

@Composable
private fun AboutFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = ZfqColors.Gold, modifier = Modifier.size(23.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(description, color = ZfqColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun SettingsValueRowLocal(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = ZfqColors.Muted, fontSize = 12.sp)
        Text(value, color = ZfqColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
