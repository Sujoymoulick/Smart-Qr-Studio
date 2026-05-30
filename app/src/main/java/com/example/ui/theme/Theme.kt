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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6), // Editorial Electric Blue
    secondary = Color(0xFF0A0A0A), // High contrast text on white
    tertiary = Color(0xFF10B981), // Emerald Tech accent
    background = Color(0xFF0A0A0A), // Obsidian black backdrop
    surface = Color(0xFF141414), // Matte slate glass cards
    onPrimary = Color(0xFF0A0A0A), // Button ink on white
    onSecondary = Color.White,
    onBackground = Color(0xFFFFFFFF), // Crisp pure white headings
    onSurface = Color(0xFFE5E7EB), // Standard gray metadata
    outline = Color(0x1BFFFFFF) // Delicately thin white/10 border representation
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB), // Deep tech royal blue
    secondary = Color(0xFF0F172A), // Crisp navy obsidian button on light canvas
    tertiary = Color(0xFF059669), // Emerald accent
    background = Color(0xFFFAFAFA), // Matte eggshell paper
    surface = Color(0xFFFFFFFF), // Crisp white surface
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF374151),
    outline = Color(0x14000000) // Soft dark outline
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Set to false to preserve brand identity colors
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
