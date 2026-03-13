package com.bookitnow.notification_service.service;

public interface NotificationDeliveryChannel {
    NotificationChannel channel();
    default boolean deliveryEnabled() {
        return true;
    }
    void send(NotificationDeliveryRequest request);
}
