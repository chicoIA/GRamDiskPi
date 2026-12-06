package com.drdisagree.teledrive.desktop.files

import com.drdisagree.teledrive.core.files.AppStoragePaths
import com.drdisagree.teledrive.core.files.PosixPermissions
import java.io.File

class DesktopStoragePaths : AppStoragePaths {

    private val root: File = run {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val home = System.getProperty("user.home").orEmpty()
        val base = when {
            os.contains("win") -> System.getenv("APPDATA")?.let(::File)
                ?: File(home, "AppData/Roaming")

            os.contains("mac") -> File(home, "Library/Application Support")
            else -> System.getenv("XDG_DATA_HOME")?.let(::File)
                ?: File(home, ".local/share")
        }
        File(base, "GRamDiskPi").apply {
            mkdirs()
            PosixPermissions.restrictDirectory(this)
        }
    }

    override val filesDir: File
        get() = File(root, "files").apply {
            mkdirs()
            PosixPermissions.restrictDirectory(this)
        }

    override val cacheDir: File
        get() = File(root, "cache").apply {
            mkdirs()
            PosixPermissions.restrictDirectory(this)
        }

    override val externalCacheDir: File? = null

    override val externalStorageRoot: File? =
        System.getProperty("user.home")?.takeIf { it.isNotBlank() }?.let(::File)
}
