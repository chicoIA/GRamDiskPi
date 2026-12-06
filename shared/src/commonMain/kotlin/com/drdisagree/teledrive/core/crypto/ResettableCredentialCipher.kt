package com.drdisagree.teledrive.core.crypto

/**
 * A [CredentialCipher] backed by a persistent platform secret (such as the macOS Keychain) that
 * must be cleared when local session state is wiped.
 */
interface ResettableCredentialCipher : CredentialCipher {

    fun clearKey()
}
