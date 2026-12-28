package com.example.deepfocus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep focus palette — dark, calm, high contrast accents
val Violet       = Color(0xFF9B8FFF)   // primary accent
val VioletDim    = Color(0xFF6C62CC)   // pressed / secondary
val VioletGlow   = Color(0x339B8FFF)   // ring glow
val Surface0     = Color(0xFF0D0D12)   // true background
val Surface1     = Color(0xFF14141C)   // card base
val Surface2     = Color(0xFF1C1C28)   // elevated card
val Surface3     = Color(0xFF252535)   // chip / toggle bg
val OnSurface    = Color(0xFFE8E8F0)   // primary text
val OnSurfaceMid = Color(0xFF9090A8)   // secondary text
val ErrorRed     = Color(0xFFFF6B6B)

private val Colors = darkColorScheme(
    primary                = Violet,
    onPrimary              = Color(0xFF0D0D12),
    primaryContainer       = VioletDim,
    onPrimaryContainer     = OnSurface,
    secondary              = VioletDim,
    onSecondary            = OnSurface,
    secondaryContainer     = Surface3,
    onSecondaryContainer   = OnSurface,
    background             = Surface0,
    onBackground           = OnSurface,
    surface                = Surface1,
    onSurface              = OnSurface,
    surfaceVariant         = Surface2,
    onSurfaceVariant       = OnSurfaceMid,
    surfaceContainer       = Surface1,
    surfaceContainerHigh   = Surface2,
    surfaceContainerHighest= Surface3,
    error                  = ErrorRed,
    outline                = Surface3,
)

@Composable
fun DeepFocusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
