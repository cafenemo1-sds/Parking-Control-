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

// Elegant Dark Color Scheme
private val ElegantDarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),        // Elegant Blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1E3A8A), // Dark blue container
    onPrimaryContainer = Color(0xFFBFDBFE),
    
    secondary = Color(0xFF10B981),      // Emerald Green
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    
    tertiary = Color(0xFFF59E0B),       // Amber Yellow
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFDE68A),
    
    background = Color(0xFF0F1115),      // Pure elegant slate dark background
    onBackground = Color(0xFFE2E8F0),    // Light slate text
    
    surface = Color(0xFF1A1D24),         // Dark slate card surface
    onSurface = Color(0xFFFFFFFF),       // Clear white for readability
    
    surfaceVariant = Color(0xFF1F242D),  // Darker container backgrounds
    onSurfaceVariant = Color(0xFF94A3B8), // Muted grey-blue text
    
    outline = Color(0xFF1E293B),         // Border slate color
    outlineVariant = Color(0xFF334155),
    
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun MyApplicationTheme(
  // Default to Elegant Dark theme at all times as requested
  darkTheme: Boolean = true,
  // Disable dynamic color to maintain the high-fidelity dark slate brand matching Elegant Dark instructions
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    else -> ElegantDarkColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

