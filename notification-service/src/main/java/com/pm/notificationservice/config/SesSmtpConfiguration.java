package com.pm.notificationservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class SesSmtpConfiguration {

    private final SesSmtpProperties properties;

    public SesSmtpConfiguration(SesSmtpProperties properties) {
        this.properties = properties;
    }

    @Bean
    public JavaMailSender javaMailSender() {

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost(properties.getSmtpHost());
        mailSender.setPort(properties.getSmtpPort());
        mailSender.setUsername(properties.getUsername());
        mailSender.setPassword(properties.getPassword());
        mailSender.setProtocol("smtp");
        mailSender.setDefaultEncoding("UTF-8");

        Properties mailProperties = mailSender.getJavaMailProperties();

        // SMTP authentication
        mailProperties.put("mail.smtp.auth", "true");

        // Implicit SSL/TLS for SMTP port 465
        mailProperties.put("mail.smtp.ssl.enable", "true");
        mailProperties.put("mail.smtp.ssl.protocols", "TLSv1.2");
        mailProperties.put("mail.smtp.ssl.checkserveridentity", "true");

        // STARTTLS must be disabled for implicit TLS
        mailProperties.put("mail.smtp.starttls.enable", "false");
        mailProperties.put("mail.smtp.starttls.required", "false");

        // SMTP connection timeout
        mailProperties.put(
                "mail.smtp.connectiontimeout",
                String.valueOf(properties.getConnectionTimeout())
        );

        // SMTP read timeout
        mailProperties.put(
                "mail.smtp.timeout",
                String.valueOf(properties.getTimeout())
        );

        // SMTP write timeout
        mailProperties.put(
                "mail.smtp.writetimeout",
                String.valueOf(properties.getWriteTimeout())
        );

        return mailSender;
    }
}
