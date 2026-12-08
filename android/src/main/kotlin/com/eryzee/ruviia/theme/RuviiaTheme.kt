package com.eryzee.ruviia.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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

/**
 * Tema gelap saat ini. Komponen custom membaca lewat [LocalRuviiaDark] untuk
 * memilih nilai warna/shadow dari `Tokens.Colors.Dark` / `Tokens.Shadow.Dark`
 * atau versi terang.
 */
val LocalRuviiaDark: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

@Composable
fun RuviiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RuviiaTypography,
        shapes = RuviiaShapes,
        content = {
            CompositionLocalProvider(LocalRuviiaDark provides darkTheme) {
                content()
            }
        },
    )
}

/**
 * Pilih nilai berdasarkan tema saat ini. Digunakan agar komponen dapat mengakses
 * `Tokens.Colors.Dark` / `Tokens.Colors.Light` dengan type-safe tanpa variabel
 * bertipe `Any`.
 */
@Composable
fun <T> themeValue(
    light: () -> T,
    dark: () -> T,
): T {
    val isDark = LocalRuviiaDark.current
    return if (isDark) dark() else light()
}

/**
 * Kumpulan warna ruviia untuk tema saat ini. Digunakan oleh komponen custom
 * agar tidak perlu mengetahui `Tokens.Colors.Dark` vs `Tokens.Colors.Light`
 * secara langsung (keduanya bertipe `Any` jika disatukan dalam variabel).
 */
data class RuviiaColors(
    val primary: Color,
    val accent: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val inkPrimary: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val fieldRaised: Color,
    val controlFace: Color,
    val controlHover: Color,
    val controlPressed: Color,
    val thumb: Color,
    val error: Color,
    val onError: Color,
    val outline: Color,
    val canvas: Color,
    val raised: Color,
    val field: Color,
    val lineSubtle: Color,
    val lineStrong: Color,
    val inkDisabled: Color,
    val accentHover: Color,
    val accentPressed: Color,
    val focusRing: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accentText: Color,
    val accentSoft: Color,
    val navSelected: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val dangerSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val scrim: Color,
    val selection: Color,
    val highlight: Color,
    val sunken: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerHover: Color,
)

/**
 * Warna ruviia untuk tema saat ini (terang atau gelap).
 */
@Composable
fun currentColors(): RuviiaColors {
    val isDark = LocalRuviiaDark.current
    return if (isDark) {
        RuviiaColors(
            primary = Tokens.Colors.Dark.primary, accent = Tokens.Colors.Dark.accent, onPrimary = Tokens.Colors.Dark.onPrimary,
            secondary = Tokens.Colors.Dark.secondary, onSecondary = Tokens.Colors.Dark.onSecondary,
            background = Tokens.Colors.Dark.background, onBackground = Tokens.Colors.Dark.onBackground,
            surface = Tokens.Colors.Dark.surface, onSurface = Tokens.Colors.Dark.onSurface,
            inkPrimary = Tokens.Colors.Dark.inkPrimary,
            surfaceVariant = Tokens.Colors.Dark.surfaceVariant, onSurfaceVariant = Tokens.Colors.Dark.onSurfaceVariant,
            fieldRaised = Tokens.Colors.Dark.fieldRaised,
            controlFace = Tokens.Colors.Dark.controlFace, controlHover = Tokens.Colors.Dark.controlHover,
            controlPressed = Tokens.Colors.Dark.controlPressed,
            thumb = Tokens.Colors.Dark.thumb,
            error = Tokens.Colors.Dark.error, onError = Tokens.Colors.Dark.onError,
            outline = Tokens.Colors.Dark.outline,
            canvas = Tokens.Colors.Dark.canvas,
            raised = Tokens.Colors.Dark.raised,
            field = Tokens.Colors.Dark.field,
            lineSubtle = Tokens.Colors.Dark.lineSubtle, lineStrong = Tokens.Colors.Dark.lineStrong,
            inkDisabled = Tokens.Colors.Dark.inkDisabled,
            accentHover = Tokens.Colors.Dark.accentHover, accentPressed = Tokens.Colors.Dark.accentPressed,
            focusRing = Tokens.Colors.Dark.focusRing,
            inkSecondary = Tokens.Colors.Dark.inkSecondary, inkTertiary = Tokens.Colors.Dark.inkTertiary,
            accentText = Tokens.Colors.Dark.accentText, accentSoft = Tokens.Colors.Dark.accentSoft,
            navSelected = Tokens.Colors.Dark.navSelected,
            success = Tokens.Colors.Dark.success, successSoft = Tokens.Colors.Dark.successSoft,
            warning = Tokens.Colors.Dark.warning, warningSoft = Tokens.Colors.Dark.warningSoft,
            dangerSoft = Tokens.Colors.Dark.dangerSoft,
            info = Tokens.Colors.Dark.info, infoSoft = Tokens.Colors.Dark.infoSoft,
            scrim = Tokens.Colors.Dark.scrim,
            selection = Tokens.Colors.Dark.selection,
            highlight = Tokens.Colors.Dark.highlight,
            sunken = Tokens.Colors.Dark.sunken,
            danger = Tokens.Colors.Dark.danger, onDanger = Tokens.Colors.Dark.onDanger,
            dangerHover = Tokens.Colors.Dark.dangerHover,
        )
    } else {
        RuviiaColors(
            primary = Tokens.Colors.Light.primary, accent = Tokens.Colors.Light.accent, onPrimary = Tokens.Colors.Light.onPrimary,
            secondary = Tokens.Colors.Light.secondary, onSecondary = Tokens.Colors.Light.onSecondary,
            background = Tokens.Colors.Light.background, onBackground = Tokens.Colors.Light.onBackground,
            surface = Tokens.Colors.Light.surface, onSurface = Tokens.Colors.Light.onSurface,
            inkPrimary = Tokens.Colors.Light.inkPrimary,
            surfaceVariant = Tokens.Colors.Light.surfaceVariant, onSurfaceVariant = Tokens.Colors.Light.onSurfaceVariant,
            fieldRaised = Tokens.Colors.Light.fieldRaised,
            controlFace = Tokens.Colors.Light.controlFace, controlHover = Tokens.Colors.Light.controlHover,
            controlPressed = Tokens.Colors.Light.controlPressed,
            thumb = Tokens.Colors.Light.thumb,
            error = Tokens.Colors.Light.error, onError = Tokens.Colors.Light.onError,
            outline = Tokens.Colors.Light.outline,
            canvas = Tokens.Colors.Light.canvas,
            raised = Tokens.Colors.Light.raised,
            field = Tokens.Colors.Light.field,
            lineSubtle = Tokens.Colors.Light.lineSubtle, lineStrong = Tokens.Colors.Light.lineStrong,
            inkDisabled = Tokens.Colors.Light.inkDisabled,
            accentHover = Tokens.Colors.Light.accentHover, accentPressed = Tokens.Colors.Light.accentPressed,
            focusRing = Tokens.Colors.Light.focusRing,
            inkSecondary = Tokens.Colors.Light.inkSecondary, inkTertiary = Tokens.Colors.Light.inkTertiary,
            accentText = Tokens.Colors.Light.accentText, accentSoft = Tokens.Colors.Light.accentSoft,
            navSelected = Tokens.Colors.Light.navSelected,
            success = Tokens.Colors.Light.success, successSoft = Tokens.Colors.Light.successSoft,
            warning = Tokens.Colors.Light.warning, warningSoft = Tokens.Colors.Light.warningSoft,
            dangerSoft = Tokens.Colors.Light.dangerSoft,
            info = Tokens.Colors.Light.info, infoSoft = Tokens.Colors.Light.infoSoft,
            scrim = Tokens.Colors.Light.scrim,
            selection = Tokens.Colors.Light.selection,
            highlight = Tokens.Colors.Light.highlight,
            sunken = Tokens.Colors.Light.sunken,
            danger = Tokens.Colors.Light.danger, onDanger = Tokens.Colors.Light.onDanger,
            dangerHover = Tokens.Colors.Light.dangerHover,
        )
    }
}

/**
 * Shadow ruviia untuk tema saat ini (terang atau gelap).
 */
data class RuviiaShadows(
    val well: List<ShadowLayer>,
    val control: List<ShadowLayer>,
    val controlHover: List<ShadowLayer>,
    val controlPressed: List<ShadowLayer>,
    val accent: List<ShadowLayer>,
    val accentPressed: List<ShadowLayer>,
    val thumb: List<ShadowLayer>,
    val raised: List<ShadowLayer>,
    val overlay: List<ShadowLayer>,
    val dialog: List<ShadowLayer>,
)

@Composable
fun currentShadows(): RuviiaShadows {
    val isDark = LocalRuviiaDark.current
    return if (isDark) {
        RuviiaShadows(
            well = Tokens.Shadow.Dark.well,
            control = Tokens.Shadow.Dark.control,
            controlHover = Tokens.Shadow.Dark.controlHover,
            controlPressed = Tokens.Shadow.Dark.controlPressed,
            accent = Tokens.Shadow.Dark.accent,
            accentPressed = Tokens.Shadow.Dark.accentPressed,
            thumb = Tokens.Shadow.Dark.thumb,
            raised = Tokens.Shadow.Dark.raised,
            overlay = Tokens.Shadow.Dark.overlay,
            dialog = Tokens.Shadow.Dark.dialog,
        )
    } else {
        RuviiaShadows(
            well = Tokens.Shadow.Light.well,
            control = Tokens.Shadow.Light.control,
            controlHover = Tokens.Shadow.Light.controlHover,
            controlPressed = Tokens.Shadow.Light.controlPressed,
            accent = Tokens.Shadow.Light.accent,
            accentPressed = Tokens.Shadow.Light.accentPressed,
            thumb = Tokens.Shadow.Light.thumb,
            raised = Tokens.Shadow.Light.raised,
            overlay = Tokens.Shadow.Light.overlay,
            dialog = Tokens.Shadow.Light.dialog,
        )
    }
}
