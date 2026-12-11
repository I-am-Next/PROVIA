package com.pm.notificationservice.application.service;

import com.pm.contracts.booking.BookingCreatedEvent;
import com.pm.contracts.common.enums.RecipientRole;
import com.pm.notificationservice.application.factory.admin.AdminNotificationFactory;
import com.pm.notificationservice.application.factory.booking.BookingNotificationFactory;
import com.pm.notificationservice.application.factory.chat.ChatNotificationFactory;
import com.pm.notificationservice.application.factory.escrow.EscrowNotificationFactory;
import com.pm.notificationservice.application.factory.payment.PaymentNotificationFactory;
import com.pm.notificationservice.application.factory.rating.RatingNotificationFactory;
import com.pm.notificationservice.application.factory.system.SystemNotificationFactory;
import com.pm.notificationservice.application.factory.wallet.WalletNotificationFactory;
import com.pm.notificationservice.domain.model.Notification;
import com.pm.notificationservice.domain.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationCreationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private BookingNotificationFactory bookingNotificationFactory;

    @Mock
    private PaymentNotificationFactory paymentNotificationFactory;

    @Mock
    private EscrowNotificationFactory escrowNotificationFactory;

    @Mock
    private WalletNotificationFactory walletNotificationFactory;

    @Mock
    private RatingNotificationFactory ratingNotificationFactory;

    @Mock
    private ChatNotificationFactory chatNotificationFactory;

    @Mock
    private SystemNotificationFactory systemNotificationFactory;

    @Mock
    private AdminNotificationFactory adminNotificationFactory;

    @InjectMocks
    private NotificationCreationServiceImpl notificationCreationService;

    @Test
    void shouldCreateNotificationsForCustomerAndProviderWhenBookingIsCreated() {

        // Arrange
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        BookingCreatedEvent event = mock(BookingCreatedEvent.class);

        when(event.bookingId()).thenReturn(bookingId);
        when(event.customerId()).thenReturn(customerId);
        when(event.providerId()).thenReturn(providerId);

        Notification customerNotification = mock(Notification.class);
        Notification providerNotification = mock(Notification.class);

        when(
                bookingNotificationFactory.bookingCreated(
                        customerId,
                        RecipientRole.CUSTOMER,
                        bookingId
                )
        ).thenReturn(customerNotification);

        when(
                bookingNotificationFactory.bookingCreated(
                        providerId,
                        RecipientRole.PROVIDER,
                        bookingId
                )
        ).thenReturn(providerNotification);

        // Act
        notificationCreationService.createBookingCreatedNotification(event);

        // Assert
        verify(bookingNotificationFactory).bookingCreated(
                customerId,
                RecipientRole.CUSTOMER,
                bookingId
        );

        verify(bookingNotificationFactory).bookingCreated(
                providerId,
                RecipientRole.PROVIDER,
                bookingId
        );

        verify(notificationRepository).save(customerNotification);

        verify(notificationRepository).save(providerNotification);
    }
}