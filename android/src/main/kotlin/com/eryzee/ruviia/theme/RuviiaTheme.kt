package com.eryzee.ruviia.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Tokens.Colors.Light.primary,
    onPrimary = Tokens.Colors.Light.onPrimary,
    secondary = Tokens.Colors.Light.secondary,
    onSecondary = Tokens.Colors.Light.onSecondary,
    background = Tokens.Colors.Light.background,
    onBackground = Tokens.Colors.Light.onBackground,
    surface = Tokens.Colors.Light.surface,
    onSurface = Tokens.Colors.Light.onSurface,
    surfaceVariant = Tokens.Colors.Light.surfaceVariant,
    onSurfaceVariant = Tokens.Colors.Light.onSurfaceVariant,
    error = Tokens.Colors.Light.error,
    onError = Tokens.Colors.Light.onError,
    outline = Tokens.Colors.Light.outline,
    outlineVariant = Tokens.Colors.Light.lineSubtle,
    primaryContainer = Tokens.Colors.Light.accentSoft,
    onPrimaryContainer = Tokens.Colors.Light.onSurface,
    surfaceContainerLowest = Tokens.Colors.Light.raised,
    surfaceContainerLow = Tokens.Colors.Light.background,
    surfaceContainer = Tokens.Colors.Light.field,
    surfaceContainerHigh = Tokens.Colors.Light.fieldRaised,
    surfaceContainerHighest = Tokens.Colors.Light.canvas,
)

private val DarkColors = darkColorScheme(
    primary = Tokens.Colors.Dark.primary,
    onPrimary = Tokens.Colors.Dark.onPrimary,
    secondary = Tokens.Colors.Dark.secondary,
    onSecondary = Tokens.Colors.Dark.onSecondary,
    background = Tokens.Colors.Dark.background,
    onBackground = Tokens.Colors.Dark.onBackground,
    surface = Tokens.Colors.Dark.surface,
    onSurface = Tokens.Colors.Dark.onSurface,
    surfaceVariant = Tokens.Colors.Dark.surfaceVariant,
    onSurfaceVariant = Tokens.Colors.Dark.onSurfaceVariant,
    error = Tokens.Colors.Dark.error,
    onError = Tokens.Colors.Dark.onError,
    outline = Tokens.Colors.Dark.outline,
    outlineVariant = Tokens.Colors.Dark.lineSubtle,
    primaryContainer = Tokens.Colors.Dark.accentSoft,
    onPrimaryContainer = Tokens.Colors.Dark.onSurface,
    surfaceContainerLowest = Tokens.Colors.Dark.raised,
    surfaceContainerLow = Tokens.Colors.Dark.background,
    surfaceContainer = Tokens.Colors.Dark.field,
    surfaceContainerHigh = Tokens.Colors.Dark.fieldRaised,
    surfaceContainerHighest = Tokens.Colors.Dark.canvas,
)

private val RuviiaTypography = Typography(
    displayLarge = Tokens.Typography.display,
    headlineMedium = Tokens.Typography.headline,
    titleMedium = Tokens.Typography.title,
    bodyMedium = Tokens.Typography.body,
    bodySmall = Tokens.Typography.caption,
    labelLarge = Tokens.Typography.label,
)

private val RuviiaShapes = Shapes(
    small = RoundedCornerShape(Tokens.Radius.sm),
    medium = RoundedCornerShape(Tokens.Radius.md),
    large = RoundedCornerShape(Tokens.Radius.lg),
)

@Composable
fun RuviiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RuviiaTypography,
        shapes = RuviiaShapes,
        content = content,
    )
}
