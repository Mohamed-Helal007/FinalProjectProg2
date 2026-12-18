package com.hospital.reporting;

import com.hospital.billing.BillingService;
import com.hospital.billing.Invoice;
import com.hospital.billing.InvoiceContext;
import com.hospital.billing.BillableItem;
import com.hospital.billing.Payment;
import com.hospital.billing.PaymentMethod;
import com.hospital.clinical.event.HospitalEventBus;
import com.hospital.exception.HospitalException;

import java.math.BigDecimal;
import java.util.List;

public final class HospitalBackendFacade {
    private final BillingService billingService;
    private final DashboardService dashboardService;
    private final ReportService reportService;
    private final HospitalEventBus eventBus;
    private final ActivityLogObserver activityLogObserver;

    public HospitalBackendFacade(BillingService billingService, DashboardService dashboardService, ReportService reportService, HospitalEventBus eventBus, ActivityLogObserver activityLogObserver) {
        this.billingService = billingService;
        this.dashboardService = dashboardService;
        this.reportService = reportService;
        this.eventBus = eventBus;
        this.activityLogObserver = activityLogObserver;
    }

    public void subscribeActivityLogObserver() {
        eventBus.subscribe(activityLogObserver);
    }

    public Invoice completeVisitAndBill(String patientId, String consultationId, List<BillableItem> items, InvoiceContext context) throws HospitalException {
        return billingService.generateInvoice(patientId, consultationId, items, context);
    }

    public Payment recordPayment(String invoiceId, BigDecimal amount, PaymentMethod method, String recordedByUserId) throws HospitalException {
        return billingService.recordPayment(invoiceId, amount, method, recordedByUserId);
    }

    public Invoice findInvoice(String invoiceId) throws HospitalException {
        return billingService.findInvoice(invoiceId);
    }

    public DashboardMetrics getDashboardSnapshot() {
        return dashboardService.getDashboardSnapshot();
    }

    public List<String> generateReport(ReportCriteria criteria) {
        return reportService.generateReport(criteria);
    }
}
