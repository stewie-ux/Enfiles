package com.enfiles.data.security

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores the vault PIN as a salted PBKDF2 hash, encrypted with [CryptoManager].
 * The PIN itself is never written to disk.
 *
 * Hashing takes a moment on purpose (it slows down guessing),
 * so call [setPin] and [verifyPin] from a background thread / coroutine.
 */
class PinManager(context: Context) {

    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "pin.enc")
    private val tempFile = File(dir, "pin.enc.tmp")

    fun isPinSet(): Boolean = file.exists()

    fun setPin(pin: String) {
        val salt = ByteArray(SALT_SIZE).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt)

        // Layout: [16-byte salt][32-byte hash], then encrypted as a whole.
        val encrypted = CryptoManager.encrypt(salt + hash)

        tempFile.writeBytes(encrypted)
        if (!tempFile.renameTo(file)) {
            file.delete()
            tempFile.renameTo(file)
        }
    }

    fun verifyPin(pin: String): Boolean {
        if (!file.exists()) return false
        return try {
            val stored = CryptoManager.decrypt(file.readBytes())
            val salt = stored.copyOfRange(0, SALT_SIZE)
            val expected = stored.copyOfRange(SALT_SIZE, stored.size)
            // isEqual compares in constant time, so timing can't leak information.
            MessageDigest.isEqual(expected, hash(pin, salt))
        } catch (e: Exception) {
            false
        }
    }

    fun clearPin() {
        file.delete()
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, HASH_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private companion object {
        const val SALT_SIZE = 16
        const val ITERATIONS = 120_000
        const val HASH_BITS = 256
    }
}