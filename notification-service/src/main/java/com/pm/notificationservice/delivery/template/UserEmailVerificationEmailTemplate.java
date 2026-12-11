package com.pm.notificationservice.delivery.template;

import com.pm.notificationservice.delivery.dto.UserEmailVerificationEmailData;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class UserEmailVerificationEmailTemplate {

    private static final DateTimeFormatter EXPIRY_FORMATTER =
            DateTimeFormatter
                    .ofPattern("dd MMMM yyyy 'at' HH:mm 'UTC'")
                    .withZone(ZoneOffset.UTC);

    public String subject() {
        return "Verify your email address | Provia";
    }

    public String renderPlainText(UserEmailVerificationEmailData data) {
        return """
                Hello %s,

                Welcome to Provia!

                Please verify your email address to activate your account.

                Use the link below:

                %s

                This verification link expires on %s.

                If you did not create a Provia account, you can safely ignore this email.

                The Provia Team
                """.formatted(
                data.recipientName(),
                data.verificationUrl(),
                EXPIRY_FORMATTER.format(data.expiresAt())
        );
    }

    public String renderHtml(UserEmailVerificationEmailData data) {

        String name = escapeHtml(data.recipientName());
        String verificationUrl = escapeHtml(data.verificationUrl());
        String expiry = escapeHtml(
                EXPIRY_FORMATTER.format(data.expiresAt())
        );

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Verify your Provia email</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f3f6f4;
                             font-family:Arial,Helvetica,sans-serif;color:#172b23;">

                    <table role="presentation" width="100%%" cellspacing="0"
                           cellpadding="0" style="padding:40px 12px;">
                        <tr>
                            <td align="center">

                                <table role="presentation" width="100%%"
                                       cellspacing="0" cellpadding="0"
                                       style="max-width:560px;background:#ffffff;
                                              border-radius:12px;overflow:hidden;">

                                    <tr>
                                        <td style="background:#063d2b;padding:28px 32px;">
                                            <h1 style="margin:0;color:#ffffff;
                                                       font-size:25px;">
                                                Provia
                                            </h1>
                                            <p style="margin:6px 0 0;color:#c7e5d6;
                                                      font-size:13px;">
                                                Local services, made easier
                                            </p>
                                        </td>
                                    </tr>

                                    <tr>
                                        <td style="padding:36px 32px;">
                                            <h2 style="margin:0 0 20px;font-size:22px;">
                                                Verify your email
                                            </h2>

                                            <p style="font-size:15px;line-height:1.7;">
                                                Hello %s,
                                            </p>

                                            <p style="font-size:15px;line-height:1.7;">
                                                Welcome to Provia. One last step:
                                                verify your email address so you
                                                can continue setting up your account.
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
                                                            Verify email address
                                                        </a>
                                                    </td>
                                                </tr>
                                            </table>

                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                This link expires on %s.
                                            </p>

                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                If the button does not work, copy
                                                and paste this link into your browser:
                                            </p>

                                            <p style="font-size:12px;line-height:1.6;
                                                      word-break:break-all;color:#007a45;">
                                                %s
                                            </p>

                                            <p style="font-size:13px;line-height:1.7;
                                                      color:#52645b;">
                                                If you did not create a Provia account,
                                                you can safely ignore this email.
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
                verificationUrl,
                expiry,
                verificationUrl
        );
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