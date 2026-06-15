package net.rcdevgames.billingwaw.utils

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object NativeCrypto {

    init {
        System.loadLibrary("billingwaw")
    }

    private external fun getSecretKey(): String
    private external fun getIv(): String

    fun decrypt(base64EncryptedText: String): String? {
        return try {
            val keyBytes = getSecretKey().toByteArray(Charsets.UTF_8)
            val ivBytes = getIv().toByteArray(Charsets.UTF_8)

            val secretKeySpec = SecretKeySpec(keyBytes, "AES")
            val ivSpec = IvParameterSpec(ivBytes)

            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivSpec)

            val decodedBytes = Base64.decode(base64EncryptedText, Base64.DEFAULT)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
