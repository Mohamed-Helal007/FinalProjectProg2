package com.hospital.billing;

import com.hospital.core.TransactionCoordinator;
import com.hospital.core.TransactionalRepository;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.HospitalException;
import com.hospital.persistence.Repository;
import com.hospital.validation.ValidationResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public final class BillingServiceImpl implements BillingService {
    private final Repository<Invoice, String> invoiceRepository;
    private final Repository<Payment, String> paymentRepository;
    private final PaymentValidator paymentValidator;
    private final TransactionCoordinator transactionCoordinator;
    private final BigDecimal discountRate;
    private final BigDecimal serviceFee;

    public BillingServiceImpl(Repository<Invoice, String> invoiceRepository, Repository<Payment, String> paymentRepository, PaymentValidator paymentValidator, TransactionCoordinator transactionCoordinator, BigDecimal discountRate, BigDecimal serviceFee) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.paymentValidator = paymentValidator;
        this.transactionCoordinator = transactionCoordinator;
        this.discountRate = discountRate == null ? BigDecimal.ZERO : discountRate;
        this.serviceFee = serviceFee == null ? BigDecimal.ZERO : serviceFee;
    }

    @Override
    public Invoice generateInvoice(String patientId, String consultationId, List<BillableItem> items, InvoiceContext context) throws HospitalException {
        for (Invoice existing : invoiceRepository.findAll()) {
            if (consultationId.equals(existing.getConsultationId())) {
                throw new HospitalException("Invoice already exists for consultation " + consultationId);
            }
        }

        List<InvoiceLineItem> lineItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (BillableItem item : items) {
            InvoiceLineItem lineItem = InvoiceLineItem.from(item);
            lineItems.add(lineItem);
            subtotal = subtotal.add(lineItem.getLineTotal());
        }

        InvoicePriceCalculator discountOnly = new DiscountDecorator(new BaseInvoiceCalculator(), discountRate);
        BigDecimal discountAmount = subtotal.subtract(discountOnly.calculateTotal(subtotal, context));
        InvoicePriceCalculator chain = new ServiceFeeDecorator(new InsuranceCoverageDecorator(discountOnly, BigDecimal.ZERO), serviceFee);
        BigDecimal total = chain.calculateTotal(subtotal, context);

        String id = "INV-2026-" + pad(invoiceRepository.findAll().size() + 1);
        Invoice invoice = new Invoice(id, patientId, consultationId, lineItems, subtotal, discountAmount, total, LocalDateTime.now());
        invoiceRepository.save(invoice);
        return invoice;
    }

    @Override
    public Payment recordPayment(String invoiceId, BigDecimal amount, PaymentMethod method, String recordedByUserId) throws HospitalException {
        Invoice invoice = findInvoice(invoiceId);
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvoiceAlreadyPaidException(invoiceId);
        }

        String paymentId = "PAY-" + pad(paymentRepository.findAll().size() + 1);
        Payment payment = new Payment(paymentId, invoiceId, amount, method, recordedByUserId, LocalDateTime.now());
        ValidationResult result = paymentValidator.validate(payment, invoice.getRemainingBalance());
        if (!result.isValid()) {
            throw new InvalidPaymentException("Invalid payment: " + result.getErrors());
        }

        transactionCoordinator.begin((TransactionalRepository) invoiceRepository, (TransactionalRepository) paymentRepository);
        try {
            invoice.applyPayment(amount);
            paymentRepository.save(payment);
            invoiceRepository.save(invoice);
        } catch (RuntimeException e) {
            transactionCoordinator.rollbackAll();
            throw e;
        }
        return payment;
    }

    @Override
    public Invoice findInvoice(String invoiceId) throws HospitalException {
        Invoice invoice = invoiceRepository.findById(invoiceId).orElse(null);
        if (invoice == null) {
            throw new EntityNotFoundException("Invoice", invoiceId);
        }
        return invoice;
    }

    @Override
    public List<Invoice> findInvoicesByPatient(String patientId) throws HospitalException {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findAll()) {
            if (patientId.equals(invoice.getPatientId())) {
                result.add(invoice);
            }
        }
        return result;
    }

    private static String pad(int number) {
        return String.format("%04d", number);
    }
}
