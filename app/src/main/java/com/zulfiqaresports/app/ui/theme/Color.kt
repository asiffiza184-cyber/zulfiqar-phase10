package com.zulfiqaresports.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Brand and semantic colors. Keep red reserved for primary actions and destructive states. */
object ZfqColors {
    val Background = Color(0xFF08090C)
    val Surface = Color(0xFF11141A)
    val SurfaceRaised = Color(0xFF191E27)
    val SurfaceOverlay = Color(0xFF202631)
    val Border = Color(0xFF2A303B)
    val BorderStrong = Color(0xFF3A4351)

    val Red = Color(0xFFDC2948)
    val RedDeep = Color(0xFF981D35)
    val Gold = Color(0xFFD9B36B)

    val Text = Color(0xFFF4F5F7)
    val Muted = Color(0xFFA0A8B4)
    val Subtle = Color(0xFF788291)

    val Green = Color(0xFF63C59A)
    val Warning = Color(0xFFE8B45D)
    val Error = Color(0xFFFF6678)
    val Info = Color(0xFF82B8E8)
}

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable

@Composable
fun playerFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZfqColors.Gold,
    unfocusedBorderColor = ZfqColors.Border,
    focusedLabelColor = ZfqColors.Gold,
    cursorColor = ZfqColors.Gold,
    focusedTextColor = ZfqColors.Text,
    unfocusedTextColor = ZfqColors.Text
)
