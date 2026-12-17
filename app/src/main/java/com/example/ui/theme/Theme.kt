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
    primary = FindItEmerald,
    onPrimary = FindItWhite,
    primaryContainer = FindItMintContainer,
    onPrimaryContainer = FindItEmeraldDeep,
    secondary = FindItEmeraldDark,
    onSecondary = FindItWhite,
    secondaryContainer = FindItMintSoft,
    onSecondaryContainer = FindItEmeraldDeep,
    tertiary = FeaturedGold,
    onTertiary = FindItWhite,
    tertiaryContainer = FeaturedGoldBg,
    onTertiaryContainer = FeaturedGold,
    background = FindItMintSurface,
    onBackground = FindItInk,
    surface = FindItWhite,
    onSurface = FindItInk,
    surfaceVariant = FindItMintSoft,
    onSurfaceVariant = FindItInkMuted,
    outline = FindItOutline,
    outlineVariant = FindItOutlineVariant,
    error = StockOutRed,
    onError = FindItWhite,
    errorContainer = StockOutBg,
    onErrorContainer = StockOutRed
)

private val FindItDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = FindItEmeraldLight,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnPrimaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant,
    error = StockOutRed,
    onError = FindItWhite,
    errorContainer = StockOutBg,
    onErrorContainer = StockOutRed
)

val FindItShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
