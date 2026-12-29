package net.ravik_cms.ravik_backend.common.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the branded one-time-code emails (email verification, password reset) from
 * {@code resources/email/otp-email.html}. Placeholders are {@code {{name}}}; every value is
 * HTML-escaped before it goes in.
 */
@Component
public class OtpEmailTemplate {
    private static final String TEMPLATE_PATH = "email/otp-email.html";
    private static final String BRAND = "Ravik CMS";

    private final String html;
    private final String supportEmail;

    public OtpEmailTemplate(@Value("${app.mail.support}") String supportEmail) {
        this.supportEmail = supportEmail;
        try {
            this.html = new ClassPathResource(TEMPLATE_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Missing email template " + TEMPLATE_PATH, e);
        }
    }

    public EmailMessage verifyEmail(String otp, long minutes) {
        return build("Verify your " + BRAND + " email", "Verify your email",
                "Enter this code on the verification page to confirm that this address is yours.",
                "Someone may have typed your address by mistake. You can ignore this email.",
                otp, minutes);
    }

    public EmailMessage passwordReset(String otp, long minutes) {
        return build("Your " + BRAND + " password reset code", "Reset your password",
                "Enter this code on the reset page, then choose a new password.",
                "Ignore this email. Your password stays the same unless someone enters this code.",
                otp, minutes);
    }

    private EmailMessage build(String subject, String title, String intro, String notRequested,
                               String otp, long minutes) {
        String validity = "Works for " + minutes + " minutes, one time only.";
        String noShare = "Don't share this code. Nobody from " + BRAND + " will ever ask you for it.";

        Map<String, String> values = new LinkedHashMap<>();
        values.put("subject", subject);
        values.put("title", title);
        values.put("intro", intro);
        values.put("code", otp);
        values.put("validity", validity);
        values.put("notRequested", notRequested);
        values.put("noShare", noShare);
        values.put("brand", BRAND);
        values.put("support", supportEmail);

        String body = html;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            body = body.replace("{{" + entry.getKey() + "}}", HtmlUtils.htmlEscape(entry.getValue()));
        }

        String text = String.join("\n\n",
                BRAND,
                title,
                intro,
                "Your code: " + otp,
                validity,
                "Didn't ask for this? " + notRequested,
                noShare,
                "Sent by " + BRAND + ". Need help? Write to " + supportEmail + ".");

        return new EmailMessage(subject, text, body);
    }
}
