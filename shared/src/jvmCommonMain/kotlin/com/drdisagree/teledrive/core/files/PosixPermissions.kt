package com.drdisagree.teledrive.core.files

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

/**
 * Restricts directories (0700) and sensitive files (0600) to the owning OS user on POSIX systems;
 * silently ignored on non-POSIX filesystems (e.g. Windows).
 */
object PosixPermissions {

    private val OWNER_DIR = PosixFilePermissions.fromString("rwx------")
    private val OWNER_FILE = PosixFilePermissions.fromString("rw-------")

    fun restrictDirectory(dir: File?) {
        if (dir == null || !dir.exists()) return
        runCatching { Files.setPosixFilePermissions(dir.toPath(), OWNER_DIR) }
    }

    fun restrictFile(file: File?) {
        if (file == null || !file.exists()) return
        runCatching { Files.setPosixFilePermissions(file.toPath(), OWNER_FILE) }
    }
}
