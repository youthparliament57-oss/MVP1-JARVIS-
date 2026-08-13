package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme =
  lightColorScheme(
    primary = JarvisPrimary,
    onPrimary = JarvisOnPrimary,
    primaryContainer = JarvisPrimaryContainer,
    onPrimaryContainer = JarvisOnPrimaryContainer,
    secondary = JarvisSecondary,
    onSecondary = JarvisOnSecondary,
    secondaryContainer = JarvisSecondaryContainer,
    onSecondaryContainer = JarvisOnSecondaryContainer,
    tertiary = JarvisTertiary,
    tertiaryContainer = JarvisTertiaryContainer,
    onTertiaryContainer = JarvisOnTertiaryContainer,
    background = JarvisBackground,
    onBackground = JarvisOnBackground,
    surface = JarvisSurface,
    onSurface = JarvisOnSurface,
    surfaceVariant = JarvisSurfaceVariant,
    onSurfaceVariant = JarvisOnSurfaceVariant,
    outline = JarvisOutline,
    outlineVariant = JarvisOutlineVariant,
    error = JarvisError,
    onError = JarvisOnError
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
