package com.eryzee.ruviia.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.eryzee.ruviia.theme.ShadowLayer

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
        val corner = shape.topStart.toPx(size, this)
        for (layer in dropLayers) {
            val spread = layer.spread.toPx()
            drawRoundRect(
                topLeft = Offset(layer.offsetX.toPx(), layer.offsetY.toPx()),
                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                cornerRadius = CornerRadius(corner + spread, corner + spread),
                color = layer.color,
            )
        }
    }

fun Modifier.insetShadow(layers: List<ShadowLayer>, shape: RoundedCornerShape): Modifier =
    drawWithContent {
        val insetLayers = layers.filter { it.inset }
        if (insetLayers.isNotEmpty()) {
            val corner = shape.topStart.toPx(size, this)
            val shapePath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, size.width, size.height),
                        topLeft = CornerRadius(corner, corner),
                        topRight = CornerRadius(corner, corner),
                        bottomLeft = CornerRadius(corner, corner),
                        bottomRight = CornerRadius(corner, corner),
                    ),
                )
            }
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.clipPath(shapePath)
                for (layer in insetLayers) {
                    val spread = layer.spread.toPx()
                    val depth = (layer.blur.toPx() * 2f + 1f).coerceAtLeast(1f) + spread
                    drawRect(
                        topLeft = Offset(layer.offsetX.toPx(), layer.offsetY.toPx()),
                        size = Size(size.width + spread * 2f, depth),
                        color = layer.color,
                    )
                }
                canvas.restore()
            }
        }
        drawContent()
    }