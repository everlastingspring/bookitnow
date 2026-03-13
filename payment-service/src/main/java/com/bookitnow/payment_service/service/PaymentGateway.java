package com.bookitnow.payment_service.service;

import com.bookitnow.payment_service.entity.Payment;

public interface PaymentGateway {
    PaymentGatewayOrder createOrder(Payment payment);

    boolean verifyCheckoutSignature(String providerOrderId, String providerPaymentId, String providerSignature);

    boolean verifyWebhookSignature(String rawPayload, String signatureHeader);

    String providerName();
}
