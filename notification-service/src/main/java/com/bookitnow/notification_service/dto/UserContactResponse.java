package com.bookitnow.notification_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserContactResponse {
    private String id;
    private String email;
    private String fullName;
    private String phone;
}
