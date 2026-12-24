package com.midnightlock.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test
    fun pinHashMatchesOnlyCorrectPin() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("1234", salt)
        assertTrue(PinHasher.matches("1234", salt, hash))
        assertFalse(PinHasher.matches("1235", salt, hash))
    }

    @Test
    fun differentSaltsGiveDifferentHashes() {
        val a = PinHasher.hash("1234", PinHasher.newSalt())
        val b = PinHasher.hash("1234", PinHasher.newSalt())
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun pinValidation() {
        assertTrue(isValidPin("0123", 4))
        assertFalse(isValidPin("012", 4))
        assertFalse(isValidPin("01a3", 4))
    }

    @Test
    fun lockoutAfterTooManyFailures() {
        LockState.failedAttempts = 0
        LockState.lockedUntil = 0
        repeat(LockState.MAX_ATTEMPTS) { LockState.registerFailure(1000L) }
        assertEquals(1000L + LockState.LOCKOUT_MS, LockState.lockedUntil)
        assertEquals(0, LockState.failedAttempts)
    }
}
