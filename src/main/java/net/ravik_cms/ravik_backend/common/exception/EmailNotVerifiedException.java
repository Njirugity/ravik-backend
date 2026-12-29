package net.ravik_cms.ravik_backend.common.exception;

/** Thrown at login when the credentials are right but the user hasn't verified their email yet. */
public class EmailNotVerifiedException extends RuntimeException {
    public EmailNotVerifiedException(String message) {
        super(message);
    }
}
