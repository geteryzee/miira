package com.eryzee.ruviia.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * Satu lapisan shadow CSS yang diterjemahkan ke Compose.
 *
 * `inset = true`  → bayangan di dalam kontur (digambar di atas latar, di bawah konten).
 * `inset = false` → drop shadow di luar kontur (digambar di belakang latar).
 *
 * `spread` memperkecil/perbesar siluet sebelum blur diterapkan, sama seperti CSS.
 */
data class ShadowLayer(
    val inset: Boolean,
    val offsetX: Dp,
    val offsetY: Dp,
    val blur: Dp,
    val spread: Dp,
    val color: Color,
)
