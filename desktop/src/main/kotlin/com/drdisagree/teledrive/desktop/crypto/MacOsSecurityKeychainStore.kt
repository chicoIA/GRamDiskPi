package com.drdisagree.teledrive.desktop.crypto

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference

/**
 * Minimal JNA binding to Apple's Security.framework and CoreFoundation Login Keychain APIs.
 * Stores generic password entries bound to [kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly] so
 * keys never sync via iCloud Keychain and remain unavailable while the device is locked before
 * first unlock.
 */
class MacOsSecurityKeychainStore : KeychainStore {

    private interface CoreFoundation : Library {
        fun CFDictionaryCreateMutable(
            allocator: Pointer?,
            capacity: Long,
            keyCallBacks: Pointer,
            valueCallBacks: Pointer
        ): Pointer

        fun CFDictionarySetValue(theDict: Pointer, key: Pointer, value: Pointer)

        fun CFStringCreateWithCString(alloc: Pointer?, cStr: String, encoding: Int): Pointer

        fun CFDataCreate(alloc: Pointer?, bytes: ByteArray, length: Long): Pointer

        fun CFDataGetLength(theData: Pointer): Long

        fun CFDataGetBytePtr(theData: Pointer): Pointer

        fun CFRelease(cf: Pointer)
    }

    private interface Security : Library {
        fun SecItemCopyMatching(query: Pointer, result: PointerByReference): Int

        fun SecItemAdd(attributes: Pointer, result: PointerByReference?): Int

        fun SecItemDelete(query: Pointer): Int
    }

    private val cfLib: NativeLibrary by lazy { NativeLibrary.getInstance("CoreFoundation") }
    private val secLib: NativeLibrary by lazy { NativeLibrary.getInstance("Security") }
    private val cf: CoreFoundation by lazy { Native.load("CoreFoundation", CoreFoundation::class.java) }
    private val sec: Security by lazy { Native.load("Security", Security::class.java) }

    // Struct globals: pass address directly (do NOT dereference).
    private val keyCallBacks: Pointer by lazy {
        cfLib.getGlobalVariableAddress("kCFTypeDictionaryKeyCallBacks")
    }
    private val valueCallBacks: Pointer by lazy {
        cfLib.getGlobalVariableAddress("kCFTypeDictionaryValueCallBacks")
    }

    // CFTypeRef pointer globals: dereference once.
    private val cfBooleanTrue: Pointer by lazy {
        cfLib.getGlobalVariableAddress("kCFBooleanTrue").getPointer(0)
    }
    private val secClass: Pointer by lazy { secSymbol("kSecClass") }
    private val secClassGenericPassword: Pointer by lazy { secSymbol("kSecClassGenericPassword") }
    private val secAttrService: Pointer by lazy { secSymbol("kSecAttrService") }
    private val secAttrAccount: Pointer by lazy { secSymbol("kSecAttrAccount") }
    private val secAttrAccessible: Pointer by lazy { secSymbol("kSecAttrAccessible") }
    private val secAttrAccessibleAfterFirstUnlockThisDeviceOnly: Pointer by lazy {
        secSymbol("kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly")
    }
    private val secValueData: Pointer by lazy { secSymbol("kSecValueData") }
    private val secReturnData: Pointer by lazy { secSymbol("kSecReturnData") }
    private val secMatchLimit: Pointer by lazy { secSymbol("kSecMatchLimit") }
    private val secMatchLimitOne: Pointer by lazy { secSymbol("kSecMatchLimitOne") }

    private fun secSymbol(name: String): Pointer =
        secLib.getGlobalVariableAddress(name).getPointer(0)

    override fun read(service: String, account: String): ByteArray? {
        val toRelease = mutableListOf<Pointer>()
        try {
            val dict = newMutableDictionary(toRelease)
            val cfService = newCfString(service, toRelease)
            val cfAccount = newCfString(account, toRelease)

            cf.CFDictionarySetValue(dict, secClass, secClassGenericPassword)
            cf.CFDictionarySetValue(dict, secAttrService, cfService)
            cf.CFDictionarySetValue(dict, secAttrAccount, cfAccount)
            cf.CFDictionarySetValue(dict, secReturnData, cfBooleanTrue)
            cf.CFDictionarySetValue(dict, secMatchLimit, secMatchLimitOne)

            val resultRef = PointerByReference()
            val status = sec.SecItemCopyMatching(dict, resultRef)
            if (status == ERR_SEC_ITEM_NOT_FOUND) return null
            check(status == ERR_SEC_SUCCESS) { "Keychain read failed: OSStatus=$status" }

            val dataRef = resultRef.value ?: return null
            try {
                val length = cf.CFDataGetLength(dataRef).toInt()
                if (length <= 0) return ByteArray(0)
                val ptr = cf.CFDataGetBytePtr(dataRef)
                return ptr.getByteArray(0, length)
            } finally {
                cf.CFRelease(dataRef)
            }
        } finally {
            releaseAll(toRelease)
        }
    }

    override fun write(service: String, account: String, secret: ByteArray) {
        delete(service, account)
        val toRelease = mutableListOf<Pointer>()
        try {
            val dict = newMutableDictionary(toRelease)
            val cfService = newCfString(service, toRelease)
            val cfAccount = newCfString(account, toRelease)
            val cfData = cf.CFDataCreate(null, secret, secret.size.toLong()).also { toRelease += it }

            cf.CFDictionarySetValue(dict, secClass, secClassGenericPassword)
            cf.CFDictionarySetValue(dict, secAttrService, cfService)
            cf.CFDictionarySetValue(dict, secAttrAccount, cfAccount)
            cf.CFDictionarySetValue(
                dict,
                secAttrAccessible,
                secAttrAccessibleAfterFirstUnlockThisDeviceOnly
            )
            cf.CFDictionarySetValue(dict, secValueData, cfData)

            val status = sec.SecItemAdd(dict, null)
            check(status == ERR_SEC_SUCCESS) { "Keychain write failed: OSStatus=$status" }
        } finally {
            releaseAll(toRelease)
        }
    }

    override fun delete(service: String, account: String) {
        val toRelease = mutableListOf<Pointer>()
        try {
            val dict = newMutableDictionary(toRelease)
            val cfService = newCfString(service, toRelease)
            val cfAccount = newCfString(account, toRelease)

            cf.CFDictionarySetValue(dict, secClass, secClassGenericPassword)
            cf.CFDictionarySetValue(dict, secAttrService, cfService)
            cf.CFDictionarySetValue(dict, secAttrAccount, cfAccount)

            val status = sec.SecItemDelete(dict)
            check(status == ERR_SEC_SUCCESS || status == ERR_SEC_ITEM_NOT_FOUND) {
                "Keychain delete failed: OSStatus=$status"
            }
        } finally {
            releaseAll(toRelease)
        }
    }

    private fun newMutableDictionary(toRelease: MutableList<Pointer>): Pointer =
        cf.CFDictionaryCreateMutable(null, 0, keyCallBacks, valueCallBacks).also { toRelease += it }

    private fun newCfString(value: String, toRelease: MutableList<Pointer>): Pointer =
        cf.CFStringCreateWithCString(null, value, CF_STRING_ENCODING_UTF8).also { toRelease += it }

    private fun releaseAll(refs: List<Pointer>) {
        for (i in refs.indices.reversed()) {
            runCatching { cf.CFRelease(refs[i]) }
        }
    }

    private companion object {
        const val ERR_SEC_SUCCESS = 0
        const val ERR_SEC_ITEM_NOT_FOUND = -25300
        const val CF_STRING_ENCODING_UTF8 = 0x08000100
    }
}
