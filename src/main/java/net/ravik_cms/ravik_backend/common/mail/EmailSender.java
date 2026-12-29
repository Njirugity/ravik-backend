package net.ravik_cms.ravik_backend.common.mail;

/**
 * Minimal outbound email abstraction — kept separate from the password-reset flow so the
 * sending mechanism (SMTP today) can change without touching callers.
 */
public interface EmailSender {
    /**
     * Sends an email with both a plain-text and an HTML part. The HTML may reference the Ravik
     * logo as {@code cid:}{@value SmtpEmailSender#LOGO_CID}.
     *
     * @param to      recipient address
     * @param message subject and bodies
     */
    void send(String to, EmailMessage message);
}
