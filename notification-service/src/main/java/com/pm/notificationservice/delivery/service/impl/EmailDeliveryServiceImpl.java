
package com.pm.notificationservice.delivery.service.impl;

import com.pm.notificationservice.application.service.EmailDeliveryService;
import com.pm.notificationservice.config.SesSmtpProperties;
import com.pm.notificationservice.delivery.exception.EmailDeliveryException;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class EmailDeliveryServiceImpl implements EmailDeliveryService {

    private static final Logger log =
            LoggerFactory.getLogger(EmailDeliveryServiceImpl.class);

    private final JavaMailSender mailSender;
    private final SesSmtpProperties properties;

    public EmailDeliveryServiceImpl(
            JavaMailSender mailSender,
            SesSmtpProperties properties
    ) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(
            String recipient,
            String subject,
            String plainTextBody,
            String htmlBody
    ) {

        if (!properties.isEnabled()) {
            throw new EmailDeliveryException(
                    "Email delivery is currently disabled."
            );
        }

        if (!StringUtils.hasText(recipient)) {
            throw new IllegalArgumentException(
                    "Email recipient is required."
            );
        }

        if (!StringUtils.hasText(subject)) {
            throw new IllegalArgumentException(
                    "Email subject is required."
            );
        }

        if (!StringUtils.hasText(plainTextBody)
                && !StringUtils.hasText(htmlBody)) {
            throw new IllegalArgumentException(
                    "An email body is required."
            );
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    true,
                    "UTF-8"
            );

            helper.setFrom(properties.getFromAddress());
            helper.setTo(recipient);
            helper.setSubject(subject);

            if (StringUtils.hasText(htmlBody)) {
                helper.setText(
                        plainTextBody == null ? "" : plainTextBody,
                        htmlBody
                );
            } else {
                helper.setText(plainTextBody, false);
            }

            log.info("========== SES MIME DIAGNOSTICS ==========");

            log.info("Configured From: {}", properties.getFromAddress());

            log.info("MIME From: {}",
                    java.util.Arrays.toString(mimeMessage.getFrom()));

            log.info("MIME Sender: {}", mimeMessage.getSender());

            log.info("MIME Reply-To: {}",
                    java.util.Arrays.toString(mimeMessage.getReplyTo()));

            log.info("MIME Recipients: {}",
                    java.util.Arrays.toString(mimeMessage.getAllRecipients()));

            log.info("MIME Message-ID: {}", mimeMessage.getMessageID());

            java.util.Enumeration<jakarta.mail.Header> headers =
                    mimeMessage.getAllHeaders();

            while (headers.hasMoreElements()) {
                jakarta.mail.Header header = headers.nextElement();
                String headerName = header.getName();

                if (headerName.equalsIgnoreCase("From")
                        || headerName.equalsIgnoreCase("Sender")
                        || headerName.equalsIgnoreCase("Reply-To")
                        || headerName.equalsIgnoreCase("Return-Path")
                        || headerName.toLowerCase(java.util.Locale.ROOT).startsWith("x-ses-")) {

                    log.info("MIME Header: {} = {}", headerName, header.getValue());
                }
            }

            log.info("========== END SES MIME DIAGNOSTICS ==========");

            mailSender.send(mimeMessage);

            log.info(
                    "Email accepted by the configured SMTP provider."
            );

        } catch (MessagingException | MailException exception) {

            log.error("Email delivery attempt failed.", exception);

            throw new EmailDeliveryException(
                    "Unable to deliver email through the configured mail provider.",
                    exception
            );
        }
    }
}
