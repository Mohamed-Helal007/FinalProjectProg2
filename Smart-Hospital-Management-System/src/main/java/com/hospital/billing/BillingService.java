package com.hospital.billing;

import com.hospital.exception.HospitalException;

import java.math.BigDecimal;
import java.util.List;

public interface BillingService {
    Invoice generateInvoice(String patientId, String consultationId, List<BillableItem> items, InvoiceContext context) throws HospitalException;

    Payment recordPayment(String invoiceId, BigDecimal amount, PaymentMethod method, String recordedByUserId) throws HospitalException;

    Invoice findInvoice(String invoiceId) throws HospitalException;

    List<Invoice> findInvoicesByPatient(String patientId) throws HospitalException;
}
