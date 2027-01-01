package com.enfiles.data.security

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts backup files with a password chosen by the user.
 * Unlike [CryptoManager], this does NOT use the Keystore, so a backup
 * can be restored on a different phone.
 *
 * File layout: [5-byte header][16-byte salt][12-byte IV][encrypted data]
 *
 * Key derivation is slow on purpose, so call these from a background coroutine.
 */
object BackupManager {

    class WrongPasswordException : Exception("Wrong password or damaged file")
    class InvalidBackupException : Exception("Not a valid backup file")

    private val HEADER = "ADBK1".toByteArray(Charsets.US_ASCII)
    private const val SALT_SIZE = 16
    private const val IV_SIZE = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 200_000
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private val random = SecureRandom()

    fun encrypt(json: String, password: String): ByteArray {
        val salt = ByteArray(SALT_SIZE).also { random.nextBytes(it) }
        val iv = ByteArray(IV_SIZE).also { random.nextBytes(it) }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(HEADER)

        return HEADER + salt + iv + cipher.doFinal(json.toByteArray(Charsets.UTF_8))
    }

    /** Returns the JSON text, or throws [InvalidBackupException] / [WrongPasswordException]. */
    fun decrypt(data: ByteArray, password: String): String {
        val minSize = HEADER.size + SALT_SIZE + IV_SIZE + TAG_BITS / 8
        if (data.size < minSize || !data.copyOfRange(0, HEADER.size).contentEquals(HEADER)) {
            throw InvalidBackupException()
        }

        val saltStart = HEADER.size
        val ivStart = saltStart + SALT_SIZE
        val bodyStart = ivStart + IV_SIZE

        val salt = data.copyOfRange(saltStart, ivStart)
        val iv = data.copyOfRange(ivStart, bodyStart)

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(HEADER)
            String(cipher.doFinal(data, bodyStart, data.size - bodyStart), Charsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            // GCM fails the integrity check when the password is wrong or the file was changed.
            throw WrongPasswordException()
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return SecretKeySpec(bytes, "AES")
    }
}