package com.bookitnow.booking_service.repository;

import com.bookitnow.booking_service.entity.Booking;
import com.bookitnow.booking_service.entity.BookingStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, String> {
    List<Booking> findByUserId(String userId);
    List<Booking> findByEventId(String eventId);
    List<Booking> findByEventIdAndSeatNumberAndStatusInOrderByCreatedAtDesc(
        String eventId, String seatNumber, Set<BookingStatus> statuses);
    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, LocalDateTime createdAt);
    boolean existsByEventIdAndSeatNumberAndStatus(
        String eventId, String seatNumber, BookingStatus status);
}
