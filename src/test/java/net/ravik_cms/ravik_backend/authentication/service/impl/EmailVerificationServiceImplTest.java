package net.ravik_cms.ravik_backend.authentication.service.impl;

import net.ravik_cms.ravik_backend.authentication.entity.EmailVerificationOtp;
import net.ravik_cms.ravik_backend.authentication.repository.EmailVerificationOtpRepository;
import net.ravik_cms.ravik_backend.common.exception.InvalidOtpException;
import net.ravik_cms.ravik_backend.common.mail.EmailMessage;
import net.ravik_cms.ravik_backend.common.mail.EmailSender;
import net.ravik_cms.ravik_backend.common.mail.OtpEmailTemplate;
import net.ravik_cms.ravik_backend.users.UserRepository;
import net.ravik_cms.ravik_backend.users.Users;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class EmailVerificationServiceImplTest {
    private static final String EMAIL = "new@ravik.local";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final EmailVerificationOtpRepository otpRepository = mock(EmailVerificationOtpRepository.class);
    private final EmailSender emailSender = mock(EmailSender.class);
    private final EmailVerificationServiceImpl service =
            new EmailVerificationServiceImpl(userRepository, otpRepository, emailSender,
                    new OtpEmailTemplate("support@ravik.co.ke"), 6, 10, 5, 60);
    private final Users user = new Users();

    @BeforeEach
    void setUp() {
        user.setId(UUID.randomUUID());
        user.setEmail(EMAIL);
        user.setEmailVerificationPending(true);
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
    }

    private EmailVerificationOtp existingCode(Instant sentAt, Instant expiresAt, int attempts) {
        EmailVerificationOtp record = new EmailVerificationOtp();
        record.setUserId(user.getId());
        record.setOtp("123456");
        record.setLastSentAt(sentAt);
        record.setExpiresAt(expiresAt);
        record.setAttempts(attempts);
        when(otpRepository.findByUserId(user.getId())).thenReturn(Optional.of(record));
        return record;
    }

    /** An email whose text and HTML both contain the code. */
    private static EmailMessage carrying(String otp) {
        return argThat(m -> m.text().contains(otp) && m.html().contains(otp));
    }

    private EmailVerificationOtp liveCode(int attempts) {
        return existingCode(Instant.now(), Instant.now().plusSeconds(600), attempts);
    }

    @Test
    void sendsTheSavedCode() {
        assertTrue(service.sendCode(EMAIL));

        ArgumentCaptor<EmailVerificationOtp> saved = ArgumentCaptor.forClass(EmailVerificationOtp.class);
        verify(otpRepository).save(saved.capture());
        assertTrue(saved.getValue().getOtp().matches("\\d{6}"));
        assertEquals(user.getId(), saved.getValue().getUserId());
        verify(emailSender).send(eq(EMAIL), carrying(saved.getValue().getOtp()));
    }

    @Test
    void resendAfterCooldownReusesTheRecordAndResetsAttempts() {
        EmailVerificationOtp record = existingCode(Instant.now().minusSeconds(61), Instant.now(), 5);

        service.sendCode(EMAIL);

        verify(otpRepository).save(record);
        assertEquals(0, record.getAttempts());
        assertTrue(record.getExpiresAt().isAfter(Instant.now()));
        verify(emailSender).send(eq(EMAIL), any());
    }

    @Test
    void doesNotResendWithinCooldown() {
        liveCode(0);

        assertTrue(service.sendCode(EMAIL));

        verify(otpRepository, never()).save(any());
        verifyNoInteractions(emailSender);
    }

    @Test
    void sendsNothingToVerifiedOrUnknownAccounts() {
        user.setEmailVerificationPending(false);
        assertTrue(service.sendCode(EMAIL));
        assertTrue(service.sendCode("nobody@ravik.local"));

        verifyNoInteractions(otpRepository, emailSender);
    }

    @Test
    void mailFailureIsReportedAndClearsTheCooldown() {
        doThrow(new MailSendException("down")).when(emailSender).send(any(), any());

        assertFalse(assertDoesNotThrow(() -> service.sendCode(EMAIL)));

        ArgumentCaptor<EmailVerificationOtp> saved = ArgumentCaptor.forClass(EmailVerificationOtp.class);
        verify(otpRepository, times(2)).save(saved.capture());
        assertNull(saved.getValue().getLastSentAt());
    }

    @Test
    void canResendImmediatelyAfterAFailedSend() {
        EmailVerificationOtp record = existingCode(null, Instant.now().plusSeconds(600), 0);

        assertTrue(service.sendCode(EMAIL));

        verify(emailSender).send(eq(EMAIL), carrying(record.getOtp()));
        assertNotNull(record.getLastSentAt());
    }

    @Test
    void correctCodeUnblocksTheAccount() {
        EmailVerificationOtp record = liveCode(4);

        service.verify(EMAIL, "123456");

        assertFalse(user.isEmailVerificationPending());
        verify(userRepository).save(user);
        verify(otpRepository).delete(record);
    }

    private void assertRejected(String otp) {
        assertThrows(InvalidOtpException.class, () -> service.verify(EMAIL, otp));
        verify(userRepository, never()).save(any());
    }

    @Test
    void wrongCodeIsRejectedAndCounted() {
        EmailVerificationOtp record = liveCode(0);

        assertRejected("000000");

        assertEquals(1, record.getAttempts());
        verify(otpRepository).save(record);
        assertTrue(user.isEmailVerificationPending());
    }

    @Test
    void correctCodeIsRejectedOnceAttemptsAreExhausted() {
        liveCode(5);
        assertRejected("123456");
    }

    @Test
    void expiredCodeIsRejected() {
        existingCode(Instant.now().minusSeconds(700), Instant.now().minusSeconds(100), 0);
        assertRejected("123456");
    }

    @Test
    void alreadyVerifiedAccountIsRejected() {
        user.setEmailVerificationPending(false);
        assertRejected("123456");
    }
}
