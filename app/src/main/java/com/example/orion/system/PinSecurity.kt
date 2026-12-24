package com.example.orion.system

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinSecurity {
    private const val ITERATIONS = 12000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = derive(pin, salt)
        return encode(salt) to encode(hash)
    }

    fun verifyPin(pin: String, saltB64: String?, hashB64: String?): Boolean {
        if (saltB64.isNullOrBlank() || hashB64.isNullOrBlank()) return false
        return try {
            val salt = decode(saltB64)
            val expected = decode(hashB64)
            val actual = derive(pin, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun encode(bytes: ByteArray): String =
        try {
            Base64.getEncoder().encodeToString(bytes)
        } catch (_: Throwable) {
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        }

    private fun decode(value: String): ByteArray =
        try {
            Base64.getDecoder().decode(value)
        } catch (_: Throwable) {
            android.util.Base64.decode(value, android.util.Base64.NO_WRAP)
        }
}
