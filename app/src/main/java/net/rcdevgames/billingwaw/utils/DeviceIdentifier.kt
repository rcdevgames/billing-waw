package net.rcdevgames.billingwaw.utils

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

object DeviceIdentifier {

    private const val BASE62_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    fun getShortDeviceId(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown_device"
        val hash = sha256(androidId)
        // Convert first 8 bytes of hash to a positive long
        var num = 0L
        for (i in 0..7) {
            num = (num shl 8) or (hash[i].toLong() and 0xFF)
        }
        num = num and Long.MAX_VALUE // ensure positive
        
        return encodeBase62(num).take(6).padStart(6, '0')
    }

    private fun sha256(input: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray())
    }

    private fun encodeBase62(value: Long): String {
        var n = value
        if (n == 0L) return "0"
        val sb = java.lang.StringBuilder()
        while (n > 0) {
            val rem = (n % 62).toInt()
            sb.append(BASE62_ALPHABET[rem])
            n /= 62
        }
        return sb.reverse().toString()
    }
}
