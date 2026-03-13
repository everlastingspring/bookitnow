package com.bookitnow.booking_service.consumer;

import com.bookitnow.booking_service.event.PaymentCompletedEvent;
import com.bookitnow.booking_service.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final BookingService bookingService;

    @KafkaListener(topics = "payment-events", groupId = "booking-service-group")
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("Received payment-events message for bookingId={}, status={}",
                event.getBookingId(), event.getStatus());

        if (!"SUCCESS".equalsIgnoreCase(event.getStatus())) {
            log.warn("Ignoring payment event with non-success status for bookingId={}",
                    event.getBookingId());
            return;
        }

        bookingService.confirmBookingFromPayment(event.getBookingId().toString());
    }
}
