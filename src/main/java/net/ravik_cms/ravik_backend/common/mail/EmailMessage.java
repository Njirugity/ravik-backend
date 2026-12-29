package net.ravik_cms.ravik_backend.common.mail;

/**
 * One outbound email: a subject plus the same content as plain text and as HTML. Clients that
 * can't (or won't) show HTML fall back to the text part.
 */
public record EmailMessage(String subject, String text, String html) {
}
