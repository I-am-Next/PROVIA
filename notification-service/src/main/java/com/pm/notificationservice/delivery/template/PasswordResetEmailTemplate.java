package com.pm.notificationservice.delivery.template;

import com.pm.notificationservice.delivery.dto.PasswordResetEmailData;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class PasswordResetEmailTemplate {

    private static final DateTimeFormatter EXPIRY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy 'at' hh:mm a")
                    .withZone(ZoneId.of("Africa/Lagos"));

    public String subject() {
        return "Reset your Provia password";
    }

    public String renderPlainText(PasswordResetEmailData data) {
        String name = safeName(data.recipientName());

        return """
                Hello %s,

                We received a request to reset your Provia password.

                Use the link below to choose a new password:
                %s

                This link expires on %s and can only be used once.

                If you did not request a password reset, you can ignore this email.
                Your current password will remain unchanged.

                Provia
                Local services, made easier.
                """.formatted(
                name,
                data.resetUrl(),
                EXPIRY_FORMAT.format(data.expiresAt())
        );
    }

    public String renderHtml(PasswordResetEmailData data) {
        String name = escapeHtml(safeName(data.recipientName()));
        String resetUrl = escapeHtml(data.resetUrl());
        String expiry = escapeHtml(
                EXPIRY_FORMAT.format(data.expiresAt())
        );

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Reset your Provia password</title>
                </head>
                <body style="margin:0;padding:0;background:#f3f6f4;
                             font-family:Arial,Helvetica,sans-serif;color:#18352a;">
                    <table role="presentation" width="100%%" cellspacing="0"
                           cellpadding="0" style="padding:32px 12px;">
                        <tr>
                            <td align="center">
                                <table role="presentation" width="100%%"
                                       cellspacing="0" cellpadding="0"
                                       style="max-width:600px;background:#ffffff;
                                              border-radius:12px;overflow:hidden;">
                                    <tr>
                                        <td style="background:#03140f;padding:28px 32px;">
                                            <h1 style="margin:0;color:#00e676;
                                                       font-size:27px;">PROVIA</h1>
                                            <p style="margin:6px 0 0;color:#c7e5d6;
                                                      font-size:13px;">
                                                Local services, made easier
                                            </p>
                                        </td>
                                    </tr>
                                    <tr>
                                        <td style="padding:36px 32px;">
                                            <h2 style="margin:0 0 20px;font-size:22px;">
                                                Reset your password
                                            </h2>
                                            <p style="font-size:15px;line-height:1.7;">
                                                Hello %s,
                                            </p>
                                            <p style="font-size:15px;line-height:1.7;">
                                                We received a request to reset your
                                                Provia account password. Use the button
                                                below to choose a new password.
                                            </p>
                                            <table role="presentation" cellspacing="0"
                                                   cellpadding="0" style="margin:28px 0;">
                                                <tr>
                                                    <td bgcolor="#007a45"
                                                        style="border-radius:7px;">
                                                        <a href="%s"
                                                           style="display:inline-block;
                                                                  padding:14px 24px;
                                                                  color:#ffffff;
                                                                  text-decoration:none;
                                                                  font-weight:bold;">
                                                            Reset password
                                                        </a>
                                                    </td>
                                                </tr>
                                            </table>
                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                This link expires on %s and can only
                                                be used once.
                                            </p>
                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                If the button does not work, copy and
                                                paste this link into your browser:
                                            </p>
                                            <p style="font-size:12px;line-height:1.6;
                                                      word-break:break-all;color:#007a45;">
                                                %s
                                            </p>
                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                If you did not request this change,
                                                you can safely ignore this email.
                                                Your password will remain unchanged.
                                            </p>
                                        </td>
                                    </tr>
                                    <tr>
                                        <td style="background:#f3f6f4;padding:20px 32px;">
                                            <p style="margin:0;font-size:12px;
                                                      color:#718078;">
                                                © Provia. All rights reserved.
                                            </p>
                                        </td>
                                    </tr>
                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(
                name,
                resetUrl,
                expiry,
                resetUrl
        );
    }

    private String safeName(String value) {
        return value == null || value.isBlank()
                ? "there"
                : value.trim();
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
