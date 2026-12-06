package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.WinCrypt
import java.nio.charset.StandardCharsets

/**
 * Tied to the signed-in Windows OS user via DPAPI with application-specific entropy so other
 * apps running under the same account cannot unwrap GRamDiskPi blobs without matching entropy.
 */
class DpapiCredentialCipher : CredentialCipher {

    override fun encrypt(plaintext: ByteArray): ByteArray =
        Crypt32Util.cryptProtectData(
            plaintext,
            ENTROPY,
            WinCrypt.CRYPTPROTECT_UI_FORBIDDEN,
            DESCRIPTION,
            null
        )

    override fun decrypt(ciphertext: ByteArray): ByteArray =
        Crypt32Util.cryptUnprotectData(
            ciphertext,
            ENTROPY,
            WinCrypt.CRYPTPROTECT_UI_FORBIDDEN,
            null
        )

    private companion object {
        val ENTROPY = "com.gramdisk.pi.dpapi.v1".toByteArray(StandardCharsets.UTF_8)
        const val DESCRIPTION = "GRamDiskPi"
    }
}
