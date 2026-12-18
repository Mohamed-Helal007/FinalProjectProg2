package com.hospital.persistence;

import com.hospital.billing.Invoice;
import com.hospital.billing.InvoiceLineItem;
import com.hospital.billing.InvoiceStatus;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

public final class CsvInvoiceRepository extends AbstractCsvRepository<Invoice, String> {

    public CsvInvoiceRepository(Path filePath) {
        super(filePath);
    }

    public CsvInvoiceRepository(Path filePath, CsvCodec codec, boolean loadOnInit) {
        super(filePath, codec, loadOnInit);
    }

    @Override
    protected List<String> getHeaders() {
        return List.of("invoiceId", "patientId", "consultationId", "lineItemsSerialized", "subtotal", "discount", "total", "paidAmount", "status", "issuedAt");
    }

    @Override
    protected List<String> toRow(Invoice invoice) {
        List<String> row = new ArrayList<>();
        row.add(invoice.getInvoiceId());
        row.add(invoice.getPatientId());
        row.add(invoice.getConsultationId());
        row.add(serializeItems(invoice.getItems()));
        row.add(invoice.getSubtotal().toPlainString());
        row.add(invoice.getDiscountAmount().toPlainString());
        row.add(invoice.getTotalAmount().toPlainString());
        row.add(invoice.getPaidAmount().toPlainString());
        row.add(invoice.getStatus().name());
        row.add(String.valueOf(invoice.getIssuedAt()));
        return row;
    }

    @Override
    protected Invoice fromRow(List<String> row) {
        List<InvoiceLineItem> items = new ArrayList<>();
        String serialized = row.get(3);
        if (serialized != null && !serialized.isBlank()) {
            for (String part : serialized.split(";")) {
                items.add(InvoiceLineItem.deserialize(part));
            }
        }
        return new Invoice(row.get(0), row.get(1), row.get(2), items,
                new BigDecimal(row.get(4)), new BigDecimal(row.get(5)), new BigDecimal(row.get(6)),
                new BigDecimal(row.get(7)), InvoiceStatus.valueOf(row.get(8)), LocalDateTime.parse(row.get(9)));
    }

    private static String serializeItems(List<InvoiceLineItem> items) {
        List<String> parts = new ArrayList<>();
        for (InvoiceLineItem item : items) {
            parts.add(item.serialize());
        }
        return String.join(";", parts);
    }
}