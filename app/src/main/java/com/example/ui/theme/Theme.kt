package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class JournalExtendedColors(
    val blushCard: Color,
    val onBlushCard: Color,
    val strawberryContainer: Color,
    val onStrawberryContainer: Color,
    val bubblegumAccent: Color,
    val cottonCandyBorder: Color,
    val pixelWhite: Color,
    val sageContainer: Color,
    val onSageContainer: Color,
    val peachContainer: Color,
    val onPeachContainer: Color,
    val lavenderContainer: Color,
    val onLavenderContainer: Color,
    val babyBlueContainer: Color,
    val onBabyBlueContainer: Color,
    val hairlineBorder: Color,
    val pixelShadow: Color,
    val pixelWindowBar: Color,
    val pixelDotGrid: Color
)

object SoftSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
}

private val LightExtendedColors = JournalExtendedColors(
    blushCard = StrawberryMilk,
    onBlushCard = DeepBerryBrown,
    strawberryContainer = StrawberryMilk,
    onStrawberryContainer = DeepCherry,
    bubblegumAccent = BubblegumPink,
    cottonCandyBorder = CottonCandyBorder,
    pixelWhite = PixelWhite,
    sageContainer = PixelMintSage,
    onSageContainer = PixelMintSageText,
    peachContainer = PixelPeachCream,
    onPeachContainer = PixelPeachText,
    lavenderContainer = PixelLavender,
    onLavenderContainer = PixelLavenderText,
    babyBlueContainer = PixelBabyBlue,
    onBabyBlueContainer = PixelBabyBlueText,
    hairlineBorder = CottonCandyBorder,
    pixelShadow = DeepCherry.copy(alpha = 0.34f),
    pixelWindowBar = CottonCandy,
    pixelDotGrid = PixelDotGridLight
)

private val DarkExtendedColors = JournalExtendedColors(
    blushCard = DarkDiarySurfaceVariant,
    onBlushCard = DarkDiaryText,
    strawberryContainer = Color(0xFF4F263B),
    onStrawberryContainer = CottonCandy,
    bubblegumAccent = BubblegumPink,
    cottonCandyBorder = DarkDiaryBorder,
    pixelWhite = Color(0xFF3C2331),
    sageContainer = DarkPixelSage,
    onSageContainer = DarkPixelSageText,
    peachContainer = DarkPixelPeach,
    onPeachContainer = DarkPixelPeachText,
    lavenderContainer = DarkPixelLavender,
    onLavenderContainer = DarkPixelLavenderText,
    babyBlueContainer = DarkPixelBabyBlue,
    onBabyBlueContainer = DarkPixelBabyBlueText,
    hairlineBorder = DarkDiaryBorder,
    pixelShadow = Color(0xFF170B12),
    pixelWindowBar = Color(0xFF4A273B),
    pixelDotGrid = DarkPixelDotGrid
)

val LocalJournalColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.journalColors: JournalExtendedColors
    @Composable get() = LocalJournalColors.current

private val SoftLightColorScheme = lightColorScheme(
    primary = Raspberry,
    onPrimary = Color.White,
    primaryContainer = StrawberryMilk,
    onPrimaryContainer = DeepCherry,

    secondary = BubblegumPink,
    onSecondary = DeepBerryBrown,
    secondaryContainer = CottonCandy,
    onSecondaryContainer = DeepBerryBrown,

    tertiary = PixelLavender,
    onTertiary = PixelLavenderText,
    tertiaryContainer = PixelBabyBlue,
    onTertiaryContainer = PixelBabyBlueText,

    // Main bubblegum-pink diary background
    background = BubblegumPink,
    onBackground = DeepBerryBrown,

    // Strawberry-milk cards
    surface = StrawberryMilk,
    onSurface = DeepBerryBrown,

    // Cotton-candy secondary surfaces
    surfaceVariant = CottonCandy,
    onSurfaceVariant = DeepBerryBrown,

    outline = CottonCandyBorder,
    outlineVariant = PlannerPixelLine,

    error = Color(0xFFC1355C),
    onError = Color.White,
    errorContainer = Color(0xFFFFD9E5),
    onErrorContainer = Color(0xFF6B1630)
)

private val SoftDarkColorScheme = darkColorScheme(
    primary = BubblegumPink,
    onPrimary = Color(0xFF3E0F24),
    primaryContainer = Color(0xFF57263F),
    onPrimaryContainer = DarkDiaryText,

    secondary = CottonCandy,
    onSecondary = Color(0xFF3E0F24),
    secondaryContainer = DarkDiarySurfaceVariant,
    onSecondaryContainer = DarkDiaryText,

    tertiary = DarkPixelLavender,
    onTertiary = DarkPixelLavenderText,
    tertiaryContainer = DarkPixelBabyBlue,
    onTertiaryContainer = DarkPixelBabyBlueText,

    background = DarkDiaryBg,
    onBackground = DarkDiaryText,

    surface = DarkDiarySurface,
    onSurface = DarkDiaryText,

    surfaceVariant = DarkDiarySurfaceVariant,
    onSurfaceVariant = DarkDiaryTextMuted,

    outline = DarkDiaryBorder,
    outlineVariant = DarkDiaryBorder,

    error = Color(0xFFFF98B4),
    onError = Color(0xFF471222),
    errorContainer = Color(0xFF5E2235),
    onErrorContainer = Color(0xFFFFDFE8)
)

val SoftHotterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SoftHotterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SoftDarkColorScheme else SoftLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalJournalColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoftHotterTypography,
            shapes = SoftHotterShapes,
            content = content
        )
    }
}