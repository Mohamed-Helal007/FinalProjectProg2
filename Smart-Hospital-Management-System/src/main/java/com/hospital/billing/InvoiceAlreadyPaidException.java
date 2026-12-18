package com.hospital.billing;

import com.hospital.exception.HospitalException;

public class InvoiceAlreadyPaidException extends HospitalException {
    public InvoiceAlreadyPaidException(String invoiceId) {
        super("Invoice " + invoiceId + " is already fully paid");
    }
}
