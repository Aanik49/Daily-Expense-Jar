package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = TerracottaSecondary,
    onSecondary = OnTerracottaSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = AmberTertiary,
    onTertiary = OnAmberTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = IvoryBackground,
    onBackground = OnIvoryBackground,
    surface = AlabasterSurface,
    onSurface = OnIvoryBackground,
    surfaceVariant = SoftSandSurfaceVariant,
    onSurfaceVariant = OnSurfaceMuted,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = SoftErrorLight,
    onError = OnSoftErrorLight,
    errorContainer = SoftErrorContainerLight,
    onErrorContainer = OnSoftErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = OnMintPrimaryDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = OnMintContainerDark,
    secondary = ClaySecondaryDark,
    onSecondary = OnClaySecondaryDark,
    secondaryContainer = ClayContainerDark,
    onSecondaryContainer = OnClayContainerDark,
    tertiary = GoldTertiaryDark,
    onTertiary = OnGoldTertiaryDark,
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainerDark,
    background = PineInkBackgroundDark,
    onBackground = OnPineInkDark,
    surface = PineSlateSurfaceDark,
    onSurface = OnPineInkDark,
    surfaceVariant = PineSurfaceVariantDark,
    onSurfaceVariant = OnSurfaceMutedDark,
    outline = PineOutlineDark,
    outlineVariant = PineOutlineVariantDark,
    error = SoftErrorDark,
    onError = OnSoftErrorDark,
    errorContainer = SoftErrorContainerDark,
    onErrorContainer = OnSoftErrorContainerDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

data class BudgetSemanticColors(
    val safe: Color,
    val caution: Color,
    val alert: Color
)

val LocalBudgetColors = staticCompositionLocalOf {
    BudgetSemanticColors(
        safe = BudgetSafeGreen,
        caution = BudgetCautionAmber,
        alert = BudgetAlertCoral
    )
}

@Composable
fun DailyExpenseJarTheme(
    themeMode: String = "system",
    isBangla: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val budgetColors = if (darkTheme) {
        BudgetSemanticColors(BudgetSafeGreenDark, BudgetCautionAmberDark, BudgetAlertCoralDark)
    } else {
        BudgetSemanticColors(BudgetSafeGreen, BudgetCautionAmber, BudgetAlertCoral)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalBudgetColors provides budgetColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isBangla),
            shapes = AppShapes,
            content = content
        )
    }
}
