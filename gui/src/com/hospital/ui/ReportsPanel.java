package com.hospital.ui;

import com.hospital.billing.Invoice;
import com.hospital.billing.InvoiceStatus;
import com.hospital.reporting.ActivityLogEntry;
import com.hospital.reporting.ReportCriteria;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * CareFlow Reports & Audit Analytics workspace backed by ReportService.generateReport(ReportCriteria).
 */
public final class ReportsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final ModernTextField startField = new ModernTextField("YYYY-MM-DD");
    private final ModernTextField endField = new ModernTextField("YYYY-MM-DD");
    private final ModernTextField patientField = new ModernTextField("Patient ID (optional)");
    private final JComboBox<String> sortBox = UiComponents.styledCombo(new JComboBox<>(new String[]{"issuedAt", "totalAmount", "status"}));
    private final JCheckBox ascBox = new JCheckBox("Ascending", false);

    private final KpiCard kpiGross;
    private final KpiCard kpiCollected;
    private final KpiCard kpiBalance;
    private final Charts.DonutChart statusDonut = new Charts.DonutChart();
    private final DefaultTableModel reportModel;
    private final DefaultTableModel auditModel;
    private List<String> lastCsvLines = List.of();

    public ReportsPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        startField.setPreferredSize(new Dimension(120, 36));
        endField.setPreferredSize(new Dimension(120, 36));
        patientField.setPreferredSize(new Dimension(145, 36));
        sortBox.setPreferredSize(new Dimension(130, 36));
        ascBox.setOpaque(false);
        ascBox.setFont(UiTheme.smallBold());
        ascBox.setForeground(UiTheme.textSecondary());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.smallBold());

        // Tab 1: Financial Reports
        JPanel finTab = new JPanel(new BorderLayout(0, 14));
        finTab.setOpaque(false);
        finTab.setBorder(new EmptyBorder(10, 0, 0, 0));

        RoundedCard filterBar = new RoundedCard(new BorderLayout(10, 0));
        filterBar.setBorder(new EmptyBorder(12, 16, 12, 16));
        JPanel fLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fLeft.setOpaque(false);
        fLeft.add(UiComponents.formLabel("From:"));
        fLeft.add(startField);
        fLeft.add(UiComponents.formLabel("To:"));
        fLeft.add(endField);
        fLeft.add(patientField);
        fLeft.add(sortBox);
        fLeft.add(ascBox);

        JPanel fRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        fRight.setOpaque(false);
        ModernButton runBtn = new ModernButton("Generate", Icons.Name.FILTER, BtnStyle.PRIMARY);
        ModernButton expBtn = new ModernButton("Export CSV", Icons.Name.DOWNLOAD, BtnStyle.BLUE);
        runBtn.addActionListener(e -> refreshData());
        expBtn.addActionListener(e -> exportCsv());
        fRight.add(runBtn);
        fRight.add(expBtn);
        filterBar.add(fLeft, BorderLayout.CENTER);
        filterBar.add(fRight, BorderLayout.EAST);

        JPanel kpiAndChart = new JPanel(new BorderLayout(16, 0));
        kpiAndChart.setOpaque(false);
        JPanel kpis = new JPanel(new GridLayout(1, 3, 14, 0));
        kpis.setOpaque(false);
        kpiGross = new KpiCard("Gross Revenue", "EGP 0", "0 invoices", new Color(0x0284C7), Icons.Name.BILLING);
        kpiCollected = new KpiCard("Collected", "EGP 0", "Settled payments", new Color(0x10B981), Icons.Name.CHECK);
        kpiBalance = new KpiCard("Outstanding", "EGP 0", "Unpaid / partial balance", new Color(0xF43F5E), Icons.Name.ALERT);
        kpiGross.accentTop(new Color(0x0284C7));
        kpiCollected.accentTop(new Color(0x10B981));
        kpiBalance.accentTop(new Color(0xF43F5E));
        kpis.add(kpiGross);
        kpis.add(kpiCollected);
        kpis.add(kpiBalance);

        RoundedCard donutCard = new RoundedCard(new BorderLayout());
        donutCard.setPreferredSize(new Dimension(310, 140));
        donutCard.setBorder(new EmptyBorder(8, 12, 8, 12));
        donutCard.add(statusDonut, BorderLayout.CENTER);

        kpiAndChart.add(kpis, BorderLayout.CENTER);
        kpiAndChart.add(donutCard, BorderLayout.EAST);

        RoundedCard tableCard = new RoundedCard(new BorderLayout(0, 10));
        reportModel = new DefaultTableModel(new String[]{"Invoice ID", "Patient ID", "Consult ID", "Subtotal", "Discount", "Total", "Paid", "Balance", "Status", "Issued"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable rTable = UiComponents.createModernTable(reportModel, 8);
        tableCard.add(UiComponents.sectionHeader("Billing Report Rows", "Generated live via ReportService.generateReport()", null), BorderLayout.NORTH);
        tableCard.add(UiComponents.modernScroll(rTable), BorderLayout.CENTER);

        JPanel finTop = new JPanel(new BorderLayout(0, 12));
        finTop.setOpaque(false);
        finTop.add(filterBar, BorderLayout.NORTH);
        finTop.add(kpiAndChart, BorderLayout.SOUTH);

        finTab.add(finTop, BorderLayout.NORTH);
        finTab.add(tableCard, BorderLayout.CENTER);

        // Tab 2: Activity Audit Log
        RoundedCard auditCard = new RoundedCard(new BorderLayout(0, 10));
        auditModel = new DefaultTableModel(new String[]{"Log ID", "Event Type", "Actor", "Summary", "Occurred At"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable aTable = UiComponents.createModernTable(auditModel, 1);
        auditCard.add(UiComponents.sectionHeader("System Audit Log", "Live events from ActivityLogObserver & RBAC actions", null), BorderLayout.NORTH);
        auditCard.add(UiComponents.modernScroll(aTable), BorderLayout.CENTER);

        tabs.addTab("Billing Reports", finTab);
        tabs.addTab("Activity Audit Log", auditCard);
        add(tabs, BorderLayout.CENTER);

        refreshData();
    }

    @Override
    public void refreshData() {
        LocalDate start = parseDateOrNull(startField.getText());
        LocalDate end = parseDateOrNull(endField.getText());
        String pid = patientField.getText().trim().isEmpty() ? null : patientField.getText().trim();
        ReportCriteria criteria = new ReportCriteria(start, end, pid, null, String.valueOf(sortBox.getSelectedItem()), ascBox.isSelected());

        lastCsvLines = ctx.facade.generateReport(criteria);
        reportModel.setRowCount(0);
        BigDecimal gross = BigDecimal.ZERO, paid = BigDecimal.ZERO, bal = BigDecimal.ZERO;
        int cPaid = 0, cPart = 0, cUnpaid = 0;

        for (int i = 1; i < lastCsvLines.size(); i++) {
            String[] cols = lastCsvLines.get(i).split(",", -1);
            if (cols.length < 10) continue;
            reportModel.addRow(new Object[]{
                    cols[0], cols[1], cols[2], cols[3], cols[4], cols[5], cols[6], cols[7], cols[8],
                    cols[9].length() >= 10 ? cols[9].substring(0, 10) : cols[9]
            });
            gross = gross.add(new BigDecimal(cols[5]));
            paid = paid.add(new BigDecimal(cols[6]));
            bal = bal.add(new BigDecimal(cols[7]));
            if (InvoiceStatus.PAID.name().equals(cols[8])) cPaid++;
            else if (InvoiceStatus.PARTIALLY_PAID.name().equals(cols[8])) cPart++;
            else cUnpaid++;
        }

        kpiGross.update("EGP " + String.format("%,.0f", gross.doubleValue()), (lastCsvLines.size() - 1) + " invoices");
        kpiCollected.update("EGP " + String.format("%,.0f", paid.doubleValue()), cPaid + " paid invoices");
        kpiBalance.update("EGP " + String.format("%,.0f", bal.doubleValue()), (cPart + cUnpaid) + " open invoices");

        statusDonut.setData(
                List.of("Paid", "Partial", "Unpaid"),
                List.of(cPaid, cPart, cUnpaid),
                List.of(UiTheme.emerald(), UiTheme.amber(), UiTheme.rose()),
                "Invoices"
        );

        // Audit log
        auditModel.setRowCount(0);
        List<ActivityLogEntry> logs = ctx.activityLogRepo.findAll().stream()
                .sorted(Comparator.comparing(ActivityLogEntry::getOccurredAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        for (ActivityLogEntry l : logs) {
            auditModel.addRow(new Object[]{
                    l.getLogId(), l.getEventType(), l.getActorUserId(), l.getSummary(),
                    l.getOccurredAt() != null ? l.getOccurredAt().toString().replace('T', ' ').substring(0, 19) : "-"
            });
        }
    }

    private LocalDate parseDateOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim()); } catch (Exception e) { return null; }
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("careflow_billing_report.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Files.writeString(fc.getSelectedFile().toPath(), String.join(System.lineSeparator(), lastCsvLines), StandardCharsets.UTF_8);
                UiComponents.toastSuccess(this, "Exported report to " + fc.getSelectedFile().getName());
            } catch (Exception ex) {
                UiComponents.showErrorDialog(this, "Export Error", ex.getMessage());
            }
        }
    }
}
