package net.ravik_cms.ravik_backend.authentication.service.impl;

import java.security.SecureRandom;

/** Generates the random numeric codes emailed to users. */
final class OtpGenerator {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private OtpGenerator() {
    }

    /** Returns a zero-padded code of exactly {@code length} digits. */
    static String generate(int length) {
        int bound = (int) Math.pow(10, length);
        int value = SECURE_RANDOM.nextInt(bound);
        return String.format("%0" + length + "d", value);
    }
}
