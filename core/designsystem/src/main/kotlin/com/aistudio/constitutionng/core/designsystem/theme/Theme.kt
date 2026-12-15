package com.aistudio.constitutionng.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aistudio.constitutionng.core.model.ReaderThemeMode

private val CivicLightColorScheme =
  lightColorScheme(
    primary = SovereignEmerald,
    onPrimary = Color.White,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = DeepForestGreen,
    secondary = DeepForestGreen,
    onSecondary = Color.White,
    secondaryContainer = SubtleSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = CivicAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = WarmAmberInk,
    background = WarmPaperCanvas,
    onBackground = InkPrimary,
    surface = CrispCardSurface,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = HairlineOutlineLight,
    outlineVariant = HairlineOutlineLight,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight,
  )

private val CivicDarkColorScheme =
  darkColorScheme(
    primary = LuminousEmerald,
    onPrimary = Color(0xFF003820),
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = SoftMintInkDark,
    secondary = SoftMintInkDark,
    onSecondary = Color(0xFF06291A),
    secondaryContainer = Color(0xFF1F2D26),
    onSecondaryContainer = CreamInkPrimary,
    tertiary = WarmGold,
    onTertiary = Color(0xFF2D1F00),
    tertiaryContainer = WarmGoldContainerDark,
    onTertiaryContainer = WarmGold,
    background = NightSlateCanvas,
    onBackground = CreamInkPrimary,
    surface = CharcoalCardSurface,
    onSurface = CreamInkPrimary,
    surfaceVariant = Color(0xFF202C25),
    onSurfaceVariant = CreamInkSecondary,
    outline = HairlineOutlineDark,
    outlineVariant = HairlineOutlineDark,
  )

private val CivicGoldReaderColorScheme =
  lightColorScheme(
    primary = GoldReaderAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E4BE),
    onPrimaryContainer = GoldReaderInk,
    secondary = SovereignEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE4CC),
    onSecondaryContainer = GoldReaderInk,
    tertiary = CivicAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = WarmAmberInk,
    background = GoldReaderCanvas,
    onBackground = GoldReaderInk,
    surface = GoldReaderSurface,
    onSurface = GoldReaderInk,
    surfaceVariant = Color(0xFFF1E7CE),
    onSurfaceVariant = Color(0xFF5A4C32),
    outline = GoldReaderBorder,
    outlineVariant = GoldReaderBorder,
  )

val CivicShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun ConstitutionTheme(
  themeMode: ReaderThemeMode = ReaderThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val colorScheme =
    when (themeMode) {
      ReaderThemeMode.SYSTEM -> if (systemDark) CivicDarkColorScheme else CivicLightColorScheme
      ReaderThemeMode.LIGHT -> CivicLightColorScheme
      ReaderThemeMode.DARK -> CivicDarkColorScheme
      ReaderThemeMode.GOLD -> CivicGoldReaderColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ConstitutionTypography,
    shapes = CivicShapes,
    content = content,
  )
}
