package com.hospital.persistence;

import com.hospital.billing.Payment;
import com.hospital.billing.PaymentMethod;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class CsvPaymentRepository extends AbstractCsvRepository<Payment, String> {
    public CsvPaymentRepository(Path filePath, CsvCodec codec) {
        super(filePath, codec);
    }

    public CsvPaymentRepository(String filePath, CsvCodec codec) {
        this(Path.of(filePath), codec);
    }

    @Override
    public List<String> toRow(Payment payment) {
        List<String> row = new ArrayList<>();
        row.add(payment.getPaymentId());
        row.add(payment.getInvoiceId());
        row.add(payment.getAmount().toPlainString());
        row.add(payment.getMethod().name());
        row.add(payment.getRecordedByUserId());
        row.add(String.valueOf(payment.getPaidAt()));
        return row;
    }

    @Override
    public Payment fromRow(List<String> row) {
        return new Payment(row.get(0), row.get(1), new BigDecimal(row.get(2)), PaymentMethod.valueOf(row.get(3)), row.get(4), LocalDateTime.parse(row.get(5)));
    }
}
