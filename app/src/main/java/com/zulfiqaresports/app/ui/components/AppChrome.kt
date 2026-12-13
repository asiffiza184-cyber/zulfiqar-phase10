package com.zulfiqaresports.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.zulfiqaresports.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.ui.theme.ZfqColors
import com.zulfiqaresports.app.ui.theme.ZfqSpacing
import com.zulfiqaresports.app.ui.theme.ZfqShapes

private enum class NavItem(
    val title: String,
    val icon: ImageVector,
    val destinationName: String
) {
    HOME("Home", Icons.Outlined.Home, "HOME"),
    RECORDS("Matches", Icons.Outlined.FolderOpen, "RECORDS"),
    PLAYERS("Players", Icons.Outlined.Groups, "PLAYERS"),
    RESULTS("Results", Icons.Outlined.EmojiEvents, "RESULTS"),
    MORE("More", Icons.Outlined.MoreHoriz, "MORE")
}

@Composable
fun BrandHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Image(
                painter = painterResource(R.drawable.zfq_emblem_ui),
                contentDescription = "ZULFIQAR E SPORTS lion emblem",
                modifier = Modifier
                    .background(ZfqColors.Surface, ZfqShapes.control)
                    .border(1.dp, ZfqColors.Border, ZfqShapes.control)
                    .padding(3.dp)
                    .size(50.dp),
                contentScale = ContentScale.Fit
            )
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "ZULFIQAR",
                    color = ZfqColors.Text,
                    fontSize = if (compact) 15.sp else 17.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "E  SPORTS",
                    color = ZfqColors.Gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.8.sp
                )
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(ZfqSpacing.touchTarget)
                .clip(CircleShape)
                .background(ZfqColors.SurfaceRaised)
                .border(1.dp, ZfqColors.Border, CircleShape)
        ) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
        }
    }
}

@Composable
fun ScreenTitleBar(
    title: String,
    subtitle: String? = null,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = ZfqColors.Text, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
            if (subtitle != null) {
                Text(subtitle, color = ZfqColors.Muted, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(ZfqSpacing.touchTarget)
                .clip(CircleShape)
                .background(ZfqColors.SurfaceRaised)
                .border(1.dp, ZfqColors.Border, CircleShape)
        ) {
            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = ZfqColors.Text)
        }
    }
}

@Composable
fun MainBottomBar(
    selectedDestinationName: String,
    onDestinationSelected: (String) -> Unit
) {
    NavigationBar(
        containerColor = ZfqColors.Surface,
        contentColor = ZfqColors.Text,
        tonalElevation = 0.dp
    ) {
        NavItem.entries.forEach { item ->
            val selected = selectedDestinationName == item.destinationName
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationSelected(item.destinationName) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title
                    )
                },
                label = {
                    Text(item.title, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ZfqColors.Red,
                    selectedTextColor = ZfqColors.Text,
                    indicatorColor = ZfqColors.Red.copy(alpha = 0.12f),
                    unselectedIconColor = ZfqColors.Subtle,
                    unselectedTextColor = ZfqColors.Subtle
                )
            )
        }
    }
}
