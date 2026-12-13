package com.example.bookblock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = Seal,
    onPrimary = Color.White,
    primaryContainer = SealContainer,
    onPrimaryContainer = SealOnContainer,
    secondary = Moss,
    onSecondary = Color.White,
    secondaryContainer = MossContainer,
    onSecondaryContainer = MossOnContainer,
    tertiary = Ochre,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OchreOnContainer,
    background = PaperBg,
    onBackground = Ink,
    surface = PaperSurface,
    onSurface = Ink,
    surfaceVariant = ChipBg,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF8F0),
    surfaceContainer = Color(0xFFF3EDE1),
    surfaceContainerHigh = Color(0xFFEDE6D8),
    surfaceContainerHighest = Color(0xFFE6DECD),
    outline = Color(0xFF9A9184),
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = ErrorRedOnContainer,
    inverseSurface = Ink,
    inverseOnSurface = PaperBg
)

private val DarkScheme = darkColorScheme(
    primary = NightSeal,
    onPrimary = Color(0xFF571208),
    primaryContainer = NightSealContainer,
    onPrimaryContainer = NightSealOnContainer,
    secondary = NightMoss,
    onSecondary = Color(0xFF16352B),
    secondaryContainer = NightMossContainer,
    onSecondaryContainer = NightMossOnContainer,
    tertiary = NightOchre,
    onTertiary = Color(0xFF3B2C08),
    tertiaryContainer = NightOchreContainer,
    onTertiaryContainer = NightOchreOnContainer,
    background = NightBg,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightChipBg,
    onSurfaceVariant = NightInkSoft,
    surfaceContainerLowest = Color(0xFF0C0B09),
    surfaceContainerLow = Color(0xFF191713),
    surfaceContainer = Color(0xFF201D18),
    surfaceContainerHigh = Color(0xFF28241E),
    surfaceContainerHighest = Color(0xFF312C25),
    outline = Color(0xFF8E8578),
    outlineVariant = NightHairline,
    error = NightError,
    onError = Color(0xFF5A1309),
    errorContainer = NightErrorContainer,
    onErrorContainer = NightErrorOnContainer
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

/**
 * 固定用自家配色，不跟随系统动态色 —— 纸张感是这个应用的识别度，
 * 一旦换成系统壁纸取色就散了。
 */
@Composable
fun BookBlockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
