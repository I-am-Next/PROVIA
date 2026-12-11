package com.pm.notificationservice.delivery.template;

import com.pm.notificationservice.domain.model.Notification;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class EmailHtmlRenderer {

    public String render(Notification notification) {

        String title = escapeHtml(notification.getTitle());
        String message = escapeHtml(notification.getMessage())
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\n", "<br>");

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                    <title>%s</title>
                </head>
                <body style="
                    margin: 0;
                    padding: 32px 16px;
                    background-color: #f4f7f5;
                    font-family: Arial, Helvetica, sans-serif;
                    color: #18352b;
                ">
                    <table role="presentation"
                           width="100%%"
                           cellspacing="0"
                           cellpadding="0"
                           style="max-width: 600px; margin: 0 auto;">

                        <tr>
                            <td style="
                                background-color: #063d2b;
                                padding: 24px 32px;
                                border-radius: 12px 12px 0 0;
                            ">
                                <h1 style="
                                    margin: 0;
                                    color: #ffffff;
                                    font-size: 24px;
                                    font-weight: 700;
                                ">
                                    Provia
                                </h1>
                            </td>
                        </tr>

                        <tr>
                            <td style="
                                background-color: #ffffff;
                                padding: 36px 32px;
                                border: 1px solid #e5ebe7;
                                border-top: none;
                            ">
                                <h2 style="
                                    margin: 0 0 20px;
                                    font-size: 21px;
                                    line-height: 1.4;
                                    color: #18352b;
                                ">
                                    %s
                                </h2>

                                <p style="
                                    margin: 0;
                                    font-size: 15px;
                                    line-height: 1.8;
                                    color: #52645b;
                                ">
                                    %s
                                </p>
                            </td>
                        </tr>

                        <tr>
                            <td style="
                                padding: 24px 16px;
                                text-align: center;
                                color: #819087;
                                font-size: 12px;
                                line-height: 1.6;
                            ">
                                <p style="margin: 0;">
                                    This email was sent by Provia.
                                </p>
                                <p style="margin: 6px 0 0;">
                                    © Provia. All rights reserved.
                                </p>
                            </td>
                        </tr>

                    </table>
                </body>
                </html>
                """.formatted(title, title, message);
    }

    public String renderPlainText(Notification notification) {

        String title = StringUtils.hasText(notification.getTitle())
                ? notification.getTitle()
                : "Provia Notification";

        String message = StringUtils.hasText(notification.getMessage())
                ? notification.getMessage()
                : "";

        return title + "\n\n" + message
                + "\n\nProvia Notification Service";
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
