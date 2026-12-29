package net.ravik_cms.ravik_backend.common.mail;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OtpEmailTemplateTest {
    private final OtpEmailTemplate template = new OtpEmailTemplate("support@ravik.co.ke");

    private static void assertCommon(EmailMessage email) {
        for (String part : new String[]{email.html(), email.text()}) {
            assertTrue(part.contains("482913"), "code");
            assertTrue(part.contains("Works for 10 minutes, one time only."), "validity");
            assertTrue(part.contains("support@ravik.co.ke"), "support address");
            assertFalse(part.contains("{{"), "unfilled placeholder");
        }
        assertTrue(email.html().contains("src=\"cid:" + SmtpEmailSender.LOGO_CID + "\""));
        assertTrue(email.html().contains("href=\"mailto:support@ravik.co.ke\""));
        assertTrue(email.html().contains("alt=\"Ravik CMS\""));
    }

    @Test
    void verifyEmail() {
        EmailMessage email = template.verifyEmail("482913", 10);

        assertEquals("Verify your Ravik CMS email", email.subject());
        assertTrue(email.html().contains("Verify your email"));
        assertTrue(email.text().contains("Someone may have typed your address by mistake."));
        assertCommon(email);
    }

    @Test
    void passwordReset() {
        EmailMessage email = template.passwordReset("482913", 10);

        assertEquals("Your Ravik CMS password reset code", email.subject());
        assertTrue(email.html().contains("Reset your password"));
        assertTrue(email.text().contains("Your password stays the same unless someone enters this code."));
        assertCommon(email);
    }

    @Test
    void escapesValuesInTheHtml() {
        EmailMessage email = new OtpEmailTemplate("<b>x</b>@ravik.co.ke").verifyEmail("1&2", 10);

        assertTrue(email.html().contains("1&amp;2"));
        assertTrue(email.html().contains("&lt;b&gt;x&lt;/b&gt;@ravik.co.ke"));
        assertFalse(email.html().contains("<b>x</b>"));
        // The plain-text part is not HTML, so it is left as is.
        assertTrue(email.text().contains("1&2"));
    }
}
