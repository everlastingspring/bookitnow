package com.bookitnow.payment_service.service;

import com.bookitnow.payment_service.dto.BookingDetailsResponse;
import com.bookitnow.payment_service.exception.InvalidPaymentRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@Slf4j
public class BookingClient {

    private final RestClient restClient;

    public BookingClient(@Value("${payment.booking-service.base-url:http://localhost:8082}") String bookingServiceBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(bookingServiceBaseUrl)
                .build();
    }

    public BookingDetailsResponse getBookingById(String bookingId) {
        try {
            return restClient.get()
                    .uri("/api/bookings/{bookingId}", bookingId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new InvalidPaymentRequestException(
                                "Booking not payable or not found: " + bookingId);
                    })
                    .body(BookingDetailsResponse.class);
        } catch (RestClientResponseException exception) {
            log.warn("Booking lookup failed for bookingId={}, status={}",
                    bookingId, exception.getStatusCode());
            throw new InvalidPaymentRequestException("Booking not payable or not found: " + bookingId);
        } catch (InvalidPaymentRequestException exception) {
            throw exception;
        } catch (Exception exception) {
            log.error("Booking lookup failed unexpectedly for bookingId={}", bookingId, exception);
            throw new IllegalStateException("Failed to validate booking before payment");
        }
    }
}
