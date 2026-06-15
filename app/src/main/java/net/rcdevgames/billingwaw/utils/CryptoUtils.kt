package net.rcdevgames.billingwaw.utils

import at.favre.lib.crypto.bcrypt.BCrypt

object CryptoUtils {
    // Hardcoded secret key / pepper
    private const val SECRET_KEY = "WawBillingSecretKey_2026!@#"

    fun hashPin(pin: String): String {
        val pinWithPepper = pin + SECRET_KEY
        return BCrypt.withDefaults().hashToString(10, pinWithPepper.toCharArray())
    }

    fun verifyPin(pin: String, hash: String): Boolean {
        val pinWithPepper = pin + SECRET_KEY
        val result = BCrypt.verifyer().verify(pinWithPepper.toCharArray(), hash)
        return result.verified
    }
}
