package net.ravik_cms.ravik_backend.authentication.dto;

import java.time.LocalDate;

/**
 * Body for {@code POST /resend-verification}: the usual message envelope plus whether the email
 * went out. {@code emailSent} is false only when a send was attempted and failed.
 */
public record ResendVerificationResponse(
        String message,
        int status,
        LocalDate timestamp,
        boolean emailSent
) {
    public static ResendVerificationResponse of(String message, int status, boolean emailSent) {
        return new ResendVerificationResponse(message, status, LocalDate.now(), emailSent);
    }
}
