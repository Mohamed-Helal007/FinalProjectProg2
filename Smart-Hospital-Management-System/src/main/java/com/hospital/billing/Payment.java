package com.hospital.billing;

import com.hospital.core.Identifiable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment implements Identifiable<String> {
    private final String paymentId;
    private final String invoiceId;
    private final BigDecimal amount;
    private final PaymentMethod method;
    private final String recordedByUserId;
    private final LocalDateTime paidAt;

    public Payment(String paymentId, String invoiceId, BigDecimal amount, PaymentMethod method, String recordedByUserId, LocalDateTime paidAt) {
        this.paymentId = paymentId;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.method = method;
        this.recordedByUserId = recordedByUserId;
        this.paidAt = paidAt;
    }

    @Override
    public String getId() {
        return paymentId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getRecordedByUserId() {
        return recordedByUserId;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
