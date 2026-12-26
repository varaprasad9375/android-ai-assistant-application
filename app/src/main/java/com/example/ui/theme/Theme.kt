package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisExtendedColors(
    val success: Color = EmeraldPulse,
    val successContainer: Color = EmeraldContainer,
    val warning: Color = ReactorAmber,
    val warningContainer: Color = AmberContainer,
    val cyanGlow: Color = CyanGlow,
    val azureAccent: Color = ElectricAzure,
    val hudBorder: Color = HudOutline,
    val vignette: Color = ObsidianVignette
)

val LocalJarvisColors = staticCompositionLocalOf { JarvisExtendedColors() }

private val JarvisDarkColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanDim,
    onPrimaryContainer = IceWhite,
    secondary = ElectricAzure,
    onSecondary = IceWhite,
    secondaryContainer = AzureContainer,
    onSecondaryContainer = CyanSoft,
    tertiary = ReactorAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = ReactorAmber,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = AbyssSurface,
    onSurface = IceWhite,
    surfaceVariant = SlateGlass,
    onSurfaceVariant = CoolMist,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = AbyssSurface,
    surfaceContainer = SlateGlass,
    surfaceContainerHigh = SlateGlassHigh,
    surfaceContainerHighest = Color(0xFF1D3652),
    outline = HudOutline,
    outlineVariant = Color(0xFF152A3F),
    error = CriticalCoral,
    onError = ObsidianVoid,
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFFB4AB)
)

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalJarvisColors provides JarvisExtendedColors()) {
        MaterialTheme(
            colorScheme = JarvisDarkColorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content
        )
    }
}

object JarvisThemeExtras {
    val colors: JarvisExtendedColors
        @Composable
        get() = LocalJarvisColors.current
}
