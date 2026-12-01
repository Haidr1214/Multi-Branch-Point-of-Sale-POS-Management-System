package com.pos.business.security;

import org.mindrot.jbcrypt.BCrypt;

/** Hashes and verifies passwords with BCrypt (NFR-3). Only this class knows about the hashing library. */
public class PasswordHasher {
    private static final int COST = 10;

    /** @return a salted BCrypt hash of the raw password */
    public String hash(String raw) {
        return BCrypt.hashpw(raw, BCrypt.gensalt(COST));
    }

    /** @return true if the raw password matches the stored hash */
    public boolean verify(String raw, String hash) {
        if (raw == null || hash == null) return false;
        try {
            return BCrypt.checkpw(raw, hash);
        } catch (IllegalArgumentException e) {
            return false; // malformed hash
        }
    }
}
