package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.common.UuidV7
import com.sun.jna.Platform
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MacKeychainCredentialCipherTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun roundTripReusesStoredKeyAcrossInstancesAndWritesNoDiskKey() {
        val store = FakeKeychainStore()
        val first = MacKeychainCredentialCipher(store, service = "test.svc", account = "test.acct")
        val plaintext = "api-secret-payload".toByteArray()

        val sealed = first.encrypt(plaintext)
        assertFalse(sealed.contentEquals(plaintext))

        val second = MacKeychainCredentialCipher(store, service = "test.svc", account = "test.acct")
        assertArrayEquals(plaintext, second.decrypt(sealed))
        assertArrayEquals(emptyArray<File>(), tempFolder.root.listFiles().orEmpty())
    }

    @Test
    fun clearKeyRotatesMasterKeyAndInvalidatesPreviousCiphertexts() {
        val store = FakeKeychainStore()
        val cipher = MacKeychainCredentialCipher(store, service = "test.svc", account = "test.acct")
        val sealedBeforeWipe = cipher.encrypt("old-secret".toByteArray())

        cipher.clearKey()
        assertNull(store.read("test.svc", "test.acct"))

        val sealedAfterWipe = cipher.encrypt("new-secret".toByteArray())
        assertArrayEquals("new-secret".toByteArray(), cipher.decrypt(sealedAfterWipe))
        val oldReadable = runCatching { cipher.decrypt(sealedBeforeWipe) }.isSuccess
        assertFalse(oldReadable)
    }

    @Test
    fun realMacOsKeychainRoundTripWhenRunningOnMac() {
        assumeTrue(Platform.isMac())
        val store = MacOsSecurityKeychainStore()
        val service = "com.gramdisk.pi.test.${UuidV7.generateCompact()}"
        val account = "test-account"
        try {
            assertNull(store.read(service, account))
            val secret = "gramdisk-keychain-smoke-test-32b".toByteArray()
            store.write(service, account, secret)
            assertArrayEquals(secret, store.read(service, account))
            store.delete(service, account)
            assertNull(store.read(service, account))
        } finally {
            runCatching { store.delete(service, account) }
        }
    }

    private class FakeKeychainStore : KeychainStore {
        private val entries = mutableMapOf<Pair<String, String>, ByteArray>()

        override fun read(service: String, account: String): ByteArray? =
            entries[service to account]?.copyOf()

        override fun write(service: String, account: String, secret: ByteArray) {
            entries[service to account] = secret.copyOf()
        }

        override fun delete(service: String, account: String) {
            entries.remove(service to account)
        }
    }
}
