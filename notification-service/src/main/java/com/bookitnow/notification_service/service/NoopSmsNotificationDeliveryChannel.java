package com.bookitnow.notification_service.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@ConditionalOnProperty(name = "bookitnow.notification.channels.sms.enabled", havingValue = "false", matchIfMissing = true)
public class NoopSmsNotificationDeliveryChannel implements NotificationDeliveryChannel {

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public boolean deliveryEnabled() {
        return false;
    }

    @Override
    public void send(NotificationDeliveryRequest request) {
        log.info("SMS delivery disabled. Skipping notification send to recipient={}", request.getRecipient());
    }
}
