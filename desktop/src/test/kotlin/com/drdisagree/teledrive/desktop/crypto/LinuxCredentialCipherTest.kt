package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.files.AppStoragePaths
import java.io.File
import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LinuxCredentialCipherTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun newPaths(): AppStoragePaths = object : AppStoragePaths {
        private val root = tempFolder.newFolder()
        override val filesDir: File = File(root, "files").apply { mkdirs() }
        override val cacheDir: File = File(root, "cache").apply { mkdirs() }
        override val externalCacheDir: File? = null
        override val externalStorageRoot: File? = null
    }

    private fun masterKeyFile(paths: AppStoragePaths): File =
        File(File(paths.filesDir, "keys"), "master.key")

    @Test
    fun usesSecretServiceWhenAvailableWithoutWritingDiskKey() {
        val paths = newPaths()
        val store = FakeKeychainStore()
        val first = LinuxCredentialCipher(store, LocalKeyCredentialCipher(paths))
        val plaintext = "linux-keyring-secret".toByteArray()

        val sealed = first.encrypt(plaintext)
        assertFalse(sealed.contentEquals(plaintext))
        assertFalse(masterKeyFile(paths).exists())

        val second = LinuxCredentialCipher(store, LocalKeyCredentialCipher(paths))
        assertArrayEquals(plaintext, second.decrypt(sealed))
    }

    @Test
    fun fallsBackToLocalKeyWhenSecretServiceUnavailable() {
        val paths = newPaths()
        val unavailable = UnavailableKeychainStore()
        val first = LinuxCredentialCipher(unavailable, LocalKeyCredentialCipher(paths))
        val plaintext = "headless-linux-secret".toByteArray()

        val sealed = first.encrypt(plaintext)
        assertTrue(masterKeyFile(paths).isFile)

        val second = LinuxCredentialCipher(unavailable, LocalKeyCredentialCipher(paths))
        assertArrayEquals(plaintext, second.decrypt(sealed))
    }

    @Test
    fun preservesExistingOnDiskKeyEvenWhenKeyringLaterBecomesAvailable() {
        val paths = newPaths()
        val local = LocalKeyCredentialCipher(paths)
        val plaintext = "legacy-disk-key-secret".toByteArray()
        val sealed = local.encrypt(plaintext)
        assertTrue(masterKeyFile(paths).isFile)

        val store = FakeKeychainStore()
        val cipher = LinuxCredentialCipher(store, LocalKeyCredentialCipher(paths))
        assertArrayEquals(plaintext, cipher.decrypt(sealed))
        assertNull(store.read("com.gramdisk.pi.master-key", "master-key"))
    }

    @Test
    fun clearKeyWipesBothKeyringAndDiskKey() {
        val paths = newPaths()
        val store = FakeKeychainStore()
        val cipher = LinuxCredentialCipher(store, LocalKeyCredentialCipher(paths))
        val sealedBeforeWipe = cipher.encrypt("before-wipe".toByteArray())

        // Also seed a disk key to prove clearKey removes both stores cleanly.
        val diskKey = masterKeyFile(paths)
        diskKey.parentFile?.mkdirs()
        diskKey.writeBytes(ByteArray(32) { 7 })
        assertTrue(diskKey.exists())

        cipher.clearKey()
        assertNull(store.read("com.gramdisk.pi.master-key", "master-key"))
        assertFalse(diskKey.exists())

        val sealedAfterWipe = cipher.encrypt("after-wipe".toByteArray())
        assertArrayEquals("after-wipe".toByteArray(), cipher.decrypt(sealedAfterWipe))
        assertFalse(runCatching { cipher.decrypt(sealedBeforeWipe) }.isSuccess)
    }

    @Test(expected = GeneralSecurityException::class)
    fun corruptedCiphertextPropagatesCryptoFailureInsteadOfFallingBack() {
        val paths = newPaths()
        val store = FakeKeychainStore()
        val cipher = LinuxCredentialCipher(store, LocalKeyCredentialCipher(paths))
        val sealed = cipher.encrypt("tamper-test".toByteArray())
        sealed[sealed.lastIndex] = (sealed.last().toInt() xor 0xFF).toByte()

        cipher.decrypt(sealed)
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

    private class UnavailableKeychainStore : KeychainStore {
        override fun read(service: String, account: String): ByteArray? {
            error("Cannot autolaunch D-Bus without X11 \$DISPLAY")
        }

        override fun write(service: String, account: String, secret: ByteArray) {
            error("Cannot autolaunch D-Bus without X11 \$DISPLAY")
        }

        override fun delete(service: String, account: String) {
            error("Cannot autolaunch D-Bus without X11 \$DISPLAY")
        }
    }
}
