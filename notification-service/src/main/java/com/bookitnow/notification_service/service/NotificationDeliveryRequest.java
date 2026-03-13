package com.bookitnow.notification_service.service;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationDeliveryRequest {
    private final NotificationChannel channel;
    private final String recipient;
    private final String subject;
    private final String message;
}
