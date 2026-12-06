package com.drdisagree.teledrive.desktop.crypto

interface KeychainStore {

    fun read(service: String, account: String): ByteArray?

    fun write(service: String, account: String, secret: ByteArray)

    fun delete(service: String, account: String)
}
