package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.components.SettingsPageHeader
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun ScoringRulesScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        SettingsPageHeader("Scoring rules", "How each tournament mode decides results", onBack)
        RuleCard("BR SOLO", "Elimination at 48 remaining = 1 point; 47 = 2; continuing to 1 = 48 points. Each kill adds 1 point. Booyah adds 2 points.", "Total = elimination points + kills + Booyah bonus.")
        RuleCard("BR DUO", "24 teams. Team placement points currently run from 24 points for first place down to 1 point for last place. All members' kills are added together; Booyah adds 2 points once for the team.", "This Duo placement scale is the current implementation and remains changeable if the tournament rule is revised.")
        RuleCard("BR SQUAD", "12 teams. Team placement points currently run from 12 points for first place down to 1 point for last place. All members' kills are added together; Booyah adds 2 points once for the team.", "This Squad placement scale is the current implementation and remains changeable if the tournament rule is revised.")
        RuleCard("CLASH SQUAD", "The administrator records the Booyah winner. The selected team wins the match. BR elimination points and kill points are not applied.", "Formats: 1v1 · 2v2 · 3v3 · 4v4.")
        RuleCard("LONE WOLF", "The administrator selects the winning team. No BR placement points, kill points or CS Booyah flag are applied.", "Formats: 1v1 · 2v2. Winner selection is provisional until the official rule is defined.")
        Text(
            "All totals and rankings are calculated by the app. Points cannot be entered manually.",
            color = ZfqColors.Muted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun RuleCard(title: String, description: String, footer: String) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
            Text(description, color = ZfqColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
            Text(footer, color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}
