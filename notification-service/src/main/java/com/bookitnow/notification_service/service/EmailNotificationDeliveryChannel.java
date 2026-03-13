package com.bookitnow.notification_service.service;

import com.bookitnow.notification_service.config.NotificationProperties;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bookitnow.notification.channels.email.enabled", havingValue = "true")
public class EmailNotificationDeliveryChannel implements NotificationDeliveryChannel {

    private final JavaMailSender mailSender;
    private final NotificationProperties notificationProperties;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationDeliveryRequest request) {
        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(notificationProperties.getChannels().getEmail().getFromAddress());
            String replyTo = notificationProperties.getChannels().getEmail().getSupportReplyTo();
            if (replyTo != null && !replyTo.isBlank()) {
                helper.setReplyTo(replyTo);
            }
            helper.setTo(request.getRecipient());
            helper.setSubject(request.getSubject());
            helper.setText(request.getMessage(), false);
            mailSender.send(message);
        } catch (Exception exception) {
            throw new IllegalStateException("Email delivery failed for recipient " + request.getRecipient(), exception);
        }
    }
}
