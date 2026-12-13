package com.zulfiqaresports.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.theme.ZfqColors
import com.zulfiqaresports.app.ui.theme.ZfqShapes
import com.zulfiqaresports.app.ui.theme.ZfqSpacing

@Composable
fun ZfqPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = ZfqSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZfqSpacing.md)
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(ZfqSpacing.touchTarget)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Go back", tint = ZfqColors.Text)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ZfqSectionHeading(
    title: String,
    supportingText: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            if (!supportingText.isNullOrBlank()) {
                Text(supportingText, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ZfqPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(ZfqSpacing.primaryActionHeight),
        shape = ZfqShapes.control,
        colors = ButtonDefaults.buttonColors(
            containerColor = ZfqColors.Red,
            contentColor = ZfqColors.Text,
            disabledContainerColor = ZfqColors.SurfaceRaised,
            disabledContentColor = ZfqColors.Subtle
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.size(ZfqSpacing.sm))
        }
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        if (trailingIcon != null) {
            Spacer(Modifier.weight(1f))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
fun ZfqSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = ZfqSpacing.touchTarget),
        shape = ZfqShapes.control,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ZfqColors.Text),
        border = androidx.compose.foundation.BorderStroke(1.dp, ZfqColors.BorderStrong)
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ZfqActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = ZfqColors.Gold,
    detail: String? = null,
    enabled: Boolean = true
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 82.dp)
            .border(1.dp, ZfqColors.Border, ZfqShapes.card),
        shape = ZfqShapes.card,
        colors = CardDefaults.cardColors(
            containerColor = ZfqColors.Surface,
            disabledContainerColor = ZfqColors.Surface.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(ZfqShapes.control)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                Text(description, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                if (!detail.isNullOrBlank()) {
                    Text(detail, color = accent, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                }
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = "Open $title", tint = ZfqColors.Subtle)
        }
    }
}

@Composable
fun ZfqMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = ZfqColors.Gold
) {
    Column(
        modifier = modifier.border(1.dp, ZfqColors.Border, ZfqShapes.card)
            .clip(ZfqShapes.card).background(ZfqColors.Surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(value, color = accent, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        Text(label, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ZfqStatusBadge(text: String, color: Color = ZfqColors.Gold) {
    Box(
        modifier = Modifier.clip(ZfqShapes.pill).background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.22f), ZfqShapes.pill)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(text, color = color, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ZfqConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = ZfqShapes.dialog,
        containerColor = ZfqColors.SurfaceRaised,
        titleContentColor = ZfqColors.Text,
        textContentColor = ZfqColors.Muted,
        title = { Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) ZfqColors.Error else ZfqColors.Gold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = ZfqColors.Muted) }
        }
    )
}
