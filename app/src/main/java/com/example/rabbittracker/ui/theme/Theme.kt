package com.example.rabbittracker.ui.theme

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

val RabbitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),   // habit chips / compact controls
    medium = RoundedCornerShape(24.dp),  // cards
    large = RoundedCornerShape(24.dp),   // cards
    extraLarge = RoundedCornerShape(24.dp) // dialogs / sheets
)

fun lightColorSchemeForAccent(accent: String): androidx.compose.material3.ColorScheme {
    val primary = getLightPrimary(accent)
    return lightColorScheme(
        primary = primary,
        onPrimary = onAccentFor(primary),
        primaryContainer = getLightPrimaryContainer(accent),
        onPrimaryContainer = if (accent == "Carrot") Color(0xFF7A2E1A) else primary,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = CardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SubtleFillLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = CardLight,
    outline = CheckboxBorderLight,
    outlineVariant = SubtleBorderLight,
    error = ErrorLight,
    onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
}

fun darkColorSchemeForAccent(accent: String): androidx.compose.material3.ColorScheme {
    val primary = getDarkPrimary(accent)
    return darkColorScheme(
        primary = primary,
        onPrimary = onAccentFor(primary),
        primaryContainer = getDarkPrimaryContainer(accent),
    onPrimaryContainer = PrimaryTextDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = CardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SubtleFillDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = CardDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = CardDark,
    outline = CheckboxBorderDark,
    outlineVariant = SubtleBorderDark,
    error = ErrorDark,
    onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
}

@Composable
fun RabbitTrackerTheme(
    themeMode: String = "system",
    accentColor: String = "Carrot",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) {
        darkColorSchemeForAccent(accentColor)
    } else {
        lightColorSchemeForAccent(accentColor)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val tokens = if (darkTheme) {
        DarkRabbitColors.copy(
            accent = colorScheme.primary,
            onAccent = colorScheme.onPrimary,
            navSelectedContent = colorScheme.primary
        )
    } else {
        LightRabbitColors.copy(
            accent = colorScheme.primary,
            onAccent = colorScheme.onPrimary,
            navSelectedContent = colorScheme.primary
        )
    }

    CompositionLocalProvider(LocalRabbitColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RabbitShapes,
            content = content
        )
    }
}
