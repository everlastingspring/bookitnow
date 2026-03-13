package com.bookitnow.notification_service.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@ConditionalOnProperty(name = "bookitnow.notification.channels.email.enabled", havingValue = "false", matchIfMissing = true)
public class NoopEmailNotificationDeliveryChannel implements NotificationDeliveryChannel {

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean deliveryEnabled() {
        return false;
    }

    @Override
    public void send(NotificationDeliveryRequest request) {
        log.info("Email delivery disabled. Skipping notification send to recipient={}", request.getRecipient());
    }
}
