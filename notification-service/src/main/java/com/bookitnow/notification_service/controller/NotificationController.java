package com.bookitnow.notification_service.controller;

import com.bookitnow.notification_service.dto.NotificationResponse;
import com.bookitnow.notification_service.service.NotificationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByUserId(
            @PathVariable String userId) {
        return ResponseEntity.ok(notificationService.getNotificationsByUserId(userId));
    }

    @GetMapping("/me")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @org.springframework.web.bind.annotation.RequestHeader("X-Authenticated-User-Id")
            String authenticatedUserId) {
        return ResponseEntity.ok(notificationService.getNotificationsByUserId(authenticatedUserId));
    }
}
