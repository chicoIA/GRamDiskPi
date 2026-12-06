package com.drdisagree.teledrive.core.common

import java.security.SecureRandom
import java.util.UUID

/**
 * Generates RFC 9562 UUID v7 identifiers (48-bit Unix epoch ms timestamp, version 7, variant 2,
 * and 74 random bits backed by [SecureRandom]).
 */
object UuidV7 {

    private val random = SecureRandom()

    fun generate(): UUID {
        val timestampMs = System.currentTimeMillis() and 0xFFFF_FFFF_FFFFL
        val randBytes = ByteArray(10).also(random::nextBytes)

        val randA = ((randBytes[0].toInt() and 0x0F) shl 8) or (randBytes[1].toInt() and 0xFF)
        val msb = (timestampMs shl 16) or (0x7L shl 12) or randA.toLong()

        var randB = 0L
        for (i in 2 until 10) {
            randB = (randB shl 8) or (randBytes[i].toLong() and 0xFFL)
        }
        val lsb = (randB and 0x3FFF_FFFF_FFFF_FFFFL) or Long.MIN_VALUE

        return UUID(msb, lsb)
    }

    fun generateString(): String = generate().toString()

    fun generateCompact(): String = generate().toString().replace("-", "")
}
