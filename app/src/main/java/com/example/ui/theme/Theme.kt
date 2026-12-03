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
    val sageContainer: Color,
    val onSageContainer: Color,
    val peachContainer: Color,
    val onPeachContainer: Color,
    val lavenderContainer: Color,
    val onLavenderContainer: Color,
    val babyBlueContainer: Color,
    val onBabyBlueContainer: Color,
    val hairlineBorder: Color
)

object SoftSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
}

private val LightExtendedColors = JournalExtendedColors(
    blushCard = SoftPink,
    onBlushCard = DeepBerryBrown,
    strawberryContainer = StrawberryMilk,
    onStrawberryContainer = DeepCherry,
    bubblegumAccent = BubblegumPink,
    cottonCandyBorder = CottonCandy,
    sageContainer = PixelMintSage,
    onSageContainer = PixelMintSageText,
    peachContainer = PixelPeachCream,
    onPeachContainer = PixelPeachText,
    lavenderContainer = PixelLavender,
    onLavenderContainer = PixelLavenderText,
    babyBlueContainer = PixelBabyBlue,
    onBabyBlueContainer = PixelBabyBlueText,
    hairlineBorder = CottonCandyBorder
)

private val DarkExtendedColors = JournalExtendedColors(
    blushCard = DarkDiarySurfaceVariant,
    onBlushCard = DarkDiaryText,
    strawberryContainer = Color(0xFF4F283B),
    onStrawberryContainer = CottonCandy,
    bubblegumAccent = BubblegumPink,
    cottonCandyBorder = DarkDiaryBorder,
    sageContainer = DarkPixelSage,
    onSageContainer = DarkPixelSageText,
    peachContainer = DarkPixelPeach,
    onPeachContainer = DarkPixelPeachText,
    lavenderContainer = DarkPixelLavender,
    onLavenderContainer = DarkPixelLavenderText,
    babyBlueContainer = DarkPixelBabyBlue,
    onBabyBlueContainer = DarkPixelBabyBlueText,
    hairlineBorder = DarkDiaryBorder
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
    onSecondary = Color.White,
    secondaryContainer = CottonCandy,
    onSecondaryContainer = DeepBerryBrown,
    tertiary = PixelLavender,
    onTertiary = PixelLavenderText,
    tertiaryContainer = PixelBabyBlue,
    onTertiaryContainer = PixelBabyBlueText,
    background = SoftCream,
    onBackground = DeepBerryBrown,
    surface = DiaryPaperWhite,
    onSurface = DeepBerryBrown,
    surfaceVariant = SoftPink,
    onSurfaceVariant = MutedMauve,
    outline = CottonCandyBorder,
    outlineVariant = PlannerPixelLine,
    error = Color(0xFFC13B5E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDCE6),
    onErrorContainer = Color(0xFF6B1830)
)

private val SoftDarkColorScheme = darkColorScheme(
    primary = BubblegumPink,
    onPrimary = Color(0xFF3E1024),
    primaryContainer = Color(0xFF56283E),
    onPrimaryContainer = DarkDiaryText,
    secondary = CottonCandy,
    onSecondary = Color(0xFF3E1024),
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
    error = Color(0xFFFF98B0),
    onError = Color(0xFF471222),
    errorContainer = Color(0xFF5E2233),
    onErrorContainer = Color(0xFFFFDFE6)
)

val SoftHotterShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
