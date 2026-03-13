package com.bookitnow.payment_service.controller;

import com.bookitnow.payment_service.dto.CreatePaymentOrderRequest;
import com.bookitnow.payment_service.dto.PaymentGatewayFailureRequest;
import com.bookitnow.payment_service.dto.PaymentOrderResponse;
import com.bookitnow.payment_service.dto.PaymentResponse;
import com.bookitnow.payment_service.dto.VerifyPaymentRequest;
import com.bookitnow.payment_service.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders")
    public ResponseEntity<PaymentOrderResponse> createPaymentOrder(
            @Valid @RequestBody CreatePaymentOrderRequest request,
            @RequestHeader("X-Authenticated-User-Id") String authenticatedUserId) {
        request.setUserId(UUID.fromString(authenticatedUserId));
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPaymentOrder(request));
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request,
            @RequestHeader("X-Authenticated-User-Id") String authenticatedUserId) {
        return ResponseEntity.ok(paymentService.verifyPayment(request, UUID.fromString(authenticatedUserId)));
    }

    @PostMapping("/failed")
    public ResponseEntity<PaymentResponse> markPaymentFailed(
            @Valid @RequestBody PaymentGatewayFailureRequest request,
            @RequestHeader("X-Authenticated-User-Id") String authenticatedUserId) {
        return ResponseEntity.ok(paymentService.markPaymentFailed(request, UUID.fromString(authenticatedUserId)));
    }

    @PostMapping("/webhooks/razorpay")
    public ResponseEntity<Void> handleRazorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signatureHeader) {
        paymentService.handleWebhook(payload, signatureHeader);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByUser(@PathVariable String userId) {
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }

    @GetMapping("/me")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            @RequestHeader("X-Authenticated-User-Id") String authenticatedUserId) {
        return ResponseEntity.ok(paymentService.getPaymentsByUser(authenticatedUserId));
    }
}
