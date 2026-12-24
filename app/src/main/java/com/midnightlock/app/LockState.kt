package com.midnightlock.app

/** In-memory state shared between the background service and the lock screen. */
object LockState {
    @Volatile var unlockedPkg: String? = null
    @Volatile var lockedUntil: Long = 0L
    @Volatile var failedAttempts: Int = 0

    const val MAX_ATTEMPTS = 5
    const val LOCKOUT_MS = 30_000L

    fun registerFailure(now: Long) {
        failedAttempts += 1
        if (failedAttempts >= MAX_ATTEMPTS) {
            failedAttempts = 0
            lockedUntil = now + LOCKOUT_MS
        }
    }

    fun unlock(pkg: String) {
        failedAttempts = 0
        unlockedPkg = pkg
    }
}
