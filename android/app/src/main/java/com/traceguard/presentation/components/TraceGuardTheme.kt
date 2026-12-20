package com.traceguard.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TraceGuardColors = lightColorScheme(
    primary = Color(0xFF2457D6),
    onPrimary = Color.White,
    secondary = Color(0xFF385C83),
    background = Color(0xFFF5F7FB),
    surface = Color.White,
    error = Color(0xFFB3261E),
)

@Composable
fun TraceGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TraceGuardColors,
        content = content,
    )
}
