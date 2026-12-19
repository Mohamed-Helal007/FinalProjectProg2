package com.hospital.ui;

import com.hospital.clinical.*;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CareFlow Pharmacy & Inventory workspace matching PDF p. 7 mockup:
 * - Medication inventory table with stock status pills, reorder levels, EGP prices, Add Stock & Add Medication
 * - Pending & Partial Prescriptions dispensing with atomic PharmacyService transactions + LowStockEvent triggers
 */
public final class PharmacyPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final ModernTextField searchField = new ModernTextField("Search medication name...");
    private final DefaultTableModel invModel;
    private final JTable invTable;

    private final DefaultTableModel rxModel;
    private final JTable rxTable;

    private final DefaultTableModel dispenseModel;

    public PharmacyPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.smallBold());

        // Tab 1: Medication Inventory (matches PDF p. 7!)
        RoundedCard invCard = new RoundedCard(new BorderLayout(0, 12));
        invModel = new DefaultTableModel(new String[]{"Med ID", "Medication", "Category", "Stock", "Reorder Level", "Unit Price", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        invTable = UiComponents.createModernTable(invModel, 6);

        JPanel invActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        invActions.setOpaque(false);
        searchField.setPreferredSize(new Dimension(200, 36));
        ModernButton addMedBtn = new ModernButton("New Medication", Icons.Name.PLUS, BtnStyle.SECONDARY);
        ModernButton addStockBtn = new ModernButton("+ Add Stock", Icons.Name.CHECK, BtnStyle.BLUE);
        addMedBtn.addActionListener(e -> openNewMedDialog());
        addStockBtn.addActionListener(e -> openAddStockDialog());
        invActions.add(searchField);
        invActions.add(addMedBtn);
        invActions.add(addStockBtn);

        invCard.add(UiComponents.sectionHeader("Pharmacy & Inventory", "Real-time stock tracking with LowStockObserver alerts", invActions), BorderLayout.NORTH);
        invCard.add(UiComponents.modernScroll(invTable), BorderLayout.CENTER);

        // Tab 2: Prescriptions Queue & Dispensing
        RoundedCard rxCard = new RoundedCard(new BorderLayout(0, 12));
        rxModel = new DefaultTableModel(new String[]{"Rx ID", "Patient", "Doctor", "Items Summary", "Created", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        rxTable = UiComponents.createModernTable(rxModel, 5);
        JPanel rxActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rxActions.setOpaque(false);
        ModernButton dispenseBtn = new ModernButton("Dispense Selected", Icons.Name.PHARMACY, BtnStyle.PRIMARY);
        dispenseBtn.addActionListener(e -> openDispenseDialog());
        rxActions.add(dispenseBtn);
        rxCard.add(UiComponents.sectionHeader("Prescriptions Queue", "Supports full & partial fulfillment with stock validation", rxActions), BorderLayout.NORTH);
        rxCard.add(UiComponents.modernScroll(rxTable), BorderLayout.CENTER);

        // Tab 3: Dispense History
        RoundedCard dispCard = new RoundedCard(new BorderLayout(0, 12));
        dispenseModel = new DefaultTableModel(new String[]{"Dispense ID", "Rx ID", "Pharmacist", "Items", "Total (EGP)", "Timestamp"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable dispTable = UiComponents.createModernTable(dispenseModel);
        dispCard.add(UiComponents.sectionHeader("Dispense Records", "Completed pharmacy fulfillments linked to billing", null), BorderLayout.NORTH);
        dispCard.add(UiComponents.modernScroll(dispTable), BorderLayout.CENTER);

        tabs.addTab("Inventory", invCard);
        tabs.addTab("Prescriptions", rxCard);
        tabs.addTab("Dispense History", dispCard);

        add(tabs, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshInventory(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshInventory(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshInventory(); }
        });

        refreshData();
    }

    @Override
    public void refreshData() {
        refreshInventory();
        refreshPrescriptions();
        refreshDispenses();
    }

    private void refreshInventory() {
        String q = searchField.getText().trim().toLowerCase();
        invModel.setRowCount(0);
        for (Medication m : ctx.medicationRepo.findAll()) {
            if (!q.isEmpty() && !m.getName().toLowerCase().contains(q) && !m.getCategory().toLowerCase().contains(q)) continue;
            invModel.addRow(new Object[]{
                    m.getMedicationId(), m.getName(), m.getCategory(),
                    m.getStockQty(), m.getReorderThreshold(),
                    "EGP " + m.getUnitPrice().toPlainString(), m.getStockStatus().name()
            });
        }
    }

    private void refreshPrescriptions() {
        rxModel.setRowCount(0);
        for (Prescription rx : ctx.prescriptionRepo.findAll()) {
            StringBuilder items = new StringBuilder();
            for (PrescriptionItem it : rx.getItems()) {
                if (!items.isEmpty()) items.append(", ");
                items.append(ctx.getMedicationName(it.getMedicationId()))
                        .append(" (").append(it.getDispensedQty()).append("/").append(it.getPrescribedQty()).append(")");
            }
            rxModel.addRow(new Object[]{
                    rx.getPrescriptionId(), ctx.getPatientName(rx.getPatientId()),
                    ctx.getDoctorName(rx.getDoctorId()), items.toString(),
                    rx.getCreatedAt().toString().replace('T', ' ').substring(0, 16),
                    rx.getStatus().name()
            });
        }
    }

    private void refreshDispenses() {
        dispenseModel.setRowCount(0);
        for (DispenseRecord dr : ctx.dispenseRepo.findAll()) {
            dispenseModel.addRow(new Object[]{
                    dr.getDispenseId(), dr.getPrescriptionId(), dr.getPharmacistId(),
                    dr.getDispensedItems().toString(), dr.getTotalCharge().toPlainString(),
                    dr.getDispensedAt().toString().replace('T', ' ').substring(0, 16)
            });
        }
    }

    private void openAddStockDialog() {
        if (!ctx.hasPermission(Permission.MANAGE_INVENTORY)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_INVENTORY");
            return;
        }
        int r = invTable.getSelectedRow();
        if (r < 0) {
            UiComponents.toastWarn(this, "Select a medication row first.");
            return;
        }
        String medId = String.valueOf(invModel.getValueAt(r, 0));
        String medName = String.valueOf(invModel.getValueAt(r, 1));
        String input = JOptionPane.showInputDialog(this, "Add stock quantity for " + medName + ":", "50");
        if (input == null || input.isBlank()) return;
        try {
            int qty = Integer.parseInt(input.trim());
            ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.MANAGE_INVENTORY, s -> {
                ctx.pharmacyService.addStock(medId, qty);
                ctx.logAudit("STOCK_ADDED", "Added " + qty + " units to " + medName + " (" + medId + ")");
                return null;
            });
            refreshData();
            UiComponents.toastSuccess(this, "Added +" + qty + " units to " + medName);
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Stock Update Error", ex.getMessage());
        }
    }

    private void openNewMedDialog() {
        if (!ctx.hasPermission(Permission.MANAGE_INVENTORY)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: MANAGE_INVENTORY");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Add New Medication", 430, 420);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(18, 22, 12, 22));

        ModernTextField nameF = new ModernTextField("e.g. Ceftriaxone 1g");
        ModernTextField catF = new ModernTextField("Antibiotic");
        ModernTextField qtyF = new ModernTextField("50");
        ModernTextField threshF = new ModernTextField("15");
        ModernTextField priceF = new ModernTextField("65.00");

        form.add(UiComponents.formRow("Medication Name *", nameF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Category *", catF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Initial Stock *", qtyF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Reorder Threshold *", threshF));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Unit Price (EGP) *", priceF));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton save = new ModernButton("Save Medication", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                String id = String.format("MED-%03d", ctx.medicationRepo.findAll().size() + 1);
                Medication med = new Medication(id, nameF.getText().trim(), catF.getText().trim(),
                        Integer.parseInt(qtyF.getText().trim()), Integer.parseInt(threshF.getText().trim()),
                        new BigDecimal(priceF.getText().trim()));
                ctx.medicationRepo.save(med);
                ctx.logAudit("MEDICATION_ADDED", "Added medication " + med.getName() + " (" + id + ")");
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Medication " + med.getName() + " added!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Invalid Medication", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void openDispenseDialog() {
        if (!ctx.hasPermission(Permission.DISPENSE_MEDICATION)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: DISPENSE_MEDICATION");
            return;
        }
        int r = rxTable.getSelectedRow();
        if (r < 0) {
            UiComponents.toastWarn(this, "Select a prescription row first.");
            return;
        }
        String rxId = String.valueOf(rxModel.getValueAt(r, 0));
        Prescription rx = ctx.prescriptionRepo.findById(rxId).orElse(null);
        if (rx == null) return;
        if (rx.getStatus() == PrescriptionStatus.DISPENSED) {
            UiComponents.toastInfo(this, "Prescription " + rxId + " is already fully dispensed.");
            return;
        }

        JDialog d = UiComponents.createDialog(this, "Dispense Prescription — " + rxId, 520, 420);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(18, 22, 12, 22));

        Map<String, JSpinner> spinners = new LinkedHashMap<>();
        for (PrescriptionItem it : rx.getItems()) {
            int rem = it.getRemainingQty();
            if (rem <= 0) continue;
            int stk = ctx.medicationRepo.findById(it.getMedicationId()).map(Medication::getStockQty).orElse(0);
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(6, 0, 6, 0));
            JLabel lbl = new JLabel(ctx.getMedicationName(it.getMedicationId()) + "  (Remaining: " + rem + ", Stock: " + stk + ")");
            lbl.setFont(UiTheme.smallBold());
            lbl.setForeground(stk < rem ? UiTheme.amber() : UiTheme.textPrimary());
            JSpinner sp = new JSpinner(new SpinnerNumberModel(Math.min(rem, Math.max(0, stk)), 0, rem, 1));
            sp.setPreferredSize(new Dimension(80, 32));
            spinners.put(it.getMedicationId(), sp);
            row.add(lbl, BorderLayout.CENTER);
            row.add(sp, BorderLayout.EAST);
            body.add(row);
        }

        JCheckBox partialCb = new JCheckBox("Allow partial fulfillment if stock is insufficient", true);
        partialCb.setFont(UiTheme.small());
        partialCb.setOpaque(false);
        partialCb.setForeground(UiTheme.textSecondary());
        body.add(Box.createVerticalStrut(12));
        body.add(partialCb);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton disp = new ModernButton("Confirm Dispense", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        disp.addActionListener(e -> {
            try {
                Map<String, Integer> req = new LinkedHashMap<>();
                for (Map.Entry<String, JSpinner> en : spinners.entrySet()) {
                    int val = (Integer) en.getValue().getValue();
                    if (val > 0) req.put(en.getKey(), val);
                }
                DispenseRecord rec = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.DISPENSE_MEDICATION,
                        s -> ctx.pharmacyService.dispensePrescription(rxId, s.getUser().getUsername(), req, partialCb.isSelected()));
                ctx.logAudit("PRESCRIPTION_DISPENSED", "Dispensed " + rxId + " (" + rec.getDispenseId() + ") total EGP " + rec.getTotalCharge());
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Dispensed! Record " + rec.getDispenseId() + " • EGP " + rec.getTotalCharge());
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Dispensing Rejected", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(disp);

        d.add(UiComponents.modernScroll(body), BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }
}
