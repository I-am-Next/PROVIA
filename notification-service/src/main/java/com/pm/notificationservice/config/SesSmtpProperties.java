
package com.pm.notificationservice.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConfigurationProperties(prefix = "notification.email")
public class SesSmtpProperties {

    private boolean enabled = false;

    private String fromAddress;

    private String smtpHost = "email-smtp.eu-north-1.amazonaws.com";

    private int smtpPort = 465;

    private String username;

    private String password;

    private int connectionTimeout = 30000;

    private int timeout = 30000;

    private int writeTimeout = 30000;

    @PostConstruct
    public void validate() {

        if (!enabled) {
            return;
        }

        if (!StringUtils.hasText(smtpHost)) {
            throw new IllegalStateException(
                    "SES SMTP host must be configured when email delivery is enabled."
            );
        }

        if (!StringUtils.hasText(username)) {
            throw new IllegalStateException(
                    "SES SMTP username must be configured when email delivery is enabled."
            );
        }

        if (!StringUtils.hasText(password)) {
            throw new IllegalStateException(
                    "SES SMTP password must be configured when email delivery is enabled."
            );
        }

        if (!StringUtils.hasText(fromAddress)) {
            throw new IllegalStateException(
                    "SES sender email address must be configured when email delivery is enabled."
            );
        }

        if (smtpPort != 465) {
            throw new IllegalStateException(
                    "SES SMTP must use port 465 with the configured implicit SSL/TLS connection."
            );
        }

        if (connectionTimeout <= 0 || timeout <= 0 || writeTimeout <= 0) {
            throw new IllegalStateException(
                    "SES SMTP timeouts must be greater than zero."
            );
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getFromAddress() {
        return fromAddress;
    }

    public void setFromAddress(String fromAddress) {
        this.fromAddress = fromAddress;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public void setSmtpHost(String smtpHost) {
        this.smtpHost = smtpHost;
    }

    public int getSmtpPort() {
        return smtpPort;
    }

    public void setSmtpPort(int smtpPort) {
        this.smtpPort = smtpPort;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getConnectionTimeout() {
        return connectionTimeout;
    }

    public void setConnectionTimeout(int connectionTimeout) {
        this.connectionTimeout = connectionTimeout;
    }

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public int getWriteTimeout() {
        return writeTimeout;
    }

    public void setWriteTimeout(int writeTimeout) {
        this.writeTimeout = writeTimeout;
    }
}
