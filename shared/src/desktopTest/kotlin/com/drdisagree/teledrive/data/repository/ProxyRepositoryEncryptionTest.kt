package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.core.common.UuidV7
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import com.drdisagree.teledrive.core.dispatchers.DefaultDispatcherProvider
import com.drdisagree.teledrive.core.proxy.ProxyProbe
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.telegram.TelegramProxy
import com.drdisagree.teledrive.core.telegram.TelegramProxyType
import com.drdisagree.teledrive.data.local.dao.ProxyDao
import com.drdisagree.teledrive.data.local.entity.ProxyEntity
import com.drdisagree.teledrive.domain.model.ProxyServer
import com.drdisagree.teledrive.domain.model.UserPreferences
import com.drdisagree.teledrive.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyRepositoryEncryptionTest {

    private val xorCipher = object : CredentialCipher {
        override fun encrypt(plaintext: ByteArray): ByteArray =
            plaintext.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()

        override fun decrypt(ciphertext: ByteArray): ByteArray =
            ciphertext.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    }

    @Test
    fun savedProxySecretsAreEncryptedAtRestAndDecryptedOnRead() = runBlocking {
        val dao = InMemoryProxyDao()
        val settings = FakeSettings(UserPreferences())
        val telegram = object : TelegramClient by unused() {
            override suspend fun applyProxy(proxy: TelegramProxy?) = Unit
            override suspend fun reconnect() = Unit
        }
        val repo = ProxyRepositoryImpl(
            dao,
            settings,
            telegram,
            ProxyProbe(DefaultDispatcherProvider()),
            xorCipher
        )

        val id = UuidV7.generateString()
        val rawPassword = "super-secret-password"
        val rawSecret = "dd00112233445566778899aabbccddeeff"

        repo.save(
            ProxyServer(
                id = id,
                label = "Private Proxy",
                type = TelegramProxyType.MTPROTO,
                host = "proxy.example.com",
                port = 443,
                username = "user1",
                password = rawPassword,
                secret = rawSecret,
                isActive = false
            )
        )

        val stored = dao.byId(id)
        assertNotNull(stored)
        val storedPassword = stored!!.password!!
        val storedSecret = stored.secret!!
        assertTrue(storedPassword.startsWith("enc1:"))
        assertTrue(storedSecret.startsWith("enc1:"))
        assertFalse(storedPassword.contains(rawPassword))
        assertFalse(storedSecret.contains(rawSecret))

        val loaded = repo.observeProxies().first().single()
        assertEquals(rawPassword, loaded.password)
        assertEquals(rawSecret, loaded.secret)
    }

    @Test
    fun legacyPlaintextRowsRemainReadable() = runBlocking {
        val dao = InMemoryProxyDao()
        dao.upsert(
            ProxyEntity(
                id = "legacy-1",
                label = "Legacy",
                type = TelegramProxyType.SOCKS5,
                host = "127.0.0.1",
                port = 1080,
                username = "u",
                password = "legacy-plain-password",
                secret = "legacy-plain-secret",
                addedAt = 1L
            )
        )
        val repo = ProxyRepositoryImpl(
            dao,
            FakeSettings(UserPreferences()),
            unused(),
            ProxyProbe(DefaultDispatcherProvider()),
            xorCipher
        )

        val loaded = repo.observeProxies().first().single()
        assertEquals("legacy-plain-password", loaded.password)
        assertEquals("legacy-plain-secret", loaded.secret)
    }

    private class InMemoryProxyDao : ProxyDao {
        private val rows = MutableStateFlow<List<ProxyEntity>>(emptyList())

        override suspend fun upsert(proxy: ProxyEntity) {
            rows.value = rows.value.filterNot { it.id == proxy.id } + proxy
        }

        override fun observeAll(): Flow<List<ProxyEntity>> = rows

        override suspend fun all(): List<ProxyEntity> = rows.value

        override suspend fun byId(id: String): ProxyEntity? = rows.value.firstOrNull { it.id == id }

        override suspend fun delete(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }
    }
}
