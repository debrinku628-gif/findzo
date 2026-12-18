package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FindItLightColorScheme = lightColorScheme(
    primary = FindzoRoyalSapphire,
    onPrimary = FindzoSurfacePure,
    primaryContainer = FindzoSapphireContainer,
    onPrimaryContainer = FindzoMidnight,
    secondary = FindzoMidnightElevated,
    onSecondary = FindzoSurfacePure,
    secondaryContainer = FindzoSurfaceSubtle,
    onSecondaryContainer = FindzoMidnight,
    tertiary = FindzoChampagneDeep,
    onTertiary = FindzoSurfacePure,
    tertiaryContainer = FindzoChampagneSoft,
    onTertiaryContainer = FindzoYellowInk,
    background = FindzoPorcelain,
    onBackground = FindzoInk,
    surface = FindzoSurfacePure,
    onSurface = FindzoInk,
    surfaceVariant = FindzoSurfaceSubtle,
    onSurfaceVariant = FindzoInkMuted,
    outline = FindzoBorderLight,
    outlineVariant = FindzoBorderSubtle,
    error = StockOutRed,
    onError = FindzoSurfacePure,
    errorContainer = StockOutBg,
    onErrorContainer = StockOutRed
)

private val ColorTokensDarkGoldContainer = androidx.compose.ui.graphics.Color(0xFF2B2210)
private val ColorTokensDarkErrorContainer = androidx.compose.ui.graphics.Color(0xFF3B1220)

private val FindItDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = FindzoChampagneGold,
    onSecondary = FindzoMidnight,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnPrimaryContainer,
    tertiary = FindzoChampagneGold,
    onTertiary = FindzoMidnight,
    tertiaryContainer = ColorTokensDarkGoldContainer,
    onTertiaryContainer = FindzoChampagneGold,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = FindzoCoralRed,
    onError = FindzoSurfacePure,
    errorContainer = ColorTokensDarkErrorContainer,
    onErrorContainer = FindzoRoseSoft
)

val FindItShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FindItTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FindItDarkColorScheme else FindItLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FindItShapes,
        content = content
    )
}
