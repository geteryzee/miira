// AUTO-GENERATED oleh design/generator/generate.mjs dari design/tokens.json.
// Jangan diedit manual. Jalankan: node design/generator/generate.mjs

package com.eryzee.ruviia.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Tokens {
    object Colors {
        object Light {
            val primary = Color(0xFF0B7A6C)
            val onPrimary = Color(0xFFFFFFFF)
            val secondary = Color(0xFF383546)
            val onSecondary = Color(0xFFFFFFFF)
            val background = Color(0xFFF2F1F7)
            val onBackground = Color(0xFF121119)
            val surface = Color(0xFFFCFBFE)
            val onSurface = Color(0xFF121119)
            val surfaceVariant = Color(0xFFE8E6F0)
            val onSurfaceVariant = Color(0xFF383546)
            val error = Color(0xFFB42A3A)
            val onError = Color(0xFFFFFFFF)
            val outline = Color(0xFF827D98)
            val canvas = Color(0xFFE5E3EE)
            val raised = Color(0xFFFCFBFE)
            val field = Color(0xFFE8E6F0)
            val lineSubtle = Color(0xFFDEDBE8)
            val lineStrong = Color(0xFF827D98)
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
        }
        object Dark {
            val primary = Color(0xFF52D3BF)
            val onPrimary = Color(0xFF121119)
            val secondary = Color(0xFFDAD8E4)
            val onSecondary = Color(0xFF1C1B25)
            val background = Color(0xFF1C1B25)
            val onBackground = Color(0xFFF8F7FC)
            val surface = Color(0xFF1C1B25)
            val onSurface = Color(0xFFF8F7FC)
            val surfaceVariant = Color(0xFF292834)
            val onSurfaceVariant = Color(0xFFDAD8E4)
            val error = Color(0xFFFF8F9C)
            val onError = Color(0xFF2D0710)
            val outline = Color(0xFF7D7991)
            val canvas = Color(0xFF14131B)
            val raised = Color(0xFF262531)
            val field = Color(0xFF292834)
            val lineSubtle = Color(0xFF34323F)
            val lineStrong = Color(0xFF7D7991)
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
        }
    }

    object Typography {
        val display = TextStyle(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.W700)
        val headline = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.W700)
        val title = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.W600)
        val body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.W400)
        val label = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W500)
    }

    object Spacing {
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 12.dp
        val xl = 24.dp
        val xxl = 32.dp
    }

    object Radius {
        val sm = 4.dp
        val md = 8.dp
        val lg = 16.dp
        val full = 999.dp
    }

    object Elevation {
        val level0 = 0.dp
        val level1 = 1.dp
        val level2 = 3.dp
        val level3 = 6.dp
    }
}
