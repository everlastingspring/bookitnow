package com.bookitnow.payment_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class VerifyPaymentRequest {
    @NotNull(message = "Payment ID is required")
    private UUID paymentId;

    @NotBlank(message = "Provider order ID is required")
    private String providerOrderId;

    @NotBlank(message = "Provider payment ID is required")
    private String providerPaymentId;

    @NotBlank(message = "Provider signature is required")
    private String providerSignature;

    public UUID getPaymentId() { return paymentId; }
    public void setPaymentId(UUID paymentId) { this.paymentId = paymentId; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String providerOrderId) { this.providerOrderId = providerOrderId; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public void setProviderPaymentId(String providerPaymentId) { this.providerPaymentId = providerPaymentId; }
    public String getProviderSignature() { return providerSignature; }
    public void setProviderSignature(String providerSignature) { this.providerSignature = providerSignature; }
}
