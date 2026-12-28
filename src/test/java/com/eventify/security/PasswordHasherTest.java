package com.eventify.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void hashIsNotPlainTextAndVerifies() {
        String stored = PasswordHasher.hash("secret123");
        assertTrue(PasswordHasher.isHashed(stored));
        assertNotEquals("secret123", stored);
        assertTrue(PasswordHasher.verify("secret123", stored));
    }

    @Test
    void wrongPasswordDoesNotVerify() {
        String stored = PasswordHasher.hash("secret123");
        assertFalse(PasswordHasher.verify("wrong-password", stored));
    }

    @Test
    void samePasswordHashesDifferentlyEachTime() {
        // Random salt per password.
        assertNotEquals(PasswordHasher.hash("secret123"), PasswordHasher.hash("secret123"));
    }

    @Test
    void legacyPlainTextIsDetected() {
        assertFalse(PasswordHasher.isHashed("admin123"));
        assertTrue(PasswordHasher.legacyMatches("admin123", "admin123"));
        assertFalse(PasswordHasher.legacyMatches("nope", "admin123"));
    }
}
