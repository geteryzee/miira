// AUTO-GENERATED oleh design/generator/generate.mjs dari design/tokens.json.
// Jangan diedit manual. Jalankan: node design/generator/generate.mjs


package com.eryzee.ruviia.theme

import com.eryzee.ruviia.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation.weight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Tokens {
    object Colors {
        object Light {
            val primary = Color(0xFF0B7A6C)
            val onPrimary = Color(0xFFFFFFFF)
            val accent = Color(0xFF0B7A6C)
            val secondary = Color(0xFF383546)
            val onSecondary = Color(0xFFFFFFFF)
            val background = Color(0xFFF2F1F7)
            val onBackground = Color(0xFF121119)
            val surface = Color(0xFFFCFBFE)
            val onSurface = Color(0xFF121119)
            val inkPrimary = Color(0xFF121119)
            val surfaceVariant = Color(0xFFE8E6F0)
            val onSurfaceVariant = Color(0xFF383546)
            val fieldRaised = Color(0xFFE8E6F0)
            val controlFace = Color(0xFFFDFCFF)
            val controlHover = Color(0xFFF3F1F9)
            val controlPressed = Color(0xFFE7E4F0)
            val thumb = Color(0xFFFDFCFF)
            val error = Color(0xFFB42A3A)
            val onError = Color(0xFFFFFFFF)
            val outline = Color(0xFF827D98)
            val canvas = Color(0xFFE5E3EE)
            val raised = Color(0xFFFCFBFE)
            val field = Color(0xFFE8E6F0)
            val lineSubtle = Color(0xFFDEDBE8)
            val lineStrong = Color(0xFF827D98)
            val inkDisabled = Color(0xFFA9A6B8)
            val accentHover = Color(0xFF096B5F)
            val accentPressed = Color(0xFF08655A)
            val focusRing = Color(0xFF0B7A6C)
            val inkSecondary = Color(0xFF383546)
            val inkTertiary = Color(0xFF57536A)
            val accentText = Color(0xFF0A6F63)
            val accentSoft = Color(0xFFD5EEE8)
            val navSelected = Color(0xFFF0F7F7)
            val success = Color(0xFF1B6E46)
            val successSoft = Color(0xFFD9EEE2)
            val warning = Color(0xFF875400)
            val warningSoft = Color(0xFFF7E8CD)
            val dangerSoft = Color(0xFFF8DDE2)
            val info = Color(0xFF2B5AA6)
            val infoSoft = Color(0xFFDDE5F7)
            val scrim = Color(0x611D1B29)
            val selection = Color(0xFFB9E3DA)
            val highlight = Color(0xE6FFFFFF)
            val sunken = Color(0xFFE8E6F0)
            val danger = Color(0xFFB42A3A)
            val onDanger = Color(0xFFFFFFFF)
            val dangerHover = Color(0xFF9F2937)
        }
        object Dark {
            val primary = Color(0xFF52D3BF)
            val onPrimary = Color(0xFF121119)
            val accent = Color(0xFF52D3BF)
            val secondary = Color(0xFFDAD8E4)
            val onSecondary = Color(0xFF1C1B25)
            val background = Color(0xFF1C1B25)
            val onBackground = Color(0xFFF8F7FC)
            val surface = Color(0xFF1C1B25)
            val onSurface = Color(0xFFF8F7FC)
            val inkPrimary = Color(0xFFF8F7FC)
            val surfaceVariant = Color(0xFF292834)
            val onSurfaceVariant = Color(0xFFDAD8E4)
            val fieldRaised = Color(0xFF33323F)
            val controlFace = Color(0xFF2C2B38)
            val controlHover = Color(0xFF353443)
            val controlPressed = Color(0xFF21202B)
            val thumb = Color(0xFFF2F1F7)
            val error = Color(0xFFFF8F9C)
            val onError = Color(0xFF2D0710)
            val outline = Color(0xFF7D7991)
            val canvas = Color(0xFF14131B)
            val raised = Color(0xFF262531)
            val field = Color(0xFF292834)
            val lineSubtle = Color(0xFF34323F)
            val lineStrong = Color(0xFF7D7991)
            val inkDisabled = Color(0xFF625F72)
            val accentHover = Color(0xFF6EDCC9)
            val accentPressed = Color(0xFF3CBBA7)
            val focusRing = Color(0xFF52D3BF)
            val inkSecondary = Color(0xFFDAD8E4)
            val inkTertiary = Color(0xFFB6B3C6)
            val accentText = Color(0xFF52D3BF)
            val accentSoft = Color(0xFF173B35)
            val navSelected = Color(0xFF173B35)
            val success = Color(0xFF71D3A0)
            val successSoft = Color(0xFF173225)
            val warning = Color(0xFFF0B65A)
            val warningSoft = Color(0xFF382A13)
            val dangerSoft = Color(0xFF3D1820)
            val info = Color(0xFF8FB6FF)
            val infoSoft = Color(0xFF18284A)
            val scrim = Color(0x99000000)
            val selection = Color(0xFF25574F)
            val highlight = Color(0x0FFFFFFF)
            val sunken = Color(0xFF12111A)
            val danger = Color(0xFFFF8F9C)
            val onDanger = Color(0xFF2D0710)
            val dangerHover = Color(0xFFFF9CA7)
        }
    }

    object FontFamilies {
        val display = FontFamily(
            Font(R.font.funnel_display, FontWeight.W600, variationSettings = FontVariation.Settings(weight(600))),
            Font(R.font.funnel_display, FontWeight.W700, variationSettings = FontVariation.Settings(weight(700)))
        )
        val text = FontFamily(
            Font(R.font.schibsted_grotesk, FontWeight.W400, variationSettings = FontVariation.Settings(weight(400))),
            Font(R.font.schibsted_grotesk, FontWeight.W500, variationSettings = FontVariation.Settings(weight(500))),
            Font(R.font.schibsted_grotesk, FontWeight.W600, variationSettings = FontVariation.Settings(weight(600))),
            Font(R.font.schibsted_grotesk, FontWeight.W700, variationSettings = FontVariation.Settings(weight(700)))
        )
        val number = FontFamily(
            Font(R.font.lato_regular, FontWeight.W400),
            Font(R.font.lato_bold, FontWeight.W700)
        )
    }

    object Typography {
        val display = TextStyle(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.W700, fontFamily = FontFamilies.display, letterSpacing = -0.025f.em)
        val figure = TextStyle(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.W700, fontFamily = FontFamilies.display, letterSpacing = -0.03f.em)
        val headline = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.W600, fontFamily = FontFamilies.text, letterSpacing = -0.015f.em)
        val title = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.W600, fontFamily = FontFamilies.text, letterSpacing = -0.005f.em)
        val body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W400, fontFamily = FontFamilies.text, letterSpacing = 0.0f.em)
        val bodyStrong = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600, fontFamily = FontFamilies.text, letterSpacing = 0.0f.em)
        val label = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.W500, fontFamily = FontFamilies.text, letterSpacing = 0.0f.em)
        val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W500, fontFamily = FontFamilies.text, letterSpacing = 0.005f.em)
        val overline = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.W600, fontFamily = FontFamilies.text, letterSpacing = 0.08f.em)
        val number = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.W400, fontFamily = FontFamilies.number, letterSpacing = 0.0f.em)
        val numberFigure = TextStyle(fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.W700, fontFamily = FontFamilies.number, letterSpacing = -0.01f.em)
        val numberTitle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.W700, fontFamily = FontFamilies.number, letterSpacing = 0.0f.em)
        val numberBody = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W400, fontFamily = FontFamilies.number, letterSpacing = 0.0f.em)
        val numberBodyStrong = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W700, fontFamily = FontFamilies.number, letterSpacing = 0.0f.em)
        val numberCaption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.W400, fontFamily = FontFamilies.number, letterSpacing = 0.005f.em)
    }

    object Spacing {
        val zero = 0.dp
        val half = 2.dp
        val xs = 4.dp
        val iconGap = 6.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val card = 20.dp
        val xl = 24.dp
        val xxl = 32.dp
        val xxxl = 48.dp
        val xxxxl = 64.dp
    }

    object Radius {
        val zero = 0.dp
        val xs = 3.dp
        val sm = 5.dp
        val md = 8.dp
        val lg = 12.dp
        val xl = 16.dp
        val full = 999.dp
        val pill = 999.dp
    }

    object Elevation {
        val level0 = 0.dp
        val level1 = 1.dp
        val level2 = 3.dp
        val level3 = 6.dp
    }

    object Shadow {
        object Light {
            val well = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 1.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.05f)),
            )
            val control = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.7f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.06f)),
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.08f)),
            )
            val controlHover = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.7f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.07f)),
                ShadowLayer(false, 0.dp, 2.dp, 4.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.1f)),
            )
            val controlPressed = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.12f)),
            )
            val accent = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.12f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 5/255f, green = 60/255f, blue = 52/255f, alpha = 0.25f)),
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 5/255f, green = 60/255f, blue = 52/255f, alpha = 0.18f)),
            )
            val accentPressed = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.25f)),
            )
            val thumb = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.1f)),
                ShadowLayer(false, 0.dp, 1.dp, 3.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.18f)),
            )
            val raised = listOf(
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.05f)),
            )
            val overlay = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.04f)),
                ShadowLayer(false, 0.dp, 8.dp, 24.dp, -6.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.18f)),
            )
            val dialog = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.04f)),
                ShadowLayer(false, 0.dp, 24.dp, 48.dp, -12.dp, Color(red = 30/255f, green = 24/255f, blue = 60/255f, alpha = 0.26f)),
            )
        }
        object Dark {
            val well = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.35f)),
            )
            val control = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.05f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.35f)),
            )
            val controlHover = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.06f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.45f)),
                ShadowLayer(false, 0.dp, 2.dp, 4.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
            )
            val controlPressed = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.45f)),
            )
            val accent = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 255/255f, green = 255/255f, blue = 255/255f, alpha = 0.25f)),
                ShadowLayer(false, 0.dp, 1.dp, 0.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.35f)),
            )
            val accentPressed = listOf(
                ShadowLayer(true, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 20/255f, blue = 16/255f, alpha = 0.35f)),
            )
            val thumb = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
                ShadowLayer(false, 0.dp, 1.dp, 3.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.5f)),
            )
            val raised = listOf(
                ShadowLayer(false, 0.dp, 1.dp, 2.dp, 0.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
            )
            val overlay = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.4f)),
                ShadowLayer(false, 0.dp, 8.dp, 24.dp, -6.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.6f)),
            )
            val dialog = listOf(
                ShadowLayer(false, 0.dp, 0.dp, 0.dp, 1.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.45f)),
                ShadowLayer(false, 0.dp, 24.dp, 48.dp, -12.dp, Color(red = 0/255f, green = 0/255f, blue = 0/255f, alpha = 0.75f)),
            )
        }
    }

    object Interaction {
        val controlSm = 28.dp
        val controlMd = 36.dp
        val controlLg = 44.dp
        val touchTargetWeb = 44.dp
        val touchTargetAndroid = 48.dp
        val targetMin = 24.dp
        val iconSm = 16.dp
        val iconMd = 20.dp
        val iconLg = 22.dp
        val strokeHairline = 1.dp
        val strokeStrong = 1.5.dp
        val focusWidth = 2.dp
        val focusOffset = 2.dp
        val menuMaxHeight = 320.dp
        val dialogWidth = 440.dp
        val dialogMargin = 32.dp
        val switchWidth = 36.dp
        val switchTrackHeight = 20.dp
        val switchThumbWidth = 20.dp
        val switchThumbHeight = 14.dp
        val switchInset = 2.dp
        val switchTravel = 10.dp
        val checkboxSize = 18.dp
        val checkboxMark = 12.dp
        val menuSideOffset = 6.dp
        val menuCollisionPadding = 8.dp
        val menuViewportPadding = 4.dp
        val selectItemMinHeight = 30.dp
        val menuItemMinHeight = 28.dp
    }

    data class EasingCurve(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

    object Motion {
        const val fastMillis = 120
        const val baseMillis = 200
        const val slowMillis = 320
        const val stretchMillis = 90
        val standard = EasingCurve(0.2f, 0f, 0f, 1f)
        val press = EasingCurve(0.3f, 0f, 0.6f, 1f)
        val sheet = EasingCurve(0.32f, 0.72f, 0f, 1f)
        val travel = 6.dp
        val rise = 8.dp
    }
}
