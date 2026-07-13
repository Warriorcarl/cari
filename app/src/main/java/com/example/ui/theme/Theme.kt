package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val SleekColorScheme =
  lightColorScheme(
    primary = SleekPrimary,
    secondary = SleekTerminalAccent,
    tertiary = SleekTerminalSuccess,
    background = SleekBg,
    surface = SleekBg,
    surfaceVariant = SleekSecondaryContainer,
    onBackground = SleekText,
    onSurface = SleekText,
    onPrimary = Color.White,
    onSecondary = SleekText,
    outline = SleekBorder
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false, // Set to false to support the Sleek Light Interface
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = SleekColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
