package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.media.MediaByteSource
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.UUID
import kotlin.random.Random

class MediaStreamServerTest {

    private val server = MediaStreamServer()
    private val bytes = Random(11).nextBytes(400_000)

    private fun newSource() = object : MediaByteSource {
        override suspend fun size(): Long = bytes.size.toLong()

        override suspend fun read(position: Long, count: Int): ByteArray {
            val end = minOf(bytes.size.toLong(), position + count).toInt()
            return bytes.copyOfRange(position.toInt(), end)
        }

        override fun close() = Unit
    }

    @After
    fun tearDown() = server.stop()

    @Test
    fun serveReturnsUuidV7TokenUrlAndServesContent() {
        val url = server.serve("clip one.mp4", "video/mp4", ::newSource)
        val segments = URI(url).rawPath.trimStart('/').split('/')
        assertEquals(3, segments.size)
        assertEquals("stream", segments[0])

        val tokenHex = segments[1]
        assertEquals(32, tokenHex.length)
        val uuid = UUID.fromString(
            "${tokenHex.substring(0, 8)}-${tokenHex.substring(8, 12)}-" +
                "${tokenHex.substring(12, 16)}-${tokenHex.substring(16, 20)}-${tokenHex.substring(20)}"
        )
        assertEquals(7, uuid.version())

        val connection = open(url)
        assertEquals(200, connection.responseCode)
        assertArrayEquals(bytes, connection.inputStream.use { it.readBytes() })
    }

    @Test
    fun rangeRequestReturnsPartialContent() {
        val url = server.serve("clip.mp4", "video/mp4", ::newSource)
        val connection = open(url).apply {
            setRequestProperty("Range", "bytes=500-9999")
        }
        assertEquals(206, connection.responseCode)
        assertEquals("bytes 500-9999/400000", connection.getHeaderField("Content-Range"))
        assertArrayEquals(bytes.copyOfRange(500, 10_000), connection.inputStream.use { it.readBytes() })
    }

    @Test
    fun wrongOrMissingTokenIsRejectedWith404AndPostWith405() {
        val url = server.serve("clip.mp4", "video/mp4", ::newSource)
        val uri = URI(url)
        val base = "${uri.scheme}://${uri.authority}/stream"

        assertEquals(404, open("$base/wrongtoken/clip.mp4").responseCode)
        assertEquals(404, open("$base/clip.mp4").responseCode)

        val post = open(url).apply { requestMethod = "POST" }
        assertEquals(405, post.responseCode)
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 5_000
        readTimeout = 5_000
    }
}
