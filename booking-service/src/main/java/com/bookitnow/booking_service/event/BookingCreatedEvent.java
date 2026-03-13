package com.bookitnow.booking_service.event;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookingCreatedEvent {
    private String bookingId;
    private String userId;
    private String eventId;
    private String seatNumber;
    private String status;
}
