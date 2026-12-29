package net.ravik_cms.ravik_backend.authentication.repository;

import net.ravik_cms.ravik_backend.authentication.entity.EmailVerificationOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailVerificationOtpRepository extends JpaRepository<EmailVerificationOtp, UUID> {
    Optional<EmailVerificationOtp> findByUserId(UUID userId);
}
