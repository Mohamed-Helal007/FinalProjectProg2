package com.hospital.ui;

import com.hospital.clinical.*;
import com.hospital.patient.Patient;
import com.hospital.scheduling.Appointment;
import com.hospital.scheduling.AppointmentStatus;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CareFlow Consultation Workspace matching PDF p. 6 mockup:
 * Active patient header + Complete Visit button, Patient Summary card (allergies + history),
 * segmented tabs (Vitals 2x2 cards, Diagnosis & Notes, Lab Tests, Prescription).
 */
public final class ConsultationsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final JComboBox<String> activeApptBox = UiComponents.styledCombo(new JComboBox<>());
    private final JLabel bannerTitle = new JLabel("Select an active IN_PROGRESS appointment");
    private final JLabel bannerSub = new JLabel("Patient ID • Doctor • Department");

    private final JLabel allergiesLbl = new JLabel("None recorded");
    private final JPanel historyList = new JPanel();

    // Vitals inputs
    private final ModernTextField bpField = new ModernTextField("120/80");
    private final ModernTextField hrField = new ModernTextField("76");
    private final ModernTextField tempField = new ModernTextField("36.8");
    private final ModernTextField spo2Field = new ModernTextField("98");

    // Diagnosis & notes
    private final ModernTextField symptomsField = new ModernTextField("Presenting symptoms...");
    private final ModernTextField diagnosisField = new ModernTextField("Enter diagnosis...");
    private final JTextArea notesArea = UiComponents.styledTextArea(5, "Clinical notes & follow-up instructions");

    // Lab Tests
    private final ModernTextField labNameField = new ModernTextField("e.g. Full Blood Count (CBC)");
    private final ModernTextField labFeeField = new ModernTextField("250.00");
    private final DefaultTableModel labModel;
    private final List<LabTestRequest> pendingLabs = new ArrayList<>();

    // Prescription draft
    private final JComboBox<String> medBox = UiComponents.styledCombo(new JComboBox<>());
    private final ModernTextField dosageField = new ModernTextField("500mg");
    private final ModernTextField freqField = new ModernTextField("Twice daily");
    private final ModernTextField durField = new ModernTextField("7");
    private final ModernTextField qtyField = new ModernTextField("14");
    private final ModernTextField instrField = new ModernTextField("After meals");
    private final DefaultTableModel rxDraftModel;
    private final List<PrescriptionItem> draftRxItems = new ArrayList<>();

    private final DefaultTableModel historyTableModel;
    private Appointment selectedAppt;

    public ConsultationsPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // 1. Top Patient Banner (matches PDF p. 6!)
        RoundedCard banner = new RoundedCard(new BorderLayout(14, 0));
        banner.accentTop(UiTheme.primary());
        banner.setBorder(new EmptyBorder(14, 20, 14, 20));

        JPanel bLeft = new JPanel();
        bLeft.setOpaque(false);
        bLeft.setLayout(new BoxLayout(bLeft, BoxLayout.Y_AXIS));
        bannerTitle.setFont(UiTheme.h1());
        bannerTitle.setForeground(UiTheme.textPrimary());
        bannerSub.setFont(UiTheme.small());
        bannerSub.setForeground(UiTheme.textMuted());
        bLeft.add(bannerTitle);
        bLeft.add(bannerSub);

        JPanel bRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bRight.setOpaque(false);
        activeApptBox.setPreferredSize(new Dimension(280, 36));
        ModernButton completeBtn = new ModernButton("Complete Visit", Icons.Name.CHECK, BtnStyle.SUCCESS);
        completeBtn.addActionListener(e -> completeVisit());
        bRight.add(activeApptBox);
        bRight.add(completeBtn);

        banner.add(bLeft, BorderLayout.CENTER);
        banner.add(bRight, BorderLayout.EAST);

        // 2. Main Split Workspace
        JPanel split = new JPanel(new BorderLayout(16, 0));
        split.setOpaque(false);

        // Left: Patient Summary
        RoundedCard summaryCard = new RoundedCard(new BorderLayout(0, 12));
        summaryCard.setPreferredSize(new Dimension(290, 0));
        JLabel sTitle = new JLabel("Patient Summary");
        sTitle.setFont(UiTheme.h2());
        sTitle.setForeground(UiTheme.textPrimary());

        JPanel sBody = new JPanel();
        sBody.setOpaque(false);
        sBody.setLayout(new BoxLayout(sBody, BoxLayout.Y_AXIS));

        JLabel alHdr = new JLabel("ALLERGIES");
        alHdr.setFont(UiTheme.micro());
        alHdr.setForeground(UiTheme.rose());
        allergiesLbl.setFont(UiTheme.bodyBold());
        allergiesLbl.setForeground(UiTheme.rose());

        JLabel pvHdr = new JLabel("PREVIOUS VISITS & DIAGNOSES");
        pvHdr.setFont(UiTheme.micro());
        pvHdr.setForeground(UiTheme.textMuted());

        historyList.setOpaque(false);
        historyList.setLayout(new BoxLayout(historyList, BoxLayout.Y_AXIS));

        sBody.add(alHdr);
        sBody.add(Box.createVerticalStrut(4));
        sBody.add(allergiesLbl);
        sBody.add(Box.createVerticalStrut(18));
        sBody.add(pvHdr);
        sBody.add(Box.createVerticalStrut(8));
        sBody.add(historyList);

        summaryCard.add(sTitle, BorderLayout.NORTH);
        summaryCard.add(UiComponents.modernScroll(sBody), BorderLayout.CENTER);

        // Right: Tabbed Clinical Workspace
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.smallBold());

        // Tab A: Vitals & Diagnosis
        JPanel vitalsTab = new JPanel(new BorderLayout(0, 14));
        vitalsTab.setOpaque(false);
        vitalsTab.setBorder(new EmptyBorder(12, 4, 4, 4));

        JPanel vitalsGrid = new JPanel(new GridLayout(2, 2, 14, 14));
        vitalsGrid.setOpaque(false);
        vitalsGrid.add(vitalCard("Blood Pressure (mmHg)", bpField, new Color(0xF43F5E)));
        vitalsGrid.add(vitalCard("Heart Rate (bpm)", hrField, new Color(0x0284C7)));
        vitalsGrid.add(vitalCard("Temperature (°C)", tempField, new Color(0xF59E0B)));
        vitalsGrid.add(vitalCard("Oxygen Saturation (%)", spo2Field, new Color(0x10B981)));

        RoundedCard dxCard = new RoundedCard(new BorderLayout(0, 10));
        JPanel dxFields = new JPanel();
        dxFields.setOpaque(false);
        dxFields.setLayout(new BoxLayout(dxFields, BoxLayout.Y_AXIS));
        dxFields.add(UiComponents.formRow("Presenting Symptoms", symptomsField));
        dxFields.add(Box.createVerticalStrut(10));
        dxFields.add(UiComponents.formRow("Primary Diagnosis *", diagnosisField));
        dxFields.add(Box.createVerticalStrut(10));
        dxFields.add(UiComponents.formRow("Clinical Notes", UiComponents.modernScroll(notesArea)));
        dxCard.add(dxFields, BorderLayout.CENTER);

        vitalsTab.add(vitalsGrid, BorderLayout.NORTH);
        vitalsTab.add(dxCard, BorderLayout.CENTER);

        // Tab B: Lab Tests
        labModel = new DefaultTableModel(new String[]{"Test ID", "Test Name", "Fee (EGP)", "Status", "Patient"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JPanel labTab = buildLabTab();

        // Tab C: Prescription Builder
        rxDraftModel = new DefaultTableModel(new String[]{"Medication", "Dosage", "Frequency", "Days", "Qty", "Instructions"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JPanel rxTab = buildPrescriptionTab();

        // Tab D: Completed Consultations
        historyTableModel = new DefaultTableModel(new String[]{"Consult ID", "Patient", "Doctor", "Diagnosis", "Vitals", "Completed"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable histTable = UiComponents.createModernTable(historyTableModel);
        RoundedCard histTab = new RoundedCard(new BorderLayout(0, 10));
        histTab.add(UiComponents.sectionHeader("Consultation Archive", "Atomic transactions persisted to consultations.csv & medical_records.csv", null), BorderLayout.NORTH);
        histTab.add(UiComponents.modernScroll(histTable), BorderLayout.CENTER);

        tabs.addTab("Vitals & Diagnosis", vitalsTab);
        tabs.addTab("Lab Tests", labTab);
        tabs.addTab("Prescription", rxTab);
        tabs.addTab("Completed Records", histTab);

        split.add(summaryCard, BorderLayout.WEST);
        split.add(tabs, BorderLayout.CENTER);

        add(banner, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        activeApptBox.addActionListener(e -> loadSelectedAppointment());
        bpField.setText("120/80");
        hrField.setText("76");
        tempField.setText("36.7");
        spo2Field.setText("98");

        refreshData();
    }

    private RoundedCard vitalCard(String label, ModernTextField field, Color accent) {
        RoundedCard c = new RoundedCard(new BorderLayout(0, 8)).radius(14);
        c.accentTop(accent);
        c.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.smallBold());
        l.setForeground(UiTheme.textSecondary());
        field.setFont(UiTheme.font(Font.BOLD, 16));
        c.add(l, BorderLayout.NORTH);
        c.add(field, BorderLayout.CENTER);
        return c;
    }

    private JPanel buildLabTab() {
        RoundedCard card = new RoundedCard(new BorderLayout(0, 12));
        JPanel addBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        addBar.setOpaque(false);
        labNameField.setPreferredSize(new Dimension(240, 36));
        labFeeField.setPreferredSize(new Dimension(110, 36));
        ModernButton addLab = new ModernButton("Request Test", Icons.Name.PLUS, BtnStyle.BLUE);
        addLab.addActionListener(e -> addLabTest());
        addBar.add(labNameField);
        addBar.add(labFeeField);
        addBar.add(addLab);

        JTable labTable = UiComponents.createModernTable(labModel, 3);
        ModernButton advBtn = new ModernButton("Advance Status", Icons.Name.ARROW_RIGHT, BtnStyle.SECONDARY);
        advBtn.addActionListener(e -> {
            int r = labTable.getSelectedRow();
            if (r < 0) return;
            String id = String.valueOf(labModel.getValueAt(r, 0));
            ctx.labTestRepo.findById(id).ifPresent(t -> {
                LabTestStatus next = switch (t.getStatus()) {
                    case REQUESTED -> LabTestStatus.IN_PROGRESS;
                    case IN_PROGRESS -> LabTestStatus.COMPLETED;
                    default -> t.getStatus();
                };
                t.setStatus(next);
                ctx.labTestRepo.save(t);
                refreshData();
                UiComponents.toastSuccess(this, "Lab test " + id + " -> " + next);
            });
        });

        card.add(UiComponents.sectionHeader("Lab Test Requests", "Linked to consultation & billable via LabTestChargeAdapter", addBar), BorderLayout.NORTH);
        card.add(UiComponents.modernScroll(labTable), BorderLayout.CENTER);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(advBtn);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildPrescriptionTab() {
        RoundedCard card = new RoundedCard(new BorderLayout(0, 12));
        JPanel form = new JPanel(new GridLayout(2, 3, 10, 8));
        form.setOpaque(false);
        form.add(UiComponents.formRow("Medication", medBox));
        form.add(UiComponents.formRow("Dosage", dosageField));
        form.add(UiComponents.formRow("Frequency", freqField));
        form.add(UiComponents.formRow("Duration (days)", durField));
        form.add(UiComponents.formRow("Quantity", qtyField));
        form.add(UiComponents.formRow("Instructions", instrField));

        ModernButton addItemBtn = new ModernButton("Add Medication to Prescription", Icons.Name.PLUS, BtnStyle.PRIMARY);
        addItemBtn.addActionListener(e -> addDraftRxItem());
        ModernButton clearBtn = new ModernButton("Clear Draft", BtnStyle.SECONDARY);
        clearBtn.addActionListener(e -> { draftRxItems.clear(); reloadDraftRxTable(); });

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(form, BorderLayout.CENTER);
        JPanel act = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        act.setOpaque(false);
        act.add(clearBtn);
        act.add(addItemBtn);
        top.add(act, BorderLayout.SOUTH);

        JTable rxTable = UiComponents.createModernTable(rxDraftModel);
        card.add(top, BorderLayout.NORTH);
        card.add(UiComponents.modernScroll(rxTable), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData() {
        // Populate medications
        medBox.removeAllItems();
        for (Medication m : ctx.medicationRepo.findAll()) {
            medBox.addItem(m.getMedicationId() + " — " + m.getName() + " (stk " + m.getStockQty() + ")");
        }

        // Populate IN_PROGRESS appointments
        activeApptBox.removeAllItems();
        List<Appointment> inProg = ctx.appointmentRepo.findAll().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.IN_PROGRESS).toList();
        for (Appointment a : inProg) {
            activeApptBox.addItem(a.getId() + " — " + ctx.getPatientName(a.getPatientId()));
        }
        if (inProg.isEmpty()) {
            activeApptBox.addItem("No IN_PROGRESS visits");
            selectedAppt = null;
        }
        loadSelectedAppointment();

        // Labs table
        labModel.setRowCount(0);
        for (LabTestRequest t : ctx.labTestRepo.findAll()) {
            labModel.addRow(new Object[]{t.getTestId(), t.getTestName(), t.getFee().toPlainString(), t.getStatus().name(), ctx.getPatientName(t.getPatientId())});
        }

        // Completed consultations archive
        historyTableModel.setRowCount(0);
        for (Consultation c : ctx.consultationRepo.findAll()) {
            String vs = c.getVitals() != null ? c.getVitals().getBloodPressure() + " / " + c.getVitals().getHeartRateBpm() + "bpm" : "-";
            historyTableModel.addRow(new Object[]{
                    c.getConsultationId(), ctx.getPatientName(c.getPatientId()),
                    ctx.getDoctorName(c.getDoctorId()), c.getDiagnosis(), vs,
                    c.getCompletedAt() != null ? c.getCompletedAt().toString().replace('T', ' ').substring(0, 16) : "-"
            });
        }
    }

    private void loadSelectedAppointment() {
        Object sel = activeApptBox.getSelectedItem();
        historyList.removeAll();
        if (sel == null || !sel.toString().contains(" — ")) {
            selectedAppt = null;
            bannerTitle.setText("No Active Consultation Selected");
            bannerSub.setText("Start a patient from the Patient Queue tab to begin consultation.");
            allergiesLbl.setText("—");
            return;
        }
        String apptId = sel.toString().split(" — ")[0];
        selectedAppt = ctx.appointmentRepo.findById(apptId).orElse(null);
        if (selectedAppt == null) return;

        Patient p = ctx.patientRepo.findById(selectedAppt.getPatientId()).orElse(null);
        bannerTitle.setText("Patient: " + (p != null ? p.getFullName() : selectedAppt.getPatientId()));
        bannerSub.setText("ID " + selectedAppt.getPatientId()
                + (p != null ? "  •  " + p.getAge() + " yrs" : "")
                + "  •  " + ctx.getDoctorName(selectedAppt.getDoctorId())
                + "  •  " + ctx.getDepartmentName(selectedAppt.getDepartmentId()));
        allergiesLbl.setText(p == null || p.getAllergies().isEmpty() ? "No known allergies" : String.join(", ", p.getAllergies()));

        List<MedicalRecord> hist = ctx.consultationService.getPatientMedicalHistory(selectedAppt.getPatientId());
        if (hist.isEmpty()) {
            JLabel none = new JLabel("First visit — no prior medical records.");
            none.setFont(UiTheme.small());
            none.setForeground(UiTheme.textMuted());
            historyList.add(none);
        } else {
            for (MedicalRecord r : hist) {
                JLabel l = new JLabel("<html><b>" + r.getSummary() + "</b><br><span style='color:#64748B;'>"
                        + (r.getRecordedAt() != null ? r.getRecordedAt().toLocalDate() : "") + " • " + r.getConsultationId() + "</span></html>");
                l.setFont(UiTheme.small());
                l.setForeground(UiTheme.textPrimary());
                l.setBorder(new EmptyBorder(4, 2, 8, 2));
                historyList.add(l);
            }
        }
        historyList.revalidate();
        historyList.repaint();
    }

    private void addLabTest() {
        if (selectedAppt == null) {
            UiComponents.toastWarn(this, "Select an IN_PROGRESS appointment first.");
            return;
        }
        try {
            String name = labNameField.getText().trim();
            BigDecimal fee = new BigDecimal(labFeeField.getText().trim());
            if (name.isEmpty()) throw new IllegalArgumentException("Test name is required.");
            String nextId = String.format("LAB-%04d", ctx.labTestRepo.findAll().size() + 1);
            String conId = nextConsultationId();
            LabTestRequest req = new LabTestRequest(nextId, conId, selectedAppt.getPatientId(), name, fee, LabTestStatus.REQUESTED, LocalDateTime.now());
            ctx.labTestRepo.save(req);
            pendingLabs.add(req);
            labNameField.setText("");
            refreshData();
            UiComponents.toastSuccess(this, "Requested lab test " + nextId);
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Lab Request Error", ex.getMessage());
        }
    }

    private void addDraftRxItem() {
        try {
            if (medBox.getSelectedItem() == null) return;
            String medId = medBox.getSelectedItem().toString().split(" — ")[0];
            String dosage = dosageField.getText().trim();
            String freq = freqField.getText().trim();
            int days = Integer.parseInt(durField.getText().trim());
            int qty = Integer.parseInt(qtyField.getText().trim());
            String instr = instrField.getText().trim();
            PrescriptionItem item = new PrescriptionItem(medId, dosage, freq, days, instr, qty, 0);
            draftRxItems.add(item);
            reloadDraftRxTable();
            UiComponents.toastSuccess(this, "Added " + ctx.getMedicationName(medId));
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Invalid Prescription Item", ex.getMessage());
        }
    }

    private void reloadDraftRxTable() {
        rxDraftModel.setRowCount(0);
        for (PrescriptionItem it : draftRxItems) {
            rxDraftModel.addRow(new Object[]{ctx.getMedicationName(it.getMedicationId()), it.getDosage(), it.getFrequency(), it.getDurationDays(), it.getPrescribedQty(), it.getInstructions()});
        }
    }

    private String nextConsultationId() {
        return String.format("CON-%04d", ctx.consultationRepo.findAll().size() + 1);
    }

    private void completeVisit() {
        if (!ctx.hasPermission(Permission.RECORD_CONSULTATION)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: RECORD_CONSULTATION");
            return;
        }
        if (selectedAppt == null) {
            UiComponents.toastWarn(this, "Select an active IN_PROGRESS appointment first.");
            return;
        }
        try {
            String conId = nextConsultationId();
            VitalSigns vitals = new VitalSigns(
                    bpField.getText().trim(),
                    Integer.parseInt(hrField.getText().trim()),
                    Double.parseDouble(tempField.getText().trim()),
                    Integer.parseInt(spo2Field.getText().trim())
            );

            String rxId = null;
            if (!draftRxItems.isEmpty()) {
                rxId = String.format("RX-%04d", ctx.prescriptionRepo.findAll().size() + 1);
                Prescription rx = new Prescription(rxId, conId, selectedAppt.getPatientId(), selectedAppt.getDoctorId(), draftRxItems, LocalDateTime.now());
                ctx.prescriptionRepo.save(rx);
            }

            Consultation.Builder builder = new Consultation.Builder()
                    .consultationId(conId)
                    .appointmentId(selectedAppt.getId())
                    .patientId(selectedAppt.getPatientId())
                    .doctorId(selectedAppt.getDoctorId())
                    .symptoms(symptomsField.getText().trim())
                    .vitals(vitals)
                    .diagnosis(diagnosisField.getText().trim())
                    .clinicalNotes(notesArea.getText().trim())
                    .prescriptionId(rxId)
                    .completedAt(LocalDateTime.now());

            for (LabTestRequest l : pendingLabs) builder.addTest(l.getTestId());

            Consultation saved = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.RECORD_CONSULTATION,
                    s -> ctx.consultationService.completeConsultation(builder));

            ctx.logAudit("CONSULTATION_COMPLETED", "Completed " + saved.getConsultationId() + " for " + saved.getPatientId());
            draftRxItems.clear();
            pendingLabs.clear();
            reloadDraftRxTable();
            symptomsField.setText("");
            diagnosisField.setText("");
            notesArea.setText("");
            refreshData();
            UiComponents.toastSuccess(this, "Visit completed! Record " + saved.getConsultationId() + " saved.");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Cannot Complete Consultation", ex.getMessage());
        }
    }
}
