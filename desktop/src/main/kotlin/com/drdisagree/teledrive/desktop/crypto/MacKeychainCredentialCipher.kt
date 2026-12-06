package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.crypto.ResettableCredentialCipher
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Protects local wrapped keys and credentials using a 256-bit AES-GCM master key stored in the
 * macOS Keychain rather than on disk.
 */
class MacKeychainCredentialCipher(
    private val store: KeychainStore,
    private val service: String = DEFAULT_SERVICE,
    private val account: String = DEFAULT_ACCOUNT
) : ResettableCredentialCipher {

    private val random = SecureRandom()
    private var cachedKey: ByteArray? = null

    @Synchronized
    private fun masterKey(): ByteArray {
        cachedKey?.let { return it }
        val stored = store.read(service, account)
        if (stored != null && stored.size == KEY_SIZE) {
            cachedKey = stored
            return stored
        }
        val fresh = ByteArray(KEY_SIZE).also(random::nextBytes)
        store.write(service, account, fresh)
        cachedKey = fresh
        return fresh
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(masterKey(), ALGORITHM),
            GCMParameterSpec(TAG_BITS, nonce)
        )
        val sealed = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(nonce.size + sealed.size).put(nonce).put(sealed).array()
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        require(ciphertext.size > NONCE_SIZE + TAG_BYTES) { "Encrypted blob too short" }
        val nonce = ciphertext.copyOfRange(0, NONCE_SIZE)
        val sealed = ciphertext.copyOfRange(NONCE_SIZE, ciphertext.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(masterKey(), ALGORITHM),
            GCMParameterSpec(TAG_BITS, nonce)
        )
        return cipher.doFinal(sealed)
    }

    @Synchronized
    override fun clearKey() {
        cachedKey?.fill(0)
        cachedKey = null
        store.delete(service, account)
    }

    private companion object {
        const val DEFAULT_SERVICE = "com.gramdisk.pi.master-key"
        const val DEFAULT_ACCOUNT = "master-key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val ALGORITHM = "AES"
        const val KEY_SIZE = 32
        const val NONCE_SIZE = 12
        const val TAG_BITS = 128
        const val TAG_BYTES = 16
    }
}
