package com.bookitnow.payment_service.service;

import com.bookitnow.payment_service.dto.BookingDetailsResponse;
import com.bookitnow.payment_service.dto.CreatePaymentOrderRequest;
import com.bookitnow.payment_service.dto.PaymentGatewayFailureRequest;
import com.bookitnow.payment_service.dto.PaymentOrderResponse;
import com.bookitnow.payment_service.dto.PaymentResponse;
import com.bookitnow.payment_service.dto.VerifyPaymentRequest;
import com.bookitnow.payment_service.entity.Payment;
import com.bookitnow.payment_service.entity.PaymentStatus;
import com.bookitnow.payment_service.event.PaymentCompletedEvent;
import com.bookitnow.payment_service.exception.DuplicatePaymentException;
import com.bookitnow.payment_service.exception.InvalidPaymentRequestException;
import com.bookitnow.payment_service.exception.PaymentGatewayException;
import com.bookitnow.payment_service.exception.PaymentNotFoundException;
import com.bookitnow.payment_service.repository.PaymentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private static final String PAYMENT_TOPIC = "payment-events";

    private final PaymentRepository paymentRepository;
    private final PaymentOutboxService paymentOutboxService;
    private final BookingClient bookingClient;
    private final PaymentGateway paymentGateway;
    private final ObjectMapper objectMapper;

    @Transactional
    public PaymentOrderResponse createPaymentOrder(CreatePaymentOrderRequest request) {
        BookingDetailsResponse booking = bookingClient.getBookingById(request.getBookingId().toString());
        validateBookingOwnershipAndStatus(request.getUserId(), booking, request.getBookingId());

        paymentRepository.findByBookingId(request.getBookingId()).ifPresent(existing -> {
            if (existing.getStatus() == PaymentStatus.SUCCESS || existing.getStatus() == PaymentStatus.PENDING) {
                throw new DuplicatePaymentException(
                        "Payment already exists for booking: " + request.getBookingId());
            }
        });

        Payment payment = new Payment();
        payment.setBookingId(request.getBookingId());
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setProviderName(paymentGateway.providerName());

        Payment savedPayment = paymentRepository.save(payment);
        PaymentGatewayOrder gatewayOrder = paymentGateway.createOrder(savedPayment);

        savedPayment.setProviderOrderId(gatewayOrder.providerOrderId());
        savedPayment.setProviderName(gatewayOrder.providerName());
        savedPayment.setCurrencyCode(gatewayOrder.currencyCode());
        savedPayment.setReceiptReference(gatewayOrder.receiptReference());
        Payment persistedPayment = paymentRepository.save(savedPayment);

        log.info("Created payment order: paymentId={}, bookingId={}, providerOrderId={}",
                persistedPayment.getId(), persistedPayment.getBookingId(), persistedPayment.getProviderOrderId());

        return toPaymentOrderResponse(persistedPayment, gatewayOrder);
    }

    @Transactional
    public PaymentResponse verifyPayment(VerifyPaymentRequest request, UUID authenticatedUserId) {
        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + request.getPaymentId()));

        if (!payment.getUserId().equals(authenticatedUserId)) {
            throw new InvalidPaymentRequestException("Payment does not belong to the authenticated user");
        }
        if (!payment.getProviderOrderId().equals(request.getProviderOrderId())) {
            throw new InvalidPaymentRequestException("Provider order ID does not match the payment record");
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return toResponse(payment);
        }
        if (!paymentGateway.verifyCheckoutSignature(
                request.getProviderOrderId(),
                request.getProviderPaymentId(),
                request.getProviderSignature())) {
            throw new InvalidPaymentRequestException("Payment signature verification failed");
        }

        payment.setProviderPaymentId(request.getProviderPaymentId());
        payment.setProviderSignature(request.getProviderSignature());
        payment.setFailureReason(null);

        markPaymentSuccessful(payment);
        return toResponse(payment);
    }

    @Transactional
    public PaymentResponse markPaymentFailed(PaymentGatewayFailureRequest request, UUID authenticatedUserId) {
        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + request.getPaymentId()));

        if (!payment.getUserId().equals(authenticatedUserId)) {
            throw new InvalidPaymentRequestException("Payment does not belong to the authenticated user");
        }
        if (!payment.getProviderOrderId().equals(request.getProviderOrderId())) {
            throw new InvalidPaymentRequestException("Provider order ID does not match the payment record");
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new InvalidPaymentRequestException("Successful payments cannot be marked as failed");
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setProviderPaymentId(request.getProviderPaymentId());
        payment.setFailureReason(request.getFailureReason());
        paymentRepository.save(payment);

        return toResponse(payment);
    }

    @Transactional
    public void handleWebhook(String payload, String signatureHeader) {
        if (!paymentGateway.verifyWebhookSignature(payload, signatureHeader)) {
            throw new PaymentGatewayException("Webhook signature verification failed");
        }

        try {
            JsonNode root = objectMapper.readTree(payload);
            String eventType = root.path("event").asText("");
            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            String providerOrderId = paymentEntity.path("order_id").asText("");
            String providerPaymentId = paymentEntity.path("id").asText("");
            String failureReason = paymentEntity.path("error_description").asText(
                    paymentEntity.path("description").asText(""));

            if (providerOrderId.isBlank()) {
                log.warn("Ignoring Razorpay webhook without provider order id: {}", eventType);
                return;
            }

            Payment payment = paymentRepository.findByProviderOrderId(providerOrderId)
                    .orElseThrow(() -> new PaymentNotFoundException(
                            "Payment not found for provider order: " + providerOrderId));

            payment.setProviderPaymentId(providerPaymentId.isBlank() ? payment.getProviderPaymentId() : providerPaymentId);

            if ("payment.captured".equalsIgnoreCase(eventType) || "payment.authorized".equalsIgnoreCase(eventType)) {
                if (payment.getStatus() != PaymentStatus.SUCCESS) {
                    markPaymentSuccessful(payment);
                }
                return;
            }

            if ("payment.failed".equalsIgnoreCase(eventType) && payment.getStatus() != PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(failureReason.isBlank() ? "Payment failed at provider" : failureReason);
                paymentRepository.save(payment);
            }
        } catch (PaymentNotFoundException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new PaymentGatewayException("Failed to process Razorpay webhook", exception);
        }
    }

    public List<PaymentResponse> getPaymentsByUser(String userId) {
        return paymentRepository.findByUserId(UUID.fromString(userId))
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private void validateBookingOwnershipAndStatus(UUID authenticatedUserId,
                                                   BookingDetailsResponse booking,
                                                   UUID bookingId) {
        if (!"PENDING".equalsIgnoreCase(booking.getStatus())) {
            throw new InvalidPaymentRequestException(
                    "Payment is allowed only for PENDING bookings: " + bookingId);
        }
        if (!authenticatedUserId.toString().equals(booking.getUserId())) {
            throw new InvalidPaymentRequestException(
                    "Booking does not belong to the authenticated user: " + bookingId);
        }
    }

    private void markPaymentSuccessful(Payment payment) {
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setFailureReason(null);
        paymentRepository.save(payment);

        PaymentCompletedEvent event = new PaymentCompletedEvent(
                payment.getId(),
                payment.getBookingId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getStatus().name()
        );
        paymentOutboxService.createPendingEvent(event, PAYMENT_TOPIC, payment.getBookingId().toString());

        log.info("Payment confirmed: paymentId={}, bookingId={}, providerPaymentId={}",
                payment.getId(), payment.getBookingId(), payment.getProviderPaymentId());
    }

    private PaymentOrderResponse toPaymentOrderResponse(Payment payment, PaymentGatewayOrder gatewayOrder) {
        PaymentOrderResponse response = new PaymentOrderResponse();
        response.setPaymentId(payment.getId());
        response.setBookingId(payment.getBookingId());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrencyCode());
        response.setStatus(payment.getStatus().name());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setProviderName(payment.getProviderName());
        response.setProviderOrderId(payment.getProviderOrderId());
        response.setProviderKeyId(gatewayOrder.providerKeyId());
        response.setCheckoutName(gatewayOrder.checkoutName());
        response.setCheckoutDescription(gatewayOrder.checkoutDescription());
        response.setCreatedAt(payment.getCreatedAt());
        return response;
    }

    private PaymentResponse toResponse(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.setPaymentId(payment.getId());
        response.setBookingId(payment.getBookingId());
        response.setUserId(payment.getUserId());
        response.setAmount(payment.getAmount());
        response.setStatus(payment.getStatus().name());
        response.setProviderName(payment.getProviderName());
        response.setProviderOrderId(payment.getProviderOrderId());
        response.setProviderPaymentId(payment.getProviderPaymentId());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setCurrencyCode(payment.getCurrencyCode());
        response.setFailureReason(payment.getFailureReason());
        response.setCreatedAt(payment.getCreatedAt());
        return response;
    }
}
