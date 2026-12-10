package com.drdisagree.teledrive.desktop.crypto

import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * KeychainStore backed by the FreeDesktop Secret Service CLI (`secret-tool`), keeping secrets out
 * of command-line arguments by passing them over stdin.
 */
class SecretToolKeychainStore(
    private val executable: String = "secret-tool",
    private val timeoutSeconds: Long = 5L
) : KeychainStore {

    override fun read(service: String, account: String): ByteArray? {
        val process = ProcessBuilder(
            executable,
            "lookup",
            "application", APP_ATTR,
            "service", service,
            "account", account
        ).start()

        val stderrBuffer = StringBuilder()
        val stderrReader = thread(isDaemon = true) {
            process.errorStream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                stderrBuffer.append(reader.readText())
            }
        }
        val stdout = process.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            stderrReader.join(500)
            error("secret-tool lookup timed out")
        }
        stderrReader.join(500)

        val exitCode = process.exitValue()
        val stderr = stderrBuffer.toString()
        if (exitCode == 0) {
            val trimmed = stdout.trim()
            if (trimmed.isEmpty()) return null
            return Base64.getDecoder().decode(trimmed)
        }
        if (exitCode == 1 && stderr.isBlank()) {
            return null
        }
        error("secret-tool lookup failed (exit=$exitCode): ${stderr.trim()}")
    }

    override fun write(service: String, account: String, secret: ByteArray) {
        val process = ProcessBuilder(
            executable,
            "store",
            "--label=GRamDiskPi Master Key",
            "application", APP_ATTR,
            "service", service,
            "account", account
        )
            .redirectErrorStream(true)
            .start()

        process.outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            writer.write(Base64.getEncoder().encodeToString(secret))
            writer.write("\n")
            writer.flush()
        }

        val output = process.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("secret-tool store timed out")
        }

        val exitCode = process.exitValue()
        if (exitCode != 0) {
            error("secret-tool store failed (exit=$exitCode): ${output.trim()}")
        }
    }

    override fun delete(service: String, account: String) {
        val process = ProcessBuilder(
            executable,
            "clear",
            "application", APP_ATTR,
            "service", service,
            "account", account
        )
            .redirectErrorStream(true)
            .start()

        process.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly()
        }
    }

    private companion object {
        const val APP_ATTR = "com.gramdisk.pi"
    }
}
