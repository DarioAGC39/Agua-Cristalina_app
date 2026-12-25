package com.example.util

import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordUtils {
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PREFIX_SHA256 = "pbkdf2-sha256"
    private const val PREFIX_SHA1 = "pbkdf2-sha1"
    private val secureRandom = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val algorithm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "PBKDF2WithHmacSHA256"
        } else {
            "PBKDF2WithHmacSHA1"
        }
        val prefix = if (algorithm == "PBKDF2WithHmacSHA256") PREFIX_SHA256 else PREFIX_SHA1
        val derived = derivePbkdf2(password, saltHex, algorithm, PBKDF2_ITERATIONS)
        return "$prefix$$PBKDF2_ITERATIONS$${derived.toHexString()}"
    }

    fun verifyPassword(password: String, saltHex: String, expectedHash: String): Boolean {
        if (saltHex.isBlank() || expectedHash.isBlank()) return false
        val trimmed = expectedHash.trim()
        val computedHex = when {
            trimmed.startsWith("$PREFIX_SHA256$") -> {
                val parts = trimmed.split('$')
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
                runCatching {
                    val derived = derivePbkdf2(password, saltHex, "PBKDF2WithHmacSHA256", iterations)
                    "$PREFIX_SHA256$$iterations$${derived.toHexString()}"
                }.getOrNull() ?: return false
            }
            trimmed.startsWith("$PREFIX_SHA1$") -> {
                val parts = trimmed.split('$')
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
                runCatching {
                    val derived = derivePbkdf2(password, saltHex, "PBKDF2WithHmacSHA1", iterations)
                    "$PREFIX_SHA1$$iterations$${derived.toHexString()}"
                }.getOrNull() ?: return false
            }
            else -> {
                // Backward compatibility for legacy single-pass SHA-256 driver hashes
                val digest = MessageDigest.getInstance("SHA-256")
                val input = "$saltHex:$password".toByteArray(Charsets.UTF_8)
                digest.digest(input).toHexString()
            }
        }
        return MessageDigest.isEqual(
            computedHex.lowercase().toByteArray(Charsets.UTF_8),
            trimmed.lowercase().toByteArray(Charsets.UTF_8),
        )
    }

    private fun derivePbkdf2(
        password: String,
        saltHex: String,
        algorithm: String,
        iterations: Int,
    ): ByteArray {
        val saltBytes = saltHex.hexToBytesOrUtf8()
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun String.hexToBytesOrUtf8(): ByteArray {
        val clean = trim()
        if (clean.length % 2 == 0 && clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }
        return clean.toByteArray(Charsets.UTF_8)
    }

    private fun ByteArray.toHexString(): String = buildString(size * 2) {
        for (b in this@toHexString) {
            val v = b.toInt() and 0xFF
            append(HEX_CHARS[v ushr 4])
            append(HEX_CHARS[v and 0x0F])
        }
    }

    private val HEX_CHARS = charArrayOf(
        '0', '1', '2', '3', '4', '5', '6', '7',
        '8', '9', 'a', 'b', 'c', 'd', 'e', 'f',
    )
}
