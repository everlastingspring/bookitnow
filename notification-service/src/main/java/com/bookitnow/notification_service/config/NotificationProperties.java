package com.bookitnow.notification_service.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "bookitnow.notification")
public class NotificationProperties {

    private Channels channels = new Channels();
    private Services services = new Services();

    @Getter
    @Setter
    public static class Channels {
        private Email email = new Email();
        private Sms sms = new Sms();
    }

    @Getter
    @Setter
    public static class Email {
        private boolean enabled;
        private String fromAddress;
        private String supportReplyTo;
    }

    @Getter
    @Setter
    public static class Sms {
        private boolean enabled;
        private String provider;
        private String fromNumber;
        private Twilio twilio = new Twilio();
    }

    @Getter
    @Setter
    public static class Twilio {
        private String accountSid;
        private String authToken;
        private String baseUrl;
    }

    @Getter
    @Setter
    public static class Services {
        private String userServiceBaseUrl;
    }
}
