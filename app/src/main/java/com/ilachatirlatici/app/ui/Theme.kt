package com.ilachatirlatici.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val MedColors = listOf(
    Color(0xFF00BFA5), Color(0xFF5C6BC0), Color(0xFFEC407A),
    Color(0xFFFFA726), Color(0xFF29B6F6), Color(0xFF8E6CEF)
)

private val Light = lightColorScheme(
    primary = Color(0xFF00796B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2DFDB),
    background = Color(0xFFF3F8F7),
    onBackground = Color(0xFF10201E),
    surface = Color.White,
    onSurface = Color(0xFF10201E),
    surfaceVariant = Color(0xFFE3ECEA),
    onSurfaceVariant = Color(0xFF50635F),
    errorContainer = Color(0xFFFFE3DF),
    onErrorContainer = Color(0xFF7A1B10)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF4DD0B8),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005046),
    background = Color(0xFF0D1514),
    onBackground = Color(0xFFE0EBE8),
    surface = Color(0xFF16201F),
    onSurface = Color(0xFFE0EBE8),
    surfaceVariant = Color(0xFF263330),
    onSurfaceVariant = Color(0xFFA7B8B4),
    errorContainer = Color(0xFF5C1F17),
    onErrorContainer = Color(0xFFFFDAD4)
)

@Composable
fun MedTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content
    )
}
