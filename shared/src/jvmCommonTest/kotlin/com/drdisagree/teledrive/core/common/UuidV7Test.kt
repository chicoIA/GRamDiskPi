package com.drdisagree.teledrive.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidV7Test {

    @Test
    fun generatedUuidConformsToRfc9562V7() {
        val beforeMs = System.currentTimeMillis()
        val uuid = UuidV7.generate()
        val afterMs = System.currentTimeMillis()

        assertEquals(7, uuid.version())
        assertEquals(2, uuid.variant())

        val embeddedMs = uuid.mostSignificantBits ushr 16
        assertTrue("Expected $embeddedMs in [$beforeMs, $afterMs]", embeddedMs in beforeMs..afterMs)
    }

    @Test
    fun compactFormatHas32HexCharactersAndValuesAreUnique() {
        val compact = UuidV7.generateCompact()
        assertEquals(32, compact.length)
        assertTrue(compact.all { it in '0'..'9' || it in 'a'..'f' })

        val seen = HashSet<String>(1000)
        repeat(1000) {
            assertTrue(seen.add(UuidV7.generateString()))
        }
    }
}
