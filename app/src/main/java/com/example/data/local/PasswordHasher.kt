package com.example.data.local

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cryptographic salted SHA-256 password hashing for local prototype accounts.
 * Uses pure Kotlin hex encoding for portability across Android API 24+ and JVM tests.
 * Replace with Firebase Authentication in production.
 */
object PasswordHasher {
    private val random = SecureRandom()

    fun generateSaltBase64(): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return salt.toHexString()
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val saltBytes = saltBase64.hexToByteArray()
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltBytes)
        val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hashed.toHexString()
    }

    fun verify(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computed = hashPassword(password, saltBase64)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte) }

    private fun String.hexToByteArray(): ByteArray {
        val clean = trim()
        if (clean.isEmpty() || clean.length % 2 != 0) return toByteArray(Charsets.UTF_8)
        return ByteArray(clean.length / 2) { index ->
            val i = index * 2
            clean.substring(i, i + 2).toIntOrNull(16)?.toByte() ?: 0
        }
    }
}
