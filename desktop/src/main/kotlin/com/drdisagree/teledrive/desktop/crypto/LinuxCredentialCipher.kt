package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.ResettableCredentialCipher
import java.security.GeneralSecurityException

/**
 * Protects Linux credentials using the desktop Secret Service keyring when available, falling
 * back cleanly to an owner-only `0600` local key in headless or minimal environments (and preserving
 * decryption when an existing `master.key` is already on disk).
 */
class LinuxCredentialCipher(
    private val keychainStore: KeychainStore,
    private val fallbackCipher: LocalKeyCredentialCipher,
    private val service: String = DEFAULT_SERVICE,
    private val account: String = DEFAULT_ACCOUNT
) : ResettableCredentialCipher {

    private var keyringCipher: MacKeychainCredentialCipher? = null
    private var useFallback = false

    @Synchronized
    private fun activeKeyringCipher(): MacKeychainCredentialCipher =
        keyringCipher ?: MacKeychainCredentialCipher(keychainStore, service, account).also {
            keyringCipher = it
        }

    @Synchronized
    override fun encrypt(plaintext: ByteArray): ByteArray {
        if (useFallback || fallbackCipher.hasKeyOnDisk()) {
            useFallback = true
            return fallbackCipher.encrypt(plaintext)
        }
        return try {
            activeKeyringCipher().encrypt(plaintext)
        } catch (e: Exception) {
            if (e is GeneralSecurityException || e is IllegalArgumentException) throw e
            SafeLog.w(TAG, "Linux Secret Service unavailable; falling back to 0600 local master key", e)
            useFallback = true
            fallbackCipher.encrypt(plaintext)
        }
    }

    @Synchronized
    override fun decrypt(ciphertext: ByteArray): ByteArray {
        if (useFallback || fallbackCipher.hasKeyOnDisk()) {
            useFallback = true
            return fallbackCipher.decrypt(ciphertext)
        }
        return try {
            activeKeyringCipher().decrypt(ciphertext)
        } catch (e: Exception) {
            if (e is GeneralSecurityException || e is IllegalArgumentException) throw e
            if (fallbackCipher.hasKeyOnDisk()) {
                SafeLog.w(TAG, "Linux Secret Service unavailable; falling back to 0600 local master key", e)
                useFallback = true
                return fallbackCipher.decrypt(ciphertext)
            }
            throw e
        }
    }

    @Synchronized
    override fun clearKey() {
        runCatching { keyringCipher?.clearKey() ?: keychainStore.delete(service, account) }
        runCatching { fallbackCipher.clearKey() }
        keyringCipher = null
        useFallback = false
    }

    private companion object {
        const val TAG = "LinuxCredentialCipher"
        const val DEFAULT_SERVICE = "com.gramdisk.pi.master-key"
        const val DEFAULT_ACCOUNT = "master-key"
    }
}
