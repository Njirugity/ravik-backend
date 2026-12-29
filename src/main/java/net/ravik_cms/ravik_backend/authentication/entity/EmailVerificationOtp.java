package net.ravik_cms.ravik_backend.authentication.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.ravik_cms.ravik_backend.common.baseEntities.BaseEntity;

import java.time.Instant;
import java.util.UUID;

/**
 * The current email-verification code for a self-registered user. There is at most one per user:
 * resending overwrites it, and it is deleted once the email is verified.
 * <p>
 * Stored raw for the same reason as {@link PasswordResetOtp}, but kept separate from it so a code
 * issued for one purpose is never accepted for the other.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmailVerificationOtp extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false)
    private String otp;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts = 0;

    @Column(nullable = false)
    private Instant lastSentAt;
}
