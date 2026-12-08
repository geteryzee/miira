package com.eryzee.ruviia.ui

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import com.eryzee.ruviia.theme.ShadowLayer
import com.eryzee.ruviia.theme.Tokens
import kotlin.math.abs

private fun blurMaskFilterOrNull(blurPx: Float): BlurMaskFilter? {
    if (blurPx <= 0f) return null
    val sigma = blurPx * 0.5f
    val blurRadius = ((sigma - 0.5f) / 0.57735f).coerceAtLeast(0.5f)
    return BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
}

/**
 * Renderer shadow berlapis CSS untuk Compose.
 *
 * Drop shadow (`inset = false`) digambar di belakang seluruh konten melalui
 * [drawBehind]. Inset shadow (`inset = true`) digambar di atas latar tapi di
 * bawah konten melalui [drawWithContent], sebelum `drawContent()`.
 *
 * Setiap lapisan digambar terpisah sesuai urutan token: `offsetX/offsetY`
 * memindahkan siluet, `spread` memperbesar/perkecil siluet, dan `color`
 * menentukan warna/alpha. Lapisan yang lebih besar (di CSS paling bawah)
 * digambar lebih dulu sehingga lapisan teratas menutupi sisinya.
 */
fun Modifier.dropShadow(layers: List<ShadowLayer>, shape: RoundedCornerShape): Modifier =
    drawBehind {
        val dropLayers = layers.filter { !it.inset }
        if (dropLayers.isEmpty()) return@drawBehind
        val corner = shape.topStart.toPx(size, this).coerceAtMost(minOf(size.width, size.height) / 2f)
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            for (layer in dropLayers.asReversed()) {
                val offsetX = layer.offsetX.toPx()
                val offsetY = layer.offsetY.toPx()
                val spread = layer.spread.toPx()
                val left = offsetX - spread
                val top = offsetY - spread
                val right = size.width + offsetX + spread
                val bottom = size.height + offsetY + spread
                if (right <= left || bottom <= top) continue
                val radius = if (corner > 0f) (corner + spread).coerceAtLeast(0f) else 0f
                val blurPx = layer.blur.toPx()
                paint.color = layer.color.toArgb()
                paint.maskFilter = blurMaskFilterOrNull(blurPx)
                canvas.nativeCanvas.drawRoundRect(left, top, right, bottom, radius, radius, paint)
            }
        }
    }

fun Modifier.insetShadow(
    layers: List<ShadowLayer>,
    shape: RoundedCornerShape,
    insetPadding: Dp = Tokens.Spacing.zero,
): Modifier =
    drawWithContent {
        val insetLayers = layers.filter { it.inset }
        if (insetLayers.isNotEmpty()) {
            val padPx = insetPadding.toPx()
            val pLeft = padPx
            val pTop = padPx
            val pRight = size.width - padPx
            val pBottom = size.height - padPx
            if (pRight > pLeft && pBottom > pTop) {
                val outerCorner = shape.topStart.toPx(size, this)
                    .coerceAtMost(minOf(size.width, size.height) / 2f)
                val padCorner = (outerCorner - padPx)
                    .coerceAtLeast(0f)
                    .coerceAtMost(minOf(pRight - pLeft, pBottom - pTop) / 2f)
                val clipPath = Path().apply {
                    addRoundRect(pLeft, pTop, pRight, pBottom, padCorner, padCorner, Path.Direction.CW)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    native.clipPath(clipPath)
                    for (layer in insetLayers.asReversed()) {
                        val offsetX = layer.offsetX.toPx()
                        val offsetY = layer.offsetY.toPx()
                        val blurPx = layer.blur.toPx()
                        val spread = layer.spread.toPx()
                        val margin = blurPx * 2f + abs(offsetX) + abs(offsetY) + abs(spread) + 4f
                        val holeL = pLeft + offsetX + spread
                        val holeT = pTop + offsetY + spread
                        val holeR = pRight + offsetX - spread
                        val holeB = pBottom + offsetY - spread
                        val shadowPath = Path().apply {
                            fillType = Path.FillType.EVEN_ODD
                            addRect(pLeft - margin, pTop - margin, pRight + margin, pBottom + margin, Path.Direction.CW)
                            if (holeR > holeL && holeB > holeT) {
                                val holeCorner = if (padCorner > 0f) {
                                    (padCorner - spread)
                                        .coerceAtLeast(0f)
                                        .coerceAtMost(minOf(holeR - holeL, holeB - holeT) / 2f)
                                } else {
                                    0f
                                }
                                addRoundRect(holeL, holeT, holeR, holeB, holeCorner, holeCorner, Path.Direction.CW)
                            }
                        }
                        paint.color = layer.color.toArgb()
                        paint.maskFilter = blurMaskFilterOrNull(blurPx)
                        native.drawPath(shadowPath, paint)
                    }
                    native.restore()
                }
            }
        }
        drawContent()
    }