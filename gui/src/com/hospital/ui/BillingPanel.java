package com.hospital.ui;

import com.hospital.billing.*;
import com.hospital.clinical.Consultation;
import com.hospital.clinical.DispenseRecord;
import com.hospital.clinical.LabTestRequest;
import com.hospital.scheduling.Doctor;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * CareFlow Billing & Payments workspace matching PDF p. 8 mockup:
 * Invoice selector table, split Invoice Items + Payment Summary card
 * (Subtotal, Discount, Service Fee, Total, Paid, Remaining, Process Payment, Payment History),
 * and Generate Invoice dialog wired to HospitalBackendFacade & Charge Adapters.
 */
public final class BillingPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final DefaultTableModel invListModel;
    private final JTable invListTable;

    private final JLabel invTitle = new JLabel("Select an Invoice");
    private final JLabel invMeta = new JLabel("Patient • Date");
    private final StatusPill invStatusPill = new StatusPill("—", UiTheme.textMuted());
    private final DefaultTableModel itemsModel;

    private final JLabel sumSubtotal = new JLabel("EGP 0.00");
    private final JLabel sumDiscount = new JLabel("EGP 0.00");
    private final JLabel sumTotal = new JLabel("EGP 0.00");
    private final JLabel sumPaid = new JLabel("EGP 0.00");
    private final JLabel sumRemaining = new JLabel("EGP 0.00");
    private final JPanel payHistoryPanel = new JPanel();
    private final ModernButton payBtn = new ModernButton("Process Payment", Icons.Name.BILLING, BtnStyle.BLUE);

    private Invoice selectedInvoice;

    public BillingPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // Top Card: All Invoices Table
        RoundedCard listCard = new RoundedCard(new BorderLayout(0, 10));
        listCard.setPreferredSize(new Dimension(0, 240));
        invListModel = new DefaultTableModel(new String[]{"Invoice ID", "Patient", "Total (EGP)", "Paid (EGP)", "Remaining (EGP)", "Issued", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        invListTable = UiComponents.createModernTable(invListModel, 6);
        invListTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedInvoice();
        });

        ModernButton genBtn = new ModernButton("Generate Invoice", Icons.Name.PLUS, BtnStyle.PRIMARY);
        genBtn.addActionListener(e -> openGenerateInvoiceDialog());
        listCard.add(UiComponents.sectionHeader("Invoices", "Select an invoice below to inspect items & process payment", genBtn), BorderLayout.NORTH);
        listCard.add(UiComponents.modernScroll(invListTable), BorderLayout.CENTER);

        // Bottom Split: Invoice Detail (matches PDF p. 8!)
        JPanel detailSplit = new JPanel(new BorderLayout(16, 0));
        detailSplit.setOpaque(false);

        // Left: Invoice Items Card
        RoundedCard itemsCard = new RoundedCard(new BorderLayout(0, 12));
        JPanel invHead = new JPanel(new BorderLayout(10, 2));
        invHead.setOpaque(false);
        JPanel hl = new JPanel();
        hl.setOpaque(false);
        hl.setLayout(new BoxLayout(hl, BoxLayout.Y_AXIS));
        invTitle.setFont(UiTheme.h1());
        invTitle.setForeground(UiTheme.textPrimary());
        invMeta.setFont(UiTheme.small());
        invMeta.setForeground(UiTheme.textMuted());
        hl.add(invTitle);
        hl.add(invMeta);
        JPanel pillWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        pillWrap.setOpaque(false);
        pillWrap.add(invStatusPill);
        invHead.add(hl, BorderLayout.CENTER);
        invHead.add(pillWrap, BorderLayout.EAST);

        itemsModel = new DefaultTableModel(new String[]{"Description", "Qty", "Unit Price", "Amount"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable itemsTable = UiComponents.createModernTable(itemsModel);
        itemsCard.add(invHead, BorderLayout.NORTH);
        itemsCard.add(UiComponents.modernScroll(itemsTable), BorderLayout.CENTER);

        // Right: Payment Summary Card
        RoundedCard summaryCard = new RoundedCard(new BorderLayout(0, 12));
        summaryCard.setPreferredSize(new Dimension(350, 0));
        JLabel sHdr = new JLabel("Payment Summary");
        sHdr.setFont(UiTheme.h2());
        sHdr.setForeground(UiTheme.textPrimary());

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBorder(new EmptyBorder(0, 0, 0, 6));
        rows.add(sumRow("Subtotal", sumSubtotal, UiTheme.textPrimary(), false));
        rows.add(sumRow("Discount (5%)", sumDiscount, UiTheme.amber(), false));
        rows.add(Box.createVerticalStrut(6));
        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.border());
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        rows.add(sep);
        rows.add(Box.createVerticalStrut(8));
        rows.add(sumRow("Total (incl. fee)", sumTotal, UiTheme.textPrimary(), true));
        rows.add(sumRow("Paid", sumPaid, UiTheme.emerald(), true));
        rows.add(sumRow("Remaining", sumRemaining, UiTheme.rose(), true));
        rows.add(Box.createVerticalStrut(14));

        payBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        payBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        payBtn.addActionListener(e -> openPaymentDialog());
        rows.add(payBtn);
        rows.add(Box.createVerticalStrut(16));

        JLabel phHdr = new JLabel("Payment History");
        phHdr.setFont(UiTheme.smallBold());
        phHdr.setForeground(UiTheme.textSecondary());
        phHdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        payHistoryPanel.setOpaque(false);
        payHistoryPanel.setLayout(new BoxLayout(payHistoryPanel, BoxLayout.Y_AXIS));
        payHistoryPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        rows.add(phHdr);
        rows.add(Box.createVerticalStrut(6));
        rows.add(payHistoryPanel);
        rows.add(Box.createVerticalGlue());

        summaryCard.add(sHdr, BorderLayout.NORTH);
        summaryCard.add(UiComponents.modernScroll(rows), BorderLayout.CENTER);

        detailSplit.add(itemsCard, BorderLayout.CENTER);
        detailSplit.add(summaryCard, BorderLayout.EAST);

        add(listCard, BorderLayout.NORTH);
        add(detailSplit, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel sumRow(String label, JLabel valueLbl, Color valColor, boolean bold) {
        JPanel r = new JPanel(new BorderLayout());
        r.setOpaque(false);
        r.setBorder(new EmptyBorder(4, 0, 4, 0));
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(label);
        l.setFont(bold ? UiTheme.bodyBold() : UiTheme.body());
        l.setForeground(bold ? UiTheme.textPrimary() : UiTheme.textSecondary());
        l.setBorder(new EmptyBorder(0, 0, 0, 12));
        valueLbl.setFont(bold ? UiTheme.bodyBold() : UiTheme.body());
        valueLbl.setForeground(valColor);
        valueLbl.setBorder(new EmptyBorder(0, 0, 0, 8));
        r.add(l, BorderLayout.WEST);
        r.add(valueLbl, BorderLayout.EAST);
        return r;
    }

    @Override
    public void refreshData() {
        invListModel.setRowCount(0);
        for (Invoice inv : ctx.invoiceRepo.findAll()) {
            invListModel.addRow(new Object[]{
                    inv.getInvoiceId(), ctx.getPatientName(inv.getPatientId()),
                    inv.getTotalAmount().toPlainString(), inv.getPaidAmount().toPlainString(),
                    inv.getRemainingBalance().toPlainString(),
                    inv.getIssuedAt() != null ? inv.getIssuedAt().toLocalDate().toString() : "-",
                    inv.getStatus().name()
            });
        }
        if (invListModel.getRowCount() > 0) {
            if (invListTable.getSelectedRow() < 0) invListTable.setRowSelectionInterval(0, 0);
            loadSelectedInvoice();
        }
    }

    private void loadSelectedInvoice() {
        int r = invListTable.getSelectedRow();
        if (r < 0) return;
        String id = String.valueOf(invListModel.getValueAt(r, 0));
        selectedInvoice = ctx.invoiceRepo.findById(id).orElse(null);
        if (selectedInvoice == null) return;

        invTitle.setText("Invoice  " + selectedInvoice.getInvoiceId());
        invMeta.setText("Patient: " + ctx.getPatientName(selectedInvoice.getPatientId())
                + "  •  " + selectedInvoice.getPatientId()
                + "  •  " + (selectedInvoice.getIssuedAt() != null ? selectedInvoice.getIssuedAt().toLocalDate() : "-"));
        invStatusPill.update(UiTheme.prettyEnum(selectedInvoice.getStatus().name()), UiTheme.statusColor(selectedInvoice.getStatus().name()));

        itemsModel.setRowCount(0);
        for (InvoiceLineItem li : selectedInvoice.getItems()) {
            itemsModel.addRow(new Object[]{
                    li.getDescription(), li.getQuantity(),
                    "EGP " + li.getUnitPrice().toPlainString(),
                    "EGP " + li.getLineTotal().toPlainString()
            });
        }

        sumSubtotal.setText("EGP " + selectedInvoice.getSubtotal().toPlainString());
        sumDiscount.setText("− EGP " + selectedInvoice.getDiscountAmount().toPlainString());
        sumTotal.setText("EGP " + selectedInvoice.getTotalAmount().toPlainString());
        sumPaid.setText("EGP " + selectedInvoice.getPaidAmount().toPlainString());
        sumRemaining.setText("EGP " + selectedInvoice.getRemainingBalance().toPlainString());
        payBtn.setEnabled(selectedInvoice.getStatus() != InvoiceStatus.PAID);

        payHistoryPanel.removeAll();
        List<Payment> payments = ctx.paymentRepo.findAll().stream()
                .filter(p -> selectedInvoice.getInvoiceId().equals(p.getInvoiceId())).toList();
        if (payments.isEmpty()) {
            JLabel none = new JLabel("No payments recorded yet.");
            none.setFont(UiTheme.small());
            none.setForeground(UiTheme.textMuted());
            payHistoryPanel.add(none);
        } else {
            for (Payment p : payments) {
                JLabel l = new JLabel("•  " + (p.getPaidAt() != null ? p.getPaidAt().toLocalDate() : "")
                        + "  •  EGP " + p.getAmount().toPlainString() + "  •  " + p.getMethod());
                l.setFont(UiTheme.small());
                l.setForeground(UiTheme.textSecondary());
                l.setBorder(new EmptyBorder(2, 0, 2, 0));
                payHistoryPanel.add(l);
            }
        }
        payHistoryPanel.revalidate();
        payHistoryPanel.repaint();
    }

    private void openPaymentDialog() {
        if (selectedInvoice == null) return;
        if (!ctx.hasPermission(Permission.RECORD_PAYMENT)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: RECORD_PAYMENT");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Process Payment — " + selectedInvoice.getInvoiceId(), 400, 300);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));

        ModernTextField amtF = new ModernTextField("Amount in EGP");
        amtF.setText(selectedInvoice.getRemainingBalance().toPlainString());
        JComboBox<PaymentMethod> methodBox = UiComponents.styledCombo(new JComboBox<>(PaymentMethod.values()));

        form.add(new JLabel("Remaining Balance: EGP " + selectedInvoice.getRemainingBalance().toPlainString()));
        form.add(Box.createVerticalStrut(12));
        form.add(UiComponents.formRow("Payment Amount (EGP) *", amtF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Payment Method *", methodBox));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton submit = new ModernButton("Record Payment", Icons.Name.CHECK, BtnStyle.SUCCESS);
        cancel.addActionListener(e -> d.dispose());
        submit.addActionListener(e -> {
            try {
                BigDecimal amount = new BigDecimal(amtF.getText().trim());
                PaymentMethod m = (PaymentMethod) methodBox.getSelectedItem();
                Payment pay = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.RECORD_PAYMENT,
                        s -> ctx.facade.recordPayment(selectedInvoice.getInvoiceId(), amount, m, s.getUser().getUsername()));
                ctx.logAudit("PAYMENT_RECORDED", "Recorded " + pay.getPaymentId() + " (EGP " + pay.getAmount() + " " + m + ") for " + selectedInvoice.getInvoiceId());
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Payment " + pay.getPaymentId() + " recorded!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Invalid Payment", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(submit);
        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void openGenerateInvoiceDialog() {
        if (!ctx.hasPermission(Permission.GENERATE_INVOICE)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: GENERATE_INVOICE");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Generate Invoice (Facade + Adapters + Decorators)", 480, 390);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));

        List<Consultation> consults = ctx.consultationRepo.findAll();
        JComboBox<String> conBox = UiComponents.styledCombo(new JComboBox<>());
        for (Consultation c : consults) {
            conBox.addItem(c.getConsultationId() + " — " + ctx.getPatientName(c.getPatientId()));
        }
        if (consults.isEmpty()) conBox.addItem("No consultations available");

        JCheckBox includeLabs = new JCheckBox("Include linked Lab Tests (LabTestChargeAdapter)", true);
        includeLabs.setOpaque(false);
        includeLabs.setForeground(UiTheme.textPrimary());
        JCheckBox includeMeds = new JCheckBox("Include Dispensed Medications (MedicationChargeAdapter)", true);
        includeMeds.setOpaque(false);
        includeMeds.setForeground(UiTheme.textPrimary());
        JCheckBox insured = new JCheckBox("Patient has insurance coverage");
        insured.setOpaque(false);
        insured.setForeground(UiTheme.textPrimary());

        JLabel info = new JLabel("<html><span style='color:#64748B;'>Pricing pipeline: BaseInvoiceCalculator → DiscountDecorator (5%) → InsuranceCoverageDecorator → ServiceFeeDecorator (EGP 25)</span></html>");
        info.setFont(UiTheme.small());

        form.add(UiComponents.formRow("Consultation *", conBox));
        form.add(Box.createVerticalStrut(12));
        form.add(includeLabs);
        form.add(Box.createVerticalStrut(6));
        form.add(includeMeds);
        form.add(Box.createVerticalStrut(6));
        form.add(insured);
        form.add(Box.createVerticalStrut(12));
        form.add(info);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton gen = new ModernButton("Generate Invoice", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        gen.addActionListener(e -> {
            try {
                if (conBox.getSelectedItem() == null || !conBox.getSelectedItem().toString().contains(" — ")) {
                    throw new IllegalArgumentException("Please select a valid consultation.");
                }
                String conId = conBox.getSelectedItem().toString().split(" — ")[0];
                Consultation con = ctx.consultationRepo.findById(conId).orElseThrow();
                Doctor doc = ctx.doctorRepo.findById(con.getDoctorId()).orElseThrow();

                List<BillableItem> items = new ArrayList<>();
                items.add(new ConsultationChargeAdapter(doc, con));
                if (includeLabs.isSelected()) {
                    for (LabTestRequest l : ctx.labTestRepo.findAll()) {
                        if (conId.equals(l.getConsultationId())) items.add(new LabTestChargeAdapter(l));
                    }
                }
                if (includeMeds.isSelected() && con.getPrescriptionId() != null) {
                    for (DispenseRecord dr : ctx.dispenseRepo.findAll()) {
                        if (con.getPrescriptionId().equals(dr.getPrescriptionId())) items.add(new MedicationChargeAdapter(dr));
                    }
                }

                InvoiceContext ic = new InvoiceContext(con.getPatientId(), insured.isSelected(), insured.isSelected() ? new BigDecimal("0.20") : BigDecimal.ZERO);
                Invoice inv = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.GENERATE_INVOICE,
                        s -> ctx.facade.completeVisitAndBill(con.getPatientId(), conId, items, ic));
                ctx.logAudit("INVOICE_GENERATED", "Generated " + inv.getInvoiceId() + " for " + conId + " (EGP " + inv.getTotalAmount() + ")");
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Invoice " + inv.getInvoiceId() + " generated!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Invoice Generation Failed", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(gen);

        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }
}
