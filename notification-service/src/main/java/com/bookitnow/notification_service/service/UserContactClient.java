package com.bookitnow.notification_service.service;

import com.bookitnow.notification_service.dto.UserContactResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class UserContactClient {

    private final RestClient.Builder restClientBuilder;

    @Value("${bookitnow.notification.services.user-service-base-url}")
    private String userServiceBaseUrl;

    public UserContactResponse getUserContact(String userId) {
        return restClientBuilder.build()
                .get()
                .uri(userServiceBaseUrl + "/api/users/" + userId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(UserContactResponse.class);
    }
}
