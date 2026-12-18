package com.hospital.reporting;

import com.hospital.billing.Invoice;
import com.hospital.persistence.Repository;

import java.util.*;

public final class ReportServiceImpl implements ReportService {
    private final Repository<Invoice, String> invoiceRepository;

    public ReportServiceImpl(Repository<Invoice, String> invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    public List<String> generateReport(ReportCriteria criteria) {
        List<Invoice> rows = new ArrayList<>();
        for (Invoice invoice : invoiceRepository.findAll()) {
            if (criteria.getStartDate() != null && invoice.getIssuedAt() != null && invoice.getIssuedAt().toLocalDate().isBefore(criteria.getStartDate())) {
                continue;
            }
            if (criteria.getEndDate() != null && invoice.getIssuedAt() != null && invoice.getIssuedAt().toLocalDate().isAfter(criteria.getEndDate())) {
                continue;
            }
            if (criteria.getPatientId() != null && !criteria.getPatientId().equals(invoice.getPatientId())) {
                continue;
            }
            rows.add(invoice);
        }

        Comparator<Invoice> comparator;
        if ("total".equalsIgnoreCase(criteria.getSortBy()) || "totalAmount".equalsIgnoreCase(criteria.getSortBy())) {
            comparator = Comparator.comparing(Invoice::getTotalAmount);
        } else if ("status".equalsIgnoreCase(criteria.getSortBy())) {
            comparator = Comparator.comparing(invoice -> invoice.getStatus().name());
        } else {
            comparator = Comparator.comparing(Invoice::getIssuedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        if (!criteria.isAscending()) {
            comparator = comparator.reversed();
        }
        rows.sort(comparator);

        List<String> report = new ArrayList<>();
        report.add("invoiceId,patientId,consultationId,subtotal,discount,total,paid,balance,status,issuedAt");
        for (Invoice invoice : rows) {
            report.add(String.join(",",
                    invoice.getInvoiceId(),
                    invoice.getPatientId(),
                    invoice.getConsultationId(),
                    invoice.getSubtotal().toPlainString(),
                    invoice.getDiscountAmount().toPlainString(),
                    invoice.getTotalAmount().toPlainString(),
                    invoice.getPaidAmount().toPlainString(),
                    invoice.getRemainingBalance().toPlainString(),
                    invoice.getStatus().name(),
                    String.valueOf(invoice.getIssuedAt())));
        }
        return report;
    }
}
