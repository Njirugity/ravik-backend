package net.ravik_cms.ravik_backend.authentication.service.impl;

import net.ravik_cms.ravik_backend.authentication.entity.PasswordResetOtp;
import net.ravik_cms.ravik_backend.authentication.repository.PasswordResetOtpRepository;
import net.ravik_cms.ravik_backend.authentication.service.RefreshTokenService;
import net.ravik_cms.ravik_backend.common.mail.EmailSender;
import net.ravik_cms.ravik_backend.common.mail.OtpEmailTemplate;
import net.ravik_cms.ravik_backend.common.password.PasswordPolicy;
import net.ravik_cms.ravik_backend.users.UserRepository;
import net.ravik_cms.ravik_backend.users.Users;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class PasswordResetServiceImplTest {

    @Test
    void completedResetAlsoVerifiesTheEmail() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordResetOtpRepository otpRepository = mock(PasswordResetOtpRepository.class);
        PasswordResetServiceImpl service = new PasswordResetServiceImpl(userRepository, otpRepository,
                mock(EmailSender.class), new OtpEmailTemplate("support@ravik.co.ke"), mock(PasswordPolicy.class), mock(PasswordEncoder.class),
                mock(RefreshTokenService.class), 6, 10, 5);
        Users user = new Users();
        user.setId(UUID.randomUUID());
        user.setEmailVerificationPending(true);
        PasswordResetOtp record = new PasswordResetOtp();
        record.setExpiresAt(Instant.now().plusSeconds(600));
        record.setVerifiedAt(Instant.now());
        when(userRepository.findByEmailIgnoreCase("new@ravik.local")).thenReturn(Optional.of(user));
        when(otpRepository.findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId()))
                .thenReturn(Optional.of(record));

        service.resetPassword("new@ravik.local", "Password123!", false);

        assertFalse(user.isEmailVerificationPending());
        verify(userRepository).save(user);
    }
}
