package com.eryzee.ruviia.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
)

private val RuviiaTypography = Typography(
    displayLarge = Tokens.Typography.display,
    headlineMedium = Tokens.Typography.headline,
    titleMedium = Tokens.Typography.title,
    bodyMedium = Tokens.Typography.body,
    labelLarge = Tokens.Typography.label,
)

@Composable
fun RuviiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RuviiaTypography,
        content = content,
    )
}
