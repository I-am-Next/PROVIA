package com.pm.notificationservice;

import com.pm.notificationservice.config.AdminInvitationEmailProperties;
import com.pm.notificationservice.config.NotificationKafkaProperties;
import com.pm.notificationservice.config.PasswordResetEmailProperties;
import com.pm.notificationservice.config.UserEmailVerificationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients
@EnableConfigurationProperties({
        NotificationKafkaProperties.class,
        AdminInvitationEmailProperties.class,
        UserEmailVerificationProperties.class,
        PasswordResetEmailProperties.class
})
@EnableScheduling
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                NotificationServiceApplication.class,
                args
        );
    }
}
