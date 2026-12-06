package com.drdisagree.teledrive.desktop.media

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.common.UuidV7
import com.drdisagree.teledrive.core.media.MediaByteSource
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock

/**
 * Players probe with parallel connections, so one source is shared and reads serialized; separate
 * sources would fight over TDLib's single ranged download.
 */
class MediaStreamServer {

    private var server: HttpServer? = null
    private var active: ActiveStream? = null

    @Synchronized
    fun serve(fileName: String, fileMimeType: String, factory: () -> MediaByteSource): String {
        val running = server ?: HttpServer.create(InetSocketAddress(LOOPBACK, 0), 0).also {
            it.createContext(CONTEXT) { exchange -> handle(exchange) }
            it.executor = Executors.newCachedThreadPool { task ->
                Thread(task, "media-stream").apply { isDaemon = true }
            }
            it.start()
            server = it
        }
        active?.shutdown()
        val token = UuidV7.generateCompact()
        active = ActiveStream(factory(), fileMimeType.ifBlank { FALLBACK_MIME }, token)
        val encodedName = URLEncoder.encode(fileName, StandardCharsets.UTF_8)
            .replace("+", "%20")
        val url = "http://$LOOPBACK:${running.address.port}$CONTEXT/$token/$encodedName"
        SafeLog.d(TAG, "serving $fileName on port ${running.address.port}")
        return url
    }

    @Synchronized
    fun stop() {
        active?.shutdown()
        active = null
        server?.stop(0)
        server = null
    }

    private fun handle(exchange: HttpExchange) {
        val method = exchange.requestMethod
        if (!method.equals("GET", ignoreCase = true) && !method.equals("HEAD", ignoreCase = true)) {
            exchange.sendResponseHeaders(405, -1)
            exchange.close()
            return
        }
        val stream = synchronized(this) { active }
        if (stream == null || stream.closed || !hasValidToken(exchange, stream.token)) {
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
            return
        }
        runCatching { respond(exchange, stream) }
            .onFailure {
                SafeLog.d(TAG, "stream connection ended: ${it::class.simpleName} ${it.message}")
            }
        exchange.close()
    }

    private fun hasValidToken(exchange: HttpExchange, expectedToken: String): Boolean {
        val rawPath = exchange.requestURI.rawPath ?: return false
        val prefix = "$CONTEXT/"
        if (!rawPath.startsWith(prefix)) return false
        val rawToken = rawPath.removePrefix(prefix).substringBefore('/')
        if (rawToken.isEmpty()) return false
        val candidate = runCatching {
            URLDecoder.decode(rawToken, StandardCharsets.UTF_8.name())
        }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            candidate.toByteArray(StandardCharsets.UTF_8),
            expectedToken.toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun respond(exchange: HttpExchange, stream: ActiveStream) {
        val size = lockedRead(stream) { stream.source.size() }
        val range = parseRange(exchange.requestHeaders.getFirst("Range"), size)
        val start = range?.first ?: 0L
        val end = range?.second ?: (size - 1)
        val length = end - start + 1

        exchange.responseHeaders.add("Content-Type", stream.mimeType)
        exchange.responseHeaders.add("Accept-Ranges", "bytes")
        if (range != null) {
            exchange.responseHeaders.add("Content-Range", "bytes $start-$end/$size")
        }
        if (exchange.requestMethod.equals("HEAD", ignoreCase = true)) {
            exchange.sendResponseHeaders(if (range != null) 206 else 200, -1)
            return
        }
        exchange.sendResponseHeaders(if (range != null) 206 else 200, length)

        exchange.responseBody.use { output ->
            var position = start
            while (position <= end && !stream.closed) {
                val toRead = minOf(CHUNK.toLong(), end - position + 1).toInt()
                val data = lockedRead(stream) { stream.source.read(position, toRead) }
                if (data.isEmpty()) break
                output.write(data)
                position += data.size
            }
            output.flush()
        }
    }

    private fun <T> lockedRead(stream: ActiveStream, block: suspend () -> T): T =
        runBlocking {
            stream.scope.async {
                stream.readLock.withLock { block() }
            }.await()
        }

    private fun parseRange(header: String?, size: Long): Pair<Long, Long>? {
        val value = header?.trim()?.takeIf { it.startsWith(PREFIX) } ?: return null
        val spec = value.removePrefix(PREFIX).split(",").first().trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startText = spec.take(dash)
        val endText = spec.substring(dash + 1)
        return when {
            startText.isEmpty() -> {
                val suffix = endText.toLongOrNull() ?: return null
                (size - suffix).coerceAtLeast(0) to size - 1
            }

            else -> {
                val start = startText.toLongOrNull() ?: return null
                val end = endText.toLongOrNull()?.coerceAtMost(size - 1) ?: (size - 1)
                if (start > end) return null
                start to end
            }
        }
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val CONTEXT = "/stream"
        const val PREFIX = "bytes="
        const val CHUNK = 256 * 1024
        const val FALLBACK_MIME = "application/octet-stream"
        const val TAG = "MediaStreamServer"
    }
}
