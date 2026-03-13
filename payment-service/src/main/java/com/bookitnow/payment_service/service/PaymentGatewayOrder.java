package com.bookitnow.payment_service.service;

public record PaymentGatewayOrder(
        String providerName,
        String providerOrderId,
        String providerKeyId,
        String currencyCode,
        String receiptReference,
        String checkoutName,
        String checkoutDescription,
        String themeColor
) {
}
