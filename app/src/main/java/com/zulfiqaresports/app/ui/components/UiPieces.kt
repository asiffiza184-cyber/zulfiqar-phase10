package com.zulfiqaresports.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.theme.ZfqColors
import com.zulfiqaresports.app.ui.theme.ZfqShapes
import com.zulfiqaresports.app.ui.theme.ZfqSpacing

@Composable
fun SectionHeading(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction) {
                Text(actionLabel, color = ZfqColors.Gold, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth().border(1.dp, ZfqColors.Border, ZfqShapes.card),
        shape = ZfqShapes.card,
        colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(ZfqSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZfqSpacing.sm),
            content = content
        )
    }
}

@Composable
fun EmptyState(
    symbol: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(ZfqShapes.card)
            .background(ZfqColors.Surface).border(1.dp, ZfqColors.Border, ZfqShapes.card)
            .padding(horizontal = ZfqSpacing.xxl, vertical = ZfqSpacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ZfqSpacing.md)
    ) {
        Box(
            modifier = Modifier.clip(RoundedCornerShape(15.dp)).background(ZfqColors.SurfaceRaised)
                .padding(horizontal = 17.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(symbol, color = ZfqColors.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
        Text(message, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun StatusPill(text: String, color: Color = ZfqColors.Gold) {
    ZfqStatusBadge(text = text, color = color)
}
