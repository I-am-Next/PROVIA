package com.pm.notificationservice.application.service;

public interface EmailDeliveryService {

    void send(
            String recipient,
            String subject,
            String plainTextBody,
            String htmlBody
    );
}
