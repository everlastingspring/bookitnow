package com.bookitnow.payment_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class PaymentOrderResponse {
    private UUID paymentId;
    private UUID bookingId;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String paymentMethod;
    private String providerName;
    private String providerOrderId;
    private String providerKeyId;
    private String checkoutName;
    private String checkoutDescription;
    private LocalDateTime createdAt;

    public UUID getPaymentId() { return paymentId; }
    public void setPaymentId(UUID paymentId) { this.paymentId = paymentId; }
    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String providerOrderId) { this.providerOrderId = providerOrderId; }
    public String getProviderKeyId() { return providerKeyId; }
    public void setProviderKeyId(String providerKeyId) { this.providerKeyId = providerKeyId; }
    public String getCheckoutName() { return checkoutName; }
    public void setCheckoutName(String checkoutName) { this.checkoutName = checkoutName; }
    public String getCheckoutDescription() { return checkoutDescription; }
    public void setCheckoutDescription(String checkoutDescription) { this.checkoutDescription = checkoutDescription; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
