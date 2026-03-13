package com.bookitnow.notification_service.service;

import com.bookitnow.notification_service.config.NotificationProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${bookitnow.notification.channels.sms.enabled:false}' == 'true' and " +
        "'${bookitnow.notification.channels.sms.provider:twilio}' == 'twilio'")
public class TwilioSmsNotificationDeliveryChannel implements NotificationDeliveryChannel {

    private final RestClient.Builder restClientBuilder;
    private final NotificationProperties notificationProperties;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public void send(NotificationDeliveryRequest request) {
        NotificationProperties.Twilio twilio = notificationProperties.getChannels().getSms().getTwilio();
        String accountSid = twilio.getAccountSid();
        String authToken = twilio.getAuthToken();

        if (accountSid == null || accountSid.isBlank() || authToken == null || authToken.isBlank()) {
            throw new IllegalStateException("Twilio SMS delivery is enabled but account credentials are missing");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", request.getRecipient());
        form.add("From", notificationProperties.getChannels().getSms().getFromNumber());
        form.add("Body", request.getMessage());

        restClientBuilder.build()
                .post()
                .uri(twilio.getBaseUrl() + "/2010-04-01/Accounts/" + accountSid + "/Messages.json")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .headers(headers -> headers.setBasicAuth(accountSid, authToken))
                .body(form)
                .retrieve()
                .toBodilessEntity();
    }
}
