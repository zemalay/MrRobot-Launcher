package io.github.zemalay.mrrobot.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

@Immutable
data class Palette(
    val background: Color,
    val text: Color,
    val accent: Color,
    val font: FontFamily,
)

val BlackRed = Palette(
    background = Color(0xFF000000),
    text = Color(0xFF8F8C8C),
    accent = Color(0xFFFF0000),
    font = FontFamily.Monospace,
)
