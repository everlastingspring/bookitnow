package com.bookitnow.notification_service.service;

import com.bookitnow.notification_service.dto.NotificationResponse;
import com.bookitnow.notification_service.dto.UserContactResponse;
import com.bookitnow.notification_service.entity.Notification;
import com.bookitnow.notification_service.event.BookingCreatedEvent;
import com.bookitnow.notification_service.event.PaymentCompletedEvent;
import com.bookitnow.notification_service.repository.NotificationRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static java.util.stream.Collectors.joining;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long RETRY_DELAY_MINUTES = 5;

    private final NotificationRepository notificationRepository;
    private final List<NotificationDeliveryChannel> notificationDeliveryChannels;
    private final UserContactClient userContactClient;

    public void createBookingNotification(BookingCreatedEvent event) {
        NotificationContent content = NotificationContent.builder()
                .subject("Your booking is on hold")
                .emailMessage(String.format(
                        "Booking %s has been created for event %s, seat %s. Current status: %s. Complete payment before the reservation window closes.",
                        event.getBookingId(),
                        event.getEventId(),
                        event.getSeatNumber(),
                        event.getStatus()))
                .smsMessage(String.format(
                        "BookItNow: booking %s for seat %s is on hold. Complete payment before it expires.",
                        event.getBookingId(),
                        event.getSeatNumber()))
                .build();

        processAndStoreNotifications(event.getUserId(), "BOOKING_CREATED", content);
        log.info("Processed booking notification flow for bookingId={}", event.getBookingId());
    }

    public void createPaymentNotification(PaymentCompletedEvent event) {
        NotificationContent content = NotificationContent.builder()
                .subject("Your payment update")
                .emailMessage(String.format(
                        "Payment %s for booking %s completed with status %s for amount %s.",
                        event.getPaymentId(),
                        event.getBookingId(),
                        event.getStatus(),
                        event.getAmount()))
                .smsMessage(String.format(
                        "BookItNow: payment %s for booking %s is %s.",
                        event.getPaymentId(),
                        event.getBookingId(),
                        event.getStatus()))
                .build();

        processAndStoreNotifications(event.getUserId(), "PAYMENT_COMPLETED", content);
        log.info("Processed payment notification flow for paymentId={}", event.getPaymentId());
    }

    public List<NotificationResponse> getNotificationsByUserId(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Scheduled(fixedDelayString = "${bookitnow.notification.retry.fixed-delay-ms:60000}")
    @Transactional
    public void retryFailedNotifications() {
        List<Notification> retryableNotifications = notificationRepository
                .findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc("FAILED", LocalDateTime.now());

        for (Notification notification : retryableNotifications) {
            NotificationDeliveryChannel deliveryChannel = resolveDeliveryChannel(notification.getChannel());
            if (deliveryChannel == null) {
                log.warn("Skipping retry because no channel bean exists for channel={}", notification.getChannel());
                continue;
            }

            if (!deliveryChannel.deliveryEnabled()) {
                notification.setStatus("SKIPPED");
                notification.setLastError("Channel disabled during retry");
                notification.setNextAttemptAt(null);
                notificationRepository.save(notification);
                continue;
            }

            try {
                attemptDelivery(notification, deliveryChannel);
            } catch (RuntimeException exception) {
                log.warn("Retry attempt failed for notificationId={}", notification.getId(), exception);
            }
        }
    }

    private NotificationResponse mapToResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .userId(notification.getUserId())
                .type(notification.getType())
                .channel(notification.getChannel())
                .recipient(notification.getRecipient())
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .status(notification.getStatus())
                .createdAt(notification.getCreatedAt())
                .deliveredAt(notification.getDeliveredAt())
                .lastError(notification.getLastError())
                .build();
    }

    @Transactional
    private void processAndStoreNotifications(String userId, String type, NotificationContent content) {
        UserContactResponse userContact = userContactClient.getUserContact(userId);
        Map<NotificationChannel, NotificationDeliveryChannel> channels = notificationDeliveryChannels.stream()
                .collect(Collectors.toMap(
                        NotificationDeliveryChannel::channel,
                        channel -> channel,
                        (left, right) -> left,
                        () -> new EnumMap<>(NotificationChannel.class)));

        Arrays.stream(NotificationChannel.values()).forEach(channel ->
                processSingleNotification(channel, channels.get(channel), userContact, userId, type, content));
    }

    private void processSingleNotification(
            NotificationChannel channel,
            NotificationDeliveryChannel deliveryChannel,
            UserContactResponse userContact,
            String userId,
            String type,
            NotificationContent content) {

        if (deliveryChannel == null) {
            log.warn("No delivery channel bean configured for channel={}", channel);
            return;
        }

        String recipient = resolveRecipient(channel, userContact);
        String message = resolveMessage(channel, content);
        String dedupKey = buildDedupKey(userId, type, channel, recipient, content.getSubject(), message);

        Optional<Notification> existingNotification = notificationRepository.findByDedupKey(dedupKey);
        if (existingNotification.isPresent()) {
            Notification existing = existingNotification.get();
            if (!"FAILED".equals(existing.getStatus())) {
                log.info("Skipping duplicate notification for dedupKey={} status={}", dedupKey, existing.getStatus());
                return;
            }

            if (existing.getAttempts() >= MAX_ATTEMPTS) {
                log.warn("Skipping duplicate failed notification that exhausted retries: dedupKey={}", dedupKey);
                return;
            }
        }

        Notification notification = existingNotification.orElseGet(() -> notificationRepository.save(Notification.builder()
                .userId(userId)
                .type(type)
                .channel(channel.name())
                .recipient(recipient == null || recipient.isBlank() ? "UNAVAILABLE" : recipient)
                .subject(content.getSubject())
                .message(message)
                .status("PENDING")
                .dedupKey(dedupKey)
                .attempts(0)
                .build()));

        if (recipient == null || recipient.isBlank()) {
            notification.setStatus("SKIPPED");
            notification.setLastError(channel.name() + " recipient is unavailable for user " + userId);
            notification.setNextAttemptAt(null);
            notificationRepository.save(notification);
            return;
        }

        attemptDelivery(notification, deliveryChannel);
    }

    private String resolveRecipient(NotificationChannel channel, UserContactResponse userContact) {
        return switch (channel) {
            case EMAIL -> userContact.getEmail();
            case SMS -> userContact.getPhone();
        };
    }

    private String resolveMessage(NotificationChannel channel, NotificationContent content) {
        return switch (channel) {
            case EMAIL -> content.getEmailMessage();
            case SMS -> content.getSmsMessage();
        };
    }

    private NotificationDeliveryChannel resolveDeliveryChannel(String channelName) {
        try {
            NotificationChannel channel = NotificationChannel.valueOf(channelName);
            return notificationDeliveryChannels.stream()
                    .filter(candidate -> candidate.channel() == channel)
                    .findFirst()
                    .orElse(null);
        } catch (IllegalArgumentException exception) {
            log.warn("Unknown notification channel {}", channelName);
            return null;
        }
    }

    private void attemptDelivery(Notification notification, NotificationDeliveryChannel deliveryChannel) {
        try {
            notification.setAttempts(notification.getAttempts() + 1);
            deliveryChannel.send(NotificationDeliveryRequest.builder()
                    .channel(NotificationChannel.valueOf(notification.getChannel()))
                    .recipient(notification.getRecipient())
                    .subject(notification.getSubject())
                    .message(notification.getMessage())
                    .build());

            if (deliveryChannel.deliveryEnabled()) {
                notification.setStatus("SENT");
                notification.setDeliveredAt(LocalDateTime.now());
            } else {
                notification.setStatus("SKIPPED");
                notification.setDeliveredAt(null);
            }
            notification.setLastError(null);
            notification.setNextAttemptAt(null);
            notificationRepository.save(notification);
        } catch (RuntimeException exception) {
            notification.setStatus("FAILED");
            notification.setDeliveredAt(null);
            notification.setLastError(trimError(exception.getMessage()));
            notification.setNextAttemptAt(
                    notification.getAttempts() >= MAX_ATTEMPTS
                            ? null
                            : LocalDateTime.now().plusMinutes(RETRY_DELAY_MINUTES));
            notificationRepository.save(notification);
            throw exception;
        }
    }

    private String buildDedupKey(
            String userId,
            String type,
            NotificationChannel channel,
            String recipient,
            String subject,
            String message) {
        String raw = Stream.of(userId, type, channel.name(), nullSafe(recipient), nullSafe(subject), nullSafe(message))
                .collect(joining("|"));
        return sha256(raw);
    }

    private String sha256(String raw) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte value : digest) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", exception);
        }
    }

    private String nullSafe(String value) {
        return Objects.requireNonNullElse(value, "");
    }

    private String trimError(String error) {
        if (error == null) {
            return null;
        }
        return error.length() <= 2000 ? error : error.substring(0, 2000);
    }
}
