package com.midnightlock.app

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PIN hashing with a random salt (PBKDF2). The PIN itself is never stored. */
object PinHasher {
    private const val ITERATIONS = 20000

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun matches(pin: String, salt: ByteArray, expected: ByteArray): Boolean =
        MessageDigest.isEqual(hash(pin, salt), expected)
}

fun isValidPin(pin: String, length: Int): Boolean =
    pin.length == length && pin.all { it in '0'..'9' }

class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("midnightlock", Context.MODE_PRIVATE)

    fun hasPin(): Boolean = sp.contains(K_HASH) && sp.contains(K_SALT)

    fun setPin(pin: String) {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash(pin, salt)
        sp.edit()
            .putString(K_SALT, Base64.getEncoder().encodeToString(salt))
            .putString(K_HASH, Base64.getEncoder().encodeToString(hash))
            .commit()
    }

    fun verifyPin(pin: String): Boolean {
        val saltStr = sp.getString(K_SALT, null) ?: return false
        val hashStr = sp.getString(K_HASH, null) ?: return false
        return try {
            PinHasher.matches(
                pin,
                Base64.getDecoder().decode(saltStr),
                Base64.getDecoder().decode(hashStr)
            )
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    fun lockedApps(): Set<String> = HashSet(sp.getStringSet(K_LOCKED, emptySet()) ?: emptySet())

    fun setLocked(pkg: String, locked: Boolean) {
        val set = HashSet(lockedApps())
        if (locked) set.add(pkg) else set.remove(pkg)
        sp.edit().putStringSet(K_LOCKED, set).apply()
    }

    var biometricEnabled: Boolean
        get() = sp.getBoolean(K_BIO, false)
        set(v) { sp.edit().putBoolean(K_BIO, v).apply() }

    var protectionEnabled: Boolean
        get() = sp.getBoolean(K_PROTECT, false)
        set(v) { sp.edit().putBoolean(K_PROTECT, v).apply() }

    companion object {
        const val PIN_LENGTH = 4
        private const val K_HASH = "pin_hash"
        private const val K_SALT = "pin_salt"
        private const val K_LOCKED = "locked_apps"
        private const val K_BIO = "biometric"
        private const val K_PROTECT = "protection"
    }
}
