package com.eryzee.ruviia.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

internal object RupiahDigitGroupingTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val grouped = buildString {
            digits.forEachIndexed { index, digit ->
                append(digit)
                val digitsAfter = digits.length - index - 1
                if (digitsAfter > 0 && digitsAfter % 3 == 0) append('.')
            }
        }

        return TransformedText(
            AnnotatedString(grouped),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int {
                    val boundedOffset = offset.coerceIn(0, digits.length)
                    val separators = (1..boundedOffset).count { position ->
                        position < digits.length && (digits.length - position) % 3 == 0
                    }
                    return boundedOffset + separators
                }

                override fun transformedToOriginal(offset: Int): Int {
                    val boundedOffset = offset.coerceIn(0, grouped.length)
                    return grouped.take(boundedOffset).count(Char::isDigit)
                }
            },
        )
    }
}
