package com.bookitnow.notification_service.consumer;

import com.bookitnow.notification_service.event.BookingCreatedEvent;
import com.bookitnow.notification_service.event.PaymentCompletedEvent;
import com.bookitnow.notification_service.service.NotificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "booking-events", groupId = "notification-group")
    public void consumeBookingEvent(String payload) {
        try {
            BookingCreatedEvent event = objectMapper.readValue(payload, BookingCreatedEvent.class);
            notificationService.createBookingNotification(event);
            log.info("Processed booking-events message for bookingId={}", event.getBookingId());
        } catch (JsonProcessingException exception) {
            log.error("Failed to parse booking-events payload: {}", payload, exception);
            throw new IllegalArgumentException("Invalid booking event payload", exception);
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-group")
    public void consumePaymentEvent(String payload) {
        try {
            PaymentCompletedEvent event = objectMapper.readValue(payload, PaymentCompletedEvent.class);
            notificationService.createPaymentNotification(event);
            log.info("Processed payment-events message for bookingId={}", event.getBookingId());
        } catch (JsonProcessingException exception) {
            log.error("Failed to parse payment-events payload: {}", payload, exception);
            throw new IllegalArgumentException("Invalid payment event payload", exception);
        }
    }
}
