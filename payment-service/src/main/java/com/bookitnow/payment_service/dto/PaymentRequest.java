package com.bookitnow.payment_service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class PaymentRequest {
    private UUID bookingId;
    private UUID userId;
    private BigDecimal amount;
    private String paymentMethod;

    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
