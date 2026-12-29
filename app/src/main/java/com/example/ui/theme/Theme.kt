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
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerColors(
    val income: Color,
    val incomeContainer: Color,
    val onIncomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val gold: Color,
    val goldContainer: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
)

private val LightLedgerColors = LedgerColors(
    income = EmeraldPrimary,
    incomeContainer = EmeraldContainer,
    onIncomeContainer = EmeraldOnContainer,
    expense = TerracottaSecondary,
    expenseContainer = TerracottaContainer,
    onExpenseContainer = TerracottaOnContainer,
    gold = BrassTertiary,
    goldContainer = BrassContainer,
    cardBorder = WarmBorder,
    heroStart = Color(0xFF104332),
    heroEnd = Color(0xFF1B644A),
    onHero = Color(0xFFF7F5F0),
    onHeroMuted = Color(0xFFC3DFD3),
)

private val DarkLedgerColors = LedgerColors(
    income = EmeraldPrimaryDark,
    incomeContainer = EmeraldContainerDark,
    onIncomeContainer = EmeraldOnContainerDark,
    expense = TerracottaSecondaryDark,
    expenseContainer = TerracottaContainerDark,
    onExpenseContainer = TerracottaOnContainerDark,
    gold = BrassTertiaryDark,
    goldContainer = BrassContainerDark,
    cardBorder = ObsidianBorder,
    heroStart = Color(0xFF123629),
    heroEnd = Color(0xFF1D4E3B),
    onHero = Color(0xFFF2F7F4),
    onHeroMuted = Color(0xFFAAD2C0),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = BrassTertiary,
    onTertiary = BrassOnTertiary,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = BrassOnContainer,
    background = AlabasterBackground,
    onBackground = InkCharcoal,
    surface = AlabasterSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SoftLinenSurface,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = CardSurface,
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = CardSurface,
    surfaceContainerHigh = SoftLinenSurface,
    surfaceContainerHighest = Color(0xFFE6E1D6),
    outline = WarmBorder,
    outlineVariant = Color(0xFFECE7DC),
    error = TerracottaSecondary,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = TerracottaOnSecondaryDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = TerracottaOnContainerDark,
    tertiary = BrassTertiaryDark,
    onTertiary = BrassOnTertiaryDark,
    tertiaryContainer = BrassContainerDark,
    onTertiaryContainer = BrassOnContainerDark,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSoftSurface,
    onSurfaceVariant = SoftMossText,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCardSurface,
    surfaceContainerHigh = ObsidianSoftSurface,
    surfaceContainerHighest = Color(0xFF2B3A32),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF24322B),
    error = TerracottaSecondaryDark,
    onError = TerracottaOnSecondaryDark,
)

val DayLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object DayLedgerThemeTokens {
    val ledgerColors: LedgerColors
        @Composable get() = LocalLedgerColors.current
}

@Composable
fun DayLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DayLedgerTypography,
            shapes = DayLedgerShapes,
            content = content
        )
    }
}
