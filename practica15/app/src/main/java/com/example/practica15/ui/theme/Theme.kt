package com.example.practica15.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Indigo = Color(0xFF3949AB)
private val IndigoClaro = Color(0xFF9FA8DA)
private val Ambar = Color(0xFFFFB300)

private val LightColors = lightColorScheme(
    primary = Indigo,
    secondary = Ambar,
    tertiary = Color(0xFF00897B)
)

private val DarkColors = darkColorScheme(
    primary = IndigoClaro,
    secondary = Ambar,
    tertiary = Color(0xFF4DB6AC)
)

@Composable
fun Practica15Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
