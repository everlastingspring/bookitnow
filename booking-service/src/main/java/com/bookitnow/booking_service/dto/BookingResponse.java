package com.bookitnow.booking_service.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookingResponse {
    private String bookingId;
    private String userId;
    private String eventId;
    private String seatNumber;
    private String status;
    private LocalDateTime createdAt;
    private String message;
}
