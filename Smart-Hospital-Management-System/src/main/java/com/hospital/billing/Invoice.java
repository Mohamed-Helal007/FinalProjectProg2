package com.hospital.billing;

import com.hospital.core.Identifiable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class Invoice implements Identifiable<String> {
    private final String invoiceId;
    private final String patientId;
    private final String consultationId;
    private final List<InvoiceLineItem> items;
    private final BigDecimal subtotal;
    private final BigDecimal discountAmount;
    private final BigDecimal totalAmount;
    private final LocalDateTime issuedAt;
    private BigDecimal paidAmount;
    private InvoiceStatus status;

    public Invoice(String invoiceId, String patientId, String consultationId, List<InvoiceLineItem> items, BigDecimal subtotal, BigDecimal discountAmount, BigDecimal totalAmount, LocalDateTime issuedAt) {
        this(invoiceId, patientId, consultationId, items, subtotal, discountAmount, totalAmount, BigDecimal.ZERO, InvoiceStatus.UNPAID, issuedAt);
    }

    public Invoice(String invoiceId, String patientId, String consultationId, List<InvoiceLineItem> items, BigDecimal subtotal, BigDecimal discountAmount, BigDecimal totalAmount, BigDecimal paidAmount, InvoiceStatus status, LocalDateTime issuedAt) {
        this.invoiceId = invoiceId;
        this.patientId = patientId;
        this.consultationId = consultationId;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.subtotal = subtotal;
        this.discountAmount = discountAmount;
        this.totalAmount = totalAmount;
        this.paidAmount = paidAmount;
        this.status = status;
        this.issuedAt = issuedAt;
    }

    @Override
    public String getId() {
        return invoiceId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public List<InvoiceLineItem> getItems() {
        return items;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public BigDecimal getRemainingBalance() {
        BigDecimal remaining = totalAmount.subtract(paidAmount);
        return remaining.signum() < 0 ? BigDecimal.ZERO : remaining;
    }

    public void applyPayment(BigDecimal amount) throws InvalidPaymentException {
        if (amount == null || amount.signum() <= 0 || amount.compareTo(getRemainingBalance()) > 0) {
            throw new InvalidPaymentException("Payment amount must be positive and within the remaining balance");
        }
        paidAmount = paidAmount.add(amount);
        status = getRemainingBalance().signum() == 0 ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;
    }
}
