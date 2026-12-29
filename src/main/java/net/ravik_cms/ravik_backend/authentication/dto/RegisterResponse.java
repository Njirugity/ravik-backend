package net.ravik_cms.ravik_backend.authentication.dto;

import net.ravik_cms.ravik_backend.users.ClientDto;

/**
 * Body for {@code POST /register}: the new account, and whether its verification email went out.
 * When {@code verificationEmailSent} is false the client should offer {@code /resend-verification}.
 */
public record RegisterResponse(
        ClientDto user,
        boolean verificationEmailSent
) {
}
