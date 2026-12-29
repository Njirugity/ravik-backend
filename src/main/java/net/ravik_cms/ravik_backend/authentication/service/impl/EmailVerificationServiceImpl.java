package net.ravik_cms.ravik_backend.authentication.service.impl;

import net.ravik_cms.ravik_backend.authentication.entity.EmailVerificationOtp;
import net.ravik_cms.ravik_backend.authentication.repository.EmailVerificationOtpRepository;
import net.ravik_cms.ravik_backend.authentication.service.EmailVerificationService;
import net.ravik_cms.ravik_backend.common.exception.InvalidOtpException;
import net.ravik_cms.ravik_backend.common.mail.EmailSender;
import net.ravik_cms.ravik_backend.common.mail.OtpEmailTemplate;
import net.ravik_cms.ravik_backend.users.UserRepository;
import net.ravik_cms.ravik_backend.users.Users;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Default {@link EmailVerificationService} implementation.
 * <p>
 * Deliberately not {@code @Transactional}: a wrong attempt must stay counted even though
 * {@link #verify} then throws, and {@link #sendCode} shouldn't hold a database connection while
 * it waits on the mail server.
 */
@Service
public class EmailVerificationServiceImpl implements EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationServiceImpl.class);

    private final UserRepository userRepository;
    private final EmailVerificationOtpRepository otpRepository;
    private final EmailSender emailSender;
    private final OtpEmailTemplate emailTemplate;
    private final int otpLength;
    private final long otpExpiryMinutes;
    private final int otpMaxAttempts;
    private final long resendCooldownSeconds;

    public EmailVerificationServiceImpl(
            UserRepository userRepository,
            EmailVerificationOtpRepository otpRepository,
            EmailSender emailSender,
            OtpEmailTemplate emailTemplate,
            @Value("${app.otp.length}") int otpLength,
            @Value("${app.otp.expiry-minutes}") long otpExpiryMinutes,
            @Value("${app.otp.max-attempts}") int otpMaxAttempts,
            @Value("${app.otp.resend-cooldown-seconds}") long resendCooldownSeconds
    ) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.emailSender = emailSender;
        this.emailTemplate = emailTemplate;
        this.otpLength = otpLength;
        this.otpExpiryMinutes = otpExpiryMinutes;
        this.otpMaxAttempts = otpMaxAttempts;
        this.resendCooldownSeconds = resendCooldownSeconds;
    }

    @Override
    public boolean sendCode(String email) {
        Users user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null || !user.isEmailVerificationPending()) {
            return true;
        }

        Instant now = Instant.now();
        EmailVerificationOtp record = otpRepository.findByUserId(user.getId()).orElseGet(EmailVerificationOtp::new);
        if (record.getLastSentAt() != null
                && record.getLastSentAt().plusSeconds(resendCooldownSeconds).isAfter(now)) {
            return true;
        }

        String otp = OtpGenerator.generate(otpLength);
        record.setUserId(user.getId());
        record.setOtp(otp);
        record.setExpiresAt(now.plus(otpExpiryMinutes, ChronoUnit.MINUTES));
        record.setAttempts(0);
        record.setLastSentAt(now);
        otpRepository.save(record);

        try {
            emailSender.send(user.getEmail(), emailTemplate.verifyEmail(otp, otpExpiryMinutes));
            return true;
        } catch (Exception e) {
            log.error("Failed to email verification code to user {}", user.getId(), e);
            // Nothing reached the user, so don't make them sit out the cooldown before retrying.
            record.setLastSentAt(null);
            otpRepository.save(record);
            return false;
        }
    }

    @Override
    public void verify(String email, String otp) {
        Users user = userRepository.findByEmailIgnoreCase(email.trim())
                .filter(Users::isEmailVerificationPending)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired code."));
        EmailVerificationOtp record = otpRepository.findByUserId(user.getId())
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired code."));

        if (record.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidOtpException("This code has expired. Please request a new one.");
        }
        if (record.getAttempts() >= otpMaxAttempts) {
            throw new InvalidOtpException("Too many attempts. Please request a new code.");
        }
        if (!record.getOtp().equals(otp.trim())) {
            record.setAttempts(record.getAttempts() + 1);
            otpRepository.save(record);
            int remaining = otpMaxAttempts - record.getAttempts();
            throw new InvalidOtpException("Incorrect code. " + remaining + " attempt(s) remaining.");
        }

        user.setEmailVerificationPending(false);
        userRepository.save(user);
        otpRepository.delete(record);
    }
}
