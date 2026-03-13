package com.bookitnow.notification_service.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingCreatedEvent {
    private String bookingId;
    private String userId;
    private String eventId;
    private String seatNumber;
    private String status;
}
