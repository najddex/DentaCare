package com.dentacare.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void leHashNeContientJamaisLeMotDePasseEnClair() {
        String hash = PasswordHasher.hash("Secret@123");
        assertNotEquals("Secret@123", hash);
        assertTrue(hash.startsWith("$2"), "format BCrypt attendu");
    }

    @Test
    void deuxHashDuMemeMotDePasseSontDifferentsGraceAuSel() {
        assertNotEquals(PasswordHasher.hash("Secret@123"), PasswordHasher.hash("Secret@123"));
    }

    @Test
    void laVerificationAccepteLeBonMotDePasseEtRefuseLesAutres() {
        String hash = PasswordHasher.hash("Secret@123");
        assertTrue(PasswordHasher.verify("Secret@123", hash));
        assertFalse(PasswordHasher.verify("secret@123", hash));
        assertFalse(PasswordHasher.verify("", hash));
    }

    @Test
    void unHashInvalideOuNullDonneFauxSansException() {
        assertFalse(PasswordHasher.verify("x", "pas-un-hash"));
        assertFalse(PasswordHasher.verify("x", null));
        assertFalse(PasswordHasher.verify(null, PasswordHasher.hash("x")));
    }
}
