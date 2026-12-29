package net.ravik_cms.ravik_backend.common.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * {@link EmailSender} backed by Spring Mail / JavaMailSender (SMTP). Configured via the
 * {@code spring.mail.*} properties and {@code app.mail.from}.
 * <p>
 * The logo is attached inline rather than linked, so it shows without the recipient's client
 * fetching remote images, and as a PNG because Gmail and Outlook don't render SVG.
 */
@Component
public class SmtpEmailSender implements EmailSender {
    /** Content-ID the HTML templates use for the logo: {@code <img src="cid:ravik-logo">}. */
    public static final String LOGO_CID = "ravik-logo";
    private static final ClassPathResource LOGO = new ClassPathResource("email/ravik-logo.png");

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpEmailSender(JavaMailSender mailSender, @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public void send(String to, EmailMessage email) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(email.subject());
            helper.setText(email.text(), email.html());
            if (LOGO.exists()) {
                helper.addInline(LOGO_CID, LOGO, "image/png");
            }
        } catch (MessagingException e) {
            throw new MailPreparationException("Could not build email to " + to, e);
        }
        mailSender.send(message);
    }
}
