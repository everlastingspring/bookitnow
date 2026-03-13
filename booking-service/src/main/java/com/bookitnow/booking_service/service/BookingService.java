package com.bookitnow.booking_service.service;

import com.bookitnow.booking_service.dto.BookingRequest;
import com.bookitnow.booking_service.dto.BookingResponse;
import com.bookitnow.booking_service.entity.Booking;
import com.bookitnow.booking_service.entity.SeatReservation;
import com.bookitnow.booking_service.entity.SeatReservationStatus;
import com.bookitnow.booking_service.entity.BookingStatus;
import com.bookitnow.booking_service.event.BookingCreatedEvent;
import com.bookitnow.booking_service.exception.BookingNotFoundException;
import com.bookitnow.booking_service.exception.InvalidBookingStateException;
import com.bookitnow.booking_service.repository.BookingRepository;
import com.bookitnow.booking_service.repository.SeatReservationRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate;

    private static final String SEAT_LOCK_PREFIX = "seat-lock:";
    private static final long LOCK_TTL_MINUTES = 10;
    private static final String BOOKING_EVENTS_TOPIC = "booking-events";

    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        LocalDateTime expiryTime = LocalDateTime.now().plusMinutes(LOCK_TTL_MINUTES);
        releaseExpiredSeatReservationIfNeeded(request.getEventId(), request.getSeatNumber());

        if (hasActiveSeatReservation(request.getEventId(), request.getSeatNumber())) {
            log.warn("Seat already reserved in database: eventId={}, seat={}",
                    request.getEventId(), request.getSeatNumber());
            return BookingResponse.builder()
                    .status("FAILED")
                    .message("Seat " + request.getSeatNumber()
                            + " is already reserved. Please choose another seat.")
                    .build();
        }

        String lockKey = buildSeatLockKey(request.getEventId(), request.getSeatNumber());

        // Try to acquire Redis distributed lock
        Boolean lockAcquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, request.getUserId(),
                        LOCK_TTL_MINUTES, TimeUnit.MINUTES);

        if (Boolean.FALSE.equals(lockAcquired)) {
            log.warn("Seat already locked: eventId={}, seat={}",
                    request.getEventId(), request.getSeatNumber());
            return BookingResponse.builder()
                    .status("FAILED")
                    .message("Seat " + request.getSeatNumber()
                            + " is already reserved. Please choose another seat.")
                    .build();
        }

        // Lock acquired — save booking
        Booking booking = Booking.builder()
                .userId(request.getUserId())
                .eventId(request.getEventId())
                .seatNumber(request.getSeatNumber())
                .status(BookingStatus.PENDING)
                .build();

        Booking saved;
        try {
            saved = bookingRepository.save(booking);
            reserveSeat(saved, expiryTime);
            log.info("Booking created: bookingId={}, seat={}",
                    saved.getId(), saved.getSeatNumber());
        } catch (DataIntegrityViolationException exception) {
            redisTemplate.delete(lockKey);
            log.warn("Seat reservation unique constraint blocked booking: eventId={}, seat={}",
                    request.getEventId(), request.getSeatNumber());
            return BookingResponse.builder()
                    .status("FAILED")
                    .message("Seat " + request.getSeatNumber()
                            + " is already reserved. Please choose another seat.")
                    .build();
        }

        publishBookingEvent(saved);

        return mapToResponse(saved, "Booking created successfully. Complete payment within 10 minutes.");
    }

    public BookingResponse getBookingById(String id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + id));
        return mapToResponse(booking, null);
    }

    public List<BookingResponse> getBookingsByUserId(String userId) {
        return bookingRepository.findByUserId(userId)
                .stream()
                .map(b -> mapToResponse(b, null))
                .collect(Collectors.toList());
    }

    public BookingResponse confirmBooking(String bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new InvalidBookingStateException(
                    "Booking " + bookingId + " cannot be confirmed from state " + booking.getStatus());
        }

        Booking saved = confirmBookingInternal(booking);
        return mapToResponse(saved, "Booking confirmed successfully.");
    }

    @Transactional
    public BookingResponse cancelBooking(String bookingId, String authenticatedUserId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        if (!authenticatedUserId.equals(booking.getUserId())) {
            throw new InvalidBookingStateException(
                    "Booking " + bookingId + " does not belong to the authenticated user");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return mapToResponse(booking, "Booking already cancelled.");
        }
        if (booking.getStatus() == BookingStatus.EXPIRED) {
            throw new InvalidBookingStateException("Expired bookings cannot be cancelled: " + bookingId);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.save(booking);
        releaseSeatReservation(saved);
        redisTemplate.delete(buildSeatLockKey(saved.getEventId(), saved.getSeatNumber()));
        publishBookingEvent(saved);

        log.info("Booking cancelled and seat released: bookingId={}", saved.getId());
        return mapToResponse(saved, "Booking cancelled.");
    }

    public void confirmBookingFromPayment(String bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            log.info("Booking already confirmed, skipping duplicate payment event: bookingId={}", bookingId);
            return;
        }

        if (booking.getStatus() == BookingStatus.EXPIRED || booking.getStatus() == BookingStatus.CANCELLED) {
            log.warn("Ignoring payment event for non-confirmable booking: bookingId={}, status={}",
                    bookingId, booking.getStatus());
            return;
        }

        confirmBookingInternal(booking);
    }

    @Scheduled(fixedDelayString = "${booking.expiry.fixed-delay-ms:60000}")
    @Transactional
    public void expireStalePendingBookings() {
        LocalDateTime pendingCutoff = LocalDateTime.now().minusMinutes(LOCK_TTL_MINUTES);
        List<Booking> staleBookings = bookingRepository.findByStatusAndCreatedAtBefore(
                BookingStatus.PENDING, pendingCutoff);

        for (Booking booking : staleBookings) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            releaseSeatReservation(booking);
            redisTemplate.delete(buildSeatLockKey(booking.getEventId(), booking.getSeatNumber()));
            log.info("Expired stale booking and released seat lock: bookingId={}", booking.getId());
        }
    }

    @Transactional
    private Booking confirmBookingInternal(Booking booking) {
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setConfirmedAt(LocalDateTime.now());
        Booking saved = bookingRepository.save(booking);
        confirmSeatReservation(booking);

        // Release Redis lock on confirmation
        redisTemplate.delete(buildSeatLockKey(booking.getEventId(), booking.getSeatNumber()));
        log.info("Booking confirmed and seat lock released: bookingId={}", booking.getId());

        return saved;
    }

    private void reserveSeat(Booking booking, LocalDateTime expiryTime) {
        SeatReservation reservation = seatReservationRepository
                .findByEventIdAndSeatNumber(booking.getEventId(), booking.getSeatNumber())
                .orElseGet(() -> SeatReservation.builder()
                        .eventId(booking.getEventId())
                        .seatNumber(booking.getSeatNumber())
                        .build());

        reservation.setBookingId(booking.getId());
        reservation.setUserId(booking.getUserId());
        reservation.setStatus(SeatReservationStatus.PENDING);
        reservation.setExpiresAt(expiryTime);
        seatReservationRepository.save(reservation);
    }

    private void confirmSeatReservation(Booking booking) {
        SeatReservation reservation = seatReservationRepository
                .findByEventIdAndSeatNumber(booking.getEventId(), booking.getSeatNumber())
                .orElseThrow(() -> new InvalidBookingStateException(
                        "Seat reservation not found for booking " + booking.getId()));

        reservation.setBookingId(booking.getId());
        reservation.setUserId(booking.getUserId());
        reservation.setStatus(SeatReservationStatus.CONFIRMED);
        reservation.setExpiresAt(null);
        seatReservationRepository.save(reservation);
    }

    private void releaseSeatReservation(Booking booking) {
        seatReservationRepository.findByEventIdAndSeatNumber(booking.getEventId(), booking.getSeatNumber())
                .ifPresent(reservation -> {
                    if (booking.getId().equals(reservation.getBookingId())
                            && (reservation.getStatus() == SeatReservationStatus.PENDING
                            || reservation.getStatus() == SeatReservationStatus.CONFIRMED)) {
                        reservation.setBookingId(null);
                        reservation.setUserId(null);
                        reservation.setStatus(SeatReservationStatus.AVAILABLE);
                        reservation.setExpiresAt(null);
                        seatReservationRepository.save(reservation);
                    }
                });
    }

    private void releaseExpiredSeatReservationIfNeeded(String eventId, String seatNumber) {
        seatReservationRepository.findByEventIdAndSeatNumber(eventId, seatNumber)
                .ifPresent(reservation -> {
                    if (reservation.getStatus() == SeatReservationStatus.PENDING
                            && reservation.getExpiresAt() != null
                            && reservation.getExpiresAt().isBefore(LocalDateTime.now())) {
                        reservation.setBookingId(null);
                        reservation.setUserId(null);
                        reservation.setStatus(SeatReservationStatus.AVAILABLE);
                        reservation.setExpiresAt(null);
                        seatReservationRepository.save(reservation);
                        log.info("Released expired seat reservation: eventId={}, seat={}", eventId, seatNumber);
                    }
                });
    }

    private boolean hasActiveSeatReservation(String eventId, String seatNumber) {
        return seatReservationRepository.findByEventIdAndSeatNumber(eventId, seatNumber)
                .map(reservation -> reservation.getStatus() == SeatReservationStatus.CONFIRMED
                        || (reservation.getStatus() == SeatReservationStatus.PENDING
                        && reservation.getExpiresAt() != null
                        && reservation.getExpiresAt().isAfter(LocalDateTime.now())))
                .orElse(false);
    }

    private String buildSeatLockKey(String eventId, String seatNumber) {
        return SEAT_LOCK_PREFIX + eventId + ":" + seatNumber;
    }

    private void publishBookingEvent(Booking booking) {
        BookingCreatedEvent event = BookingCreatedEvent.builder()
                .bookingId(booking.getId())
                .userId(booking.getUserId())
                .eventId(booking.getEventId())
                .seatNumber(booking.getSeatNumber())
                .status(booking.getStatus().name())
                .build();

        kafkaTemplate.send(BOOKING_EVENTS_TOPIC, booking.getId(), event);
        log.info("Booking event published to Kafka: bookingId={}, status={}", booking.getId(), booking.getStatus());
    }

    private BookingResponse mapToResponse(Booking booking, String message) {
        return BookingResponse.builder()
                .bookingId(booking.getId())
                .userId(booking.getUserId())
                .eventId(booking.getEventId())
                .seatNumber(booking.getSeatNumber())
                .status(booking.getStatus().name())
                .createdAt(booking.getCreatedAt())
                .message(message)
                .build();
    }
}
