package net.ravik_cms.ravik_backend.authentication.service;

import net.ravik_cms.ravik_backend.common.exception.InvalidOtpException;

/**
 * Confirms that self-registered users own the email they signed up with.
 */
public interface EmailVerificationService {
    /**
     * Emails a fresh code, replacing any earlier one. Does nothing if the account is unknown,
     * already verified, or was sent a code within the cooldown.
     *
     * @return {@code false} only if a code was generated but the email could not be sent (the
     *         cooldown is then cleared so the caller can retry at once); {@code true} otherwise,
     *         including when nothing was sent, so the result never reveals whether an account exists
     */
    boolean sendCode(String email);

    /**
     * Checks a code and, if it matches, unblocks the account.
     *
     * @throws InvalidOtpException if the code is wrong or expired, attempts are exhausted, or the
     *                             account has nothing to verify
     */
    void verify(String email, String otp);
}
