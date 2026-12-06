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
            val primary = Color(0xFF1F6F43)
            val onPrimary = Color(0xFFFFFFFF)
            val secondary = Color(0xFF4F6354)
            val onSecondary = Color(0xFFFFFFFF)
            val background = Color(0xFFFBFDF7)
            val onBackground = Color(0xFF1A1C19)
            val surface = Color(0xFFFBFDF7)
            val onSurface = Color(0xFF1A1C19)
            val surfaceVariant = Color(0xFFDDE5DA)
            val onSurfaceVariant = Color(0xFF414942)
            val error = Color(0xFFB3261E)
            val onError = Color(0xFFFFFFFF)
            val outline = Color(0xFF717971)
        }
        object Dark {
            val primary = Color(0xFF7BD88F)
            val onPrimary = Color(0xFF00391D)
            val secondary = Color(0xFFB6CCB9)
            val onSecondary = Color(0xFF223527)
            val background = Color(0xFF11140F)
            val onBackground = Color(0xFFE2E3DD)
            val surface = Color(0xFF11140F)
            val onSurface = Color(0xFFE2E3DD)
            val surfaceVariant = Color(0xFF414942)
            val onSurfaceVariant = Color(0xFFC1C9BF)
            val error = Color(0xFFF2B8B5)
            val onError = Color(0xFF601410)
            val outline = Color(0xFF8B938A)
        }
    }

    object Typography {
        val display = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.W700)
        val headline = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.W700)
        val title = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.W600)
        val body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.W400)
        val label = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.W500)
    }

    object Spacing {
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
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
