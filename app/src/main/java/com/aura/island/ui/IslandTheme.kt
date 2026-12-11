package com.aura.island.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AuraCyan = Color(0xFF00E5FF)
val AuraAmber = Color(0xFFFF9500)
val AuraGreen = Color(0xFF34C759)
val AuraBlack = Color(0xFF0A0A0C)
val AuraSurface = Color(0xFF17171B)
val AuraMuted = Color(0xFF9B9BA4)

@Composable
fun AuraIslandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AuraCyan,
            secondary = AuraAmber,
            tertiary = AuraGreen,
            background = AuraBlack,
            surface = AuraSurface,
            onPrimary = AuraBlack,
            onBackground = Color(0xFFF5F5F7),
            onSurface = Color(0xFFF5F5F7),
        ),
        content = content,
    )
}
