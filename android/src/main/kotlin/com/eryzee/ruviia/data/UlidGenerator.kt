package com.eryzee.ruviia.data

import java.math.BigInteger
import java.security.SecureRandom

internal class UlidGenerator(
    private val random: SecureRandom = SecureRandom(),
) {
    fun next(timestampMillis: Long = System.currentTimeMillis()): String {
        require(timestampMillis in 0..0xFFFFFFFFFFFFL) { "Waktu ULID di luar rentang." }
        val bytes = ByteArray(16)
        for (index in 5 downTo 0) {
            bytes[index] = (timestampMillis ushr ((5 - index) * 8)).toByte()
        }
        val randomBytes = ByteArray(10)
        random.nextBytes(randomBytes)
        randomBytes.copyInto(bytes, destinationOffset = 6)

        var value = BigInteger(1, bytes)
        val output = CharArray(26)
        for (index in output.lastIndex downTo 0) {
            val division = value.divideAndRemainder(base)
            output[index] = alphabet[division[1].toInt()]
            value = division[0]
        }
        return output.concatToString()
    }

    private companion object {
        const val alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
        val base = BigInteger.valueOf(32L)
    }
}
