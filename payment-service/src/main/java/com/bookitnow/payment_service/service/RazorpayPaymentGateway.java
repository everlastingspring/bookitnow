package com.bookitnow.payment_service.service;

import com.bookitnow.payment_service.config.RazorpayProperties;
import com.bookitnow.payment_service.entity.Payment;
import com.bookitnow.payment_service.exception.PaymentGatewayException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
@Slf4j
public class RazorpayPaymentGateway implements PaymentGateway {

    private static final String PROVIDER_NAME = "RAZORPAY";

    private final RazorpayProperties razorpayProperties;
    private final ObjectMapper objectMapper;

    @Override
    public PaymentGatewayOrder createOrder(Payment payment) {
        if (razorpayProperties.getKeyId().isBlank() || razorpayProperties.getKeySecret().isBlank()) {
            throw new PaymentGatewayException("Razorpay credentials are not configured");
        }

        String receiptReference = buildReceiptReference(payment);
        Map<String, Object> requestBody = Map.of(
                "amount", toMinorUnits(payment.getAmount()),
                "currency", razorpayProperties.getCurrency(),
                "receipt", receiptReference,
                "notes", Map.of(
                        "paymentId", payment.getId().toString(),
                        "bookingId", payment.getBookingId().toString(),
                        "userId", payment.getUserId().toString()
                )
        );

        RestClient client = RestClient.builder()
                .baseUrl(razorpayProperties.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, basicAuthorization())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        try {
            JsonNode response = client.post()
                    .uri("/v1/orders")
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || response.path("id").asText().isBlank()) {
                throw new PaymentGatewayException("Razorpay order creation returned an empty response");
            }

            return new PaymentGatewayOrder(
                    PROVIDER_NAME,
                    response.path("id").asText(),
                    razorpayProperties.getKeyId(),
                    response.path("currency").asText(razorpayProperties.getCurrency()),
                    response.path("receipt").asText(receiptReference),
                    razorpayProperties.getBusinessName(),
                    razorpayProperties.getDescriptionTemplate().formatted(payment.getBookingId()),
                    razorpayProperties.getThemeColor()
            );
        } catch (Exception exception) {
            log.error("Razorpay order creation failed for paymentId={}", payment.getId(), exception);
            throw new PaymentGatewayException("Failed to create Razorpay order", exception);
        }
    }

    @Override
    public boolean verifyCheckoutSignature(String providerOrderId, String providerPaymentId, String providerSignature) {
        String payload = providerOrderId + "|" + providerPaymentId;
        return hmacHex(payload, razorpayProperties.getKeySecret()).equals(providerSignature);
    }

    @Override
    public boolean verifyWebhookSignature(String rawPayload, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        return hmacHex(rawPayload, razorpayProperties.getWebhookSecret()).equals(signatureHeader);
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    private int toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).intValueExact();
    }

    private String buildReceiptReference(Payment payment) {
        String candidate = "bookitnow_" + payment.getId().toString().replace("-", "");
        return candidate.length() > 40 ? candidate.substring(0, 40) : candidate;
    }

    private String basicAuthorization() {
        String credentials = razorpayProperties.getKeyId() + ":" + razorpayProperties.getKeySecret();
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private String hmacHex(String payload, String secret) {
        if (secret == null || secret.isBlank()) {
            throw new PaymentGatewayException("Razorpay secret is not configured");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new PaymentGatewayException("Failed to generate Razorpay signature", exception);
        }
    }
}
