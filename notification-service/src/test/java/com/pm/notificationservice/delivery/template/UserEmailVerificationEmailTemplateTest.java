package com.pm.notificationservice.delivery.template;

import com.pm.notificationservice.delivery.dto.UserEmailVerificationEmailData;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class UserEmailVerificationEmailTemplateTest {

    private final UserEmailVerificationEmailTemplate template =
            new UserEmailVerificationEmailTemplate();

    @Test
    void shouldRenderHtmlVerificationEmail() {

        UserEmailVerificationEmailData data =
                new UserEmailVerificationEmailData(
                        "user@example.com",
                        "Test User",
                        "https://provia.example/verify-email?token=abc123",
                        Instant.parse("2026-11-30T12:00:00Z")
                );

        String html = template.renderHtml(data);

        assertTrue(html.contains("Hello Test User"));
        assertTrue(html.contains("Verify email address"));
        assertTrue(html.contains("https://provia.example/verify-email?token=abc123"));
        assertTrue(html.contains("30 November 2026 at 12:00 UTC"));
    }

    @Test
    void shouldEscapeHtmlInRecipientName() {

        UserEmailVerificationEmailData data =
                new UserEmailVerificationEmailData(
                        "user@example.com",
                        "<script>alert('x')</script>",
                        "https://provia.example/verify-email?token=abc123",
                        Instant.parse("2026-11-30T12:00:00Z")
                );

        String html = template.renderHtml(data);

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
    }

    @Test
    void shouldRenderPlainTextEmail() {

        UserEmailVerificationEmailData data =
                new UserEmailVerificationEmailData(
                        "user@example.com",
                        "Test User",
                        "https://provia.example/verify-email?token=abc123",
                        Instant.parse("2026-11-30T12:00:00Z")
                );

        String plainText = template.renderPlainText(data);

        assertTrue(plainText.contains("Welcome to Provia"));
        assertTrue(plainText.contains("https://provia.example/verify-email?token=abc123"));
        assertTrue(plainText.contains("30 November 2026 at 12:00 UTC"));
    }
}