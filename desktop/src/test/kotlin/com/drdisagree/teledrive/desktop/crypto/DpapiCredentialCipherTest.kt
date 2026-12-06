package com.drdisagree.teledrive.desktop.crypto

import com.sun.jna.Platform
import com.sun.jna.platform.win32.Crypt32Util
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

class DpapiCredentialCipherTest {

    @Test
    fun dpapiRoundTripSucceedsAndRequiresAppEntropyWhenRunningOnWindows() {
        assumeTrue(Platform.isWindows())
        val cipher = DpapiCredentialCipher()
        val plaintext = "gramdisk-windows-dpapi-secret".toByteArray()

        val sealed = cipher.encrypt(plaintext)
        assertFalse(sealed.contentEquals(plaintext))
        assertArrayEquals(plaintext, cipher.decrypt(sealed))

        val unwrappedWithoutEntropy = runCatching { Crypt32Util.cryptUnprotectData(sealed) }.isSuccess
        assertFalse(unwrappedWithoutEntropy)
    }
}
