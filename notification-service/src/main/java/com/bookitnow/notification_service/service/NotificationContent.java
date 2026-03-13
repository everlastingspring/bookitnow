package com.bookitnow.notification_service.service;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationContent {
    private final String subject;
    private final String emailMessage;
    private final String smsMessage;
}
