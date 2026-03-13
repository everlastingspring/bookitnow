package com.bookitnow.payment_service.service;

import com.bookitnow.payment_service.entity.OutboxStatus;
import com.bookitnow.payment_service.entity.PaymentOutboxEvent;
import com.bookitnow.payment_service.event.PaymentCompletedEvent;
import com.bookitnow.payment_service.repository.PaymentOutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentOutboxService {

    private static final int MAX_PUBLISH_ATTEMPTS = 5;

    private final PaymentOutboxEventRepository paymentOutboxEventRepository;
    private final KafkaTemplate<String, PaymentCompletedEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PaymentOutboxEvent createPendingEvent(
            PaymentCompletedEvent event,
            String topic,
            String eventKey) {
        PaymentOutboxEvent outboxEvent = new PaymentOutboxEvent();
        outboxEvent.setPaymentId(event.getPaymentId());
        outboxEvent.setTopic(topic);
        outboxEvent.setEventKey(eventKey);
        outboxEvent.setPayload(serialize(event));
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setAttempts(0);
        return paymentOutboxEventRepository.save(outboxEvent);
    }

    @Scheduled(fixedDelayString = "${payment.outbox.publisher-fixed-delay-ms:5000}")
    public void publishPendingEvents() {
        List<PaymentOutboxEvent> pendingEvents = paymentOutboxEventRepository
                .findTop20ByStatusInOrderByCreatedAtAsc(List.of(OutboxStatus.PENDING, OutboxStatus.FAILED));

        if (pendingEvents.isEmpty()) {
            return;
        }

        for (PaymentOutboxEvent outboxEvent : pendingEvents) {
            publishSingleEvent(outboxEvent);
        }
    }

    @Transactional
    public void publishSingleEvent(PaymentOutboxEvent outboxEvent) {
        if (outboxEvent.getAttempts() >= MAX_PUBLISH_ATTEMPTS) {
            log.error("Skipping payment outbox event after max attempts: outboxId={}, paymentId={}",
                    outboxEvent.getId(), outboxEvent.getPaymentId());
            return;
        }

        try {
            PaymentCompletedEvent event =
                    objectMapper.readValue(outboxEvent.getPayload(), PaymentCompletedEvent.class);
            kafkaTemplate.send(outboxEvent.getTopic(), outboxEvent.getEventKey(), event).get();

            outboxEvent.setStatus(OutboxStatus.PUBLISHED);
            outboxEvent.setPublishedAt(LocalDateTime.now());
            outboxEvent.setLastError(null);
            outboxEvent.setAttempts(outboxEvent.getAttempts() + 1);
            paymentOutboxEventRepository.save(outboxEvent);

            log.info("Published payment outbox event: outboxId={}, paymentId={}",
                    outboxEvent.getId(), outboxEvent.getPaymentId());
        } catch (Exception exception) {
            outboxEvent.setStatus(OutboxStatus.FAILED);
            outboxEvent.setAttempts(outboxEvent.getAttempts() + 1);
            outboxEvent.setLastError(truncateError(exception.getMessage()));
            paymentOutboxEventRepository.save(outboxEvent);

            log.error("Failed to publish payment outbox event: outboxId={}, paymentId={}",
                    outboxEvent.getId(), outboxEvent.getPaymentId(), exception);
        }
    }

    private String serialize(PaymentCompletedEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize payment outbox event", exception);
        }
    }

    private String truncateError(String message) {
        if (message == null) {
            return "Unknown publish failure";
        }
        return message.length() > 2000 ? message.substring(0, 2000) : message;
    }
}
