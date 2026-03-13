package com.bookitnow.booking_service.repository;

import com.bookitnow.booking_service.entity.SeatReservation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatReservationRepository extends JpaRepository<SeatReservation, String> {
    Optional<SeatReservation> findByEventIdAndSeatNumber(String eventId, String seatNumber);
}
