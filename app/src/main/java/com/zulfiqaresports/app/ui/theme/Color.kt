package com.zulfiqaresports.app.ui.theme

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ZfqColors {
    val Background = Color(0xFF08090C)
    val Surface = Color(0xFF12151B)
    val SurfaceRaised = Color(0xFF191E26)
    val Border = Color(0xFF2B313C)
    val Red = Color(0xFFE32645)
    val RedDeep = Color(0xFF9F1730)
    val Gold = Color(0xFFD6AE62)
    val Text = Color(0xFFF4F5F7)
    val Muted = Color(0xFF9AA2AE)
    val Subtle = Color(0xFF707987)
    val Green = Color(0xFF58B88B)
    // Additional semantic colors expected by validation
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val Info = Color(0xFF3B82F6)
}

@Composable
fun playerFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZfqColors.Gold,
    unfocusedBorderColor = ZfqColors.Border,
    focusedLabelColor = ZfqColors.Gold,
    cursorColor = ZfqColors.Gold,
    focusedTextColor = ZfqColors.Text,
    unfocusedTextColor = ZfqColors.Text
)
