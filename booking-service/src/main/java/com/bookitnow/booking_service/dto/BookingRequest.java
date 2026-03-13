package com.bookitnow.booking_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookingRequest {

    private String userId;

    @NotBlank(message = "Event ID is required")
    private String eventId;

    @NotBlank(message = "Seat number is required")
    private String seatNumber;
}
