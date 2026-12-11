package com.pm.authservice;

import com.pm.authservice.config.EmailVerificationProperties;
import com.pm.authservice.config.GoogleOidcProperties;
import com.pm.authservice.config.PasswordResetEncryptionProperties;
import com.pm.authservice.config.PasswordResetProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
        EmailVerificationProperties.class,
        PasswordResetProperties.class,
        PasswordResetEncryptionProperties.class,
        GoogleOidcProperties.class
})
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}