package com.anas_tube.app.security

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoEngine {

    fun sha256Bytes(input: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8))
    }

    fun sha256Hex(input: String): String {
        return sha256Bytes(input).joinToString("") { "%02x".format(it) }
    }

    fun hmacSha256Hex(secretHex: String, message: String): String {
        val keyBytes = if (secretHex.length % 2 == 0 && secretHex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            secretHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        } else {
            secretHex.toByteArray(Charsets.UTF_8)
        }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun decryptAesGcm(
        cipherDataBase64: String,
        nonceBase64: String,
        authTagBase64: String,
        keySeed: String
    ): String {
        val keyBytes = sha256Bytes(keySeed)
        val cipherBytes = Base64.decode(cipherDataBase64, Base64.DEFAULT)
        val nonceBytes = Base64.decode(nonceBase64, Base64.DEFAULT)
        val tagBytes = Base64.decode(authTagBase64, Base64.DEFAULT)

        val combined = ByteArray(cipherBytes.size + tagBytes.size)
        System.arraycopy(cipherBytes, 0, combined, 0, cipherBytes.size)
        System.arraycopy(tagBytes, 0, combined, cipherBytes.size, tagBytes.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, nonceBytes)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), spec)
        val plain = cipher.doFinal(combined)
        return String(plain, Charsets.UTF_8)
    }
}
