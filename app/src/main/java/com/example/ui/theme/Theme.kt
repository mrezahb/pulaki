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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemePreference

@Immutable
data class TarazSemanticColors(
  val income: Color,
  val incomeContainer: Color,
  val expense: Color,
  val expenseContainer: Color,
  val transfer: Color,
  val transferContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val cardElevated: Color,
  val subtleBorder: Color,
  val heroStart: Color,
  val heroEnd: Color,
)

val LocalTarazColors =
  staticCompositionLocalOf {
    TarazSemanticColors(
      income = EmeraldPrimary,
      incomeContainer = EmeraldPrimary.copy(alpha = 0.14f),
      expense = CoralExpense,
      expenseContainer = CoralExpense.copy(alpha = 0.14f),
      transfer = SkyTransfer,
      transferContainer = SkyTransfer.copy(alpha = 0.14f),
      warning = AmberWarning,
      warningContainer = AmberWarning.copy(alpha = 0.15f),
      cardElevated = DarkSurfaceElevated,
      subtleBorder = DarkOutline,
      heroStart = Color(0xFF0F2438),
      heroEnd = Color(0xFF0B3B35),
    )
  }

private val DarkColors =
  darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF042219),
    primaryContainer = Color(0xFF093B2C),
    onPrimaryContainer = EmeraldSoft,
    secondary = SkyTransfer,
    onSecondary = Color(0xFF072335),
    secondaryContainer = Color(0xFF103147),
    onSecondaryContainer = SkyTransfer,
    tertiary = AmberWarning,
    onTertiary = Color(0xFF281802),
    error = CoralExpense,
    onError = Color.White,
    errorContainer = Color(0xFF471222),
    onErrorContainer = Color(0xFFFFB3C0),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E2B3D),
  )

private val LightColors =
  lightColorScheme(
    primary = EmeraldDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = SkyTransferDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = AmberWarningDark,
    onTertiary = Color.White,
    error = CoralExpenseDark,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
  )

private val TarazShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun TarazTheme(
  themePreference: ThemePreference = ThemePreference.DARK,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themePreference) {
      ThemePreference.DARK -> true
      ThemePreference.LIGHT -> false
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

  val colorScheme = if (isDark) DarkColors else LightColors
  val semanticColors =
    if (isDark) {
      TarazSemanticColors(
        income = EmeraldPrimary,
        incomeContainer = EmeraldPrimary.copy(alpha = 0.16f),
        expense = CoralExpense,
        expenseContainer = CoralExpense.copy(alpha = 0.16f),
        transfer = SkyTransfer,
        transferContainer = SkyTransfer.copy(alpha = 0.16f),
        warning = AmberWarning,
        warningContainer = AmberWarning.copy(alpha = 0.16f),
        cardElevated = DarkSurfaceElevated,
        subtleBorder = DarkOutline,
        heroStart = Color(0xFF102238),
        heroEnd = Color(0xFF0B3831),
      )
    } else {
      TarazSemanticColors(
        income = EmeraldDark,
        incomeContainer = Color(0xFFD1FAE5),
        expense = CoralExpenseDark,
        expenseContainer = Color(0xFFFFE4E6),
        transfer = SkyTransferDark,
        transferContainer = Color(0xFFE0F2FE),
        warning = AmberWarningDark,
        warningContainer = Color(0xFFFEF3C7),
        cardElevated = LightSurfaceElevated,
        subtleBorder = LightOutline,
        heroStart = Color(0xFF0F2942),
        heroEnd = Color(0xFF065F46),
      )
    }

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalTarazColors provides semanticColors,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = TarazTypography,
      shapes = TarazShapes,
      content = content,
    )
  }
}
