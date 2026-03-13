package com.bookitnow.user_service.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserResponse {
    private String id;
    private String email;
    private String fullName;
    private String phone;
    private LocalDateTime createdAt;
}
