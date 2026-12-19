package com.hospital.ui;

import com.hospital.core.PageRequest;
import com.hospital.core.PagedResult;
import com.hospital.patient.*;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CareFlow Patient Directory powered by PatientDirectoryService & PatientService.
 * Features live search, status/allergy filtering, sorting, pagination, registration,
 * editing, deactivation, and full medical/appointment/invoice history summary modal.
 */
public final class PatientsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final ModernTextField searchField = new ModernTextField("Search by name, ID, or phone...");
    private final ModernTextField allergyField = new ModernTextField("Filter allergy...");
    private final JComboBox<String> statusFilter = UiComponents.styledCombo(new JComboBox<>(new String[]{"All Status", "ACTIVE", "INACTIVE"}));
    private final JComboBox<String> sortBox = UiComponents.styledCombo(new JComboBox<>(new String[]{"ID", "Name", "Age", "Last Visit", "Status"}));

    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel pageInfo = new JLabel("Showing 0 patients");
    private final ModernButton prevBtn = new ModernButton("Prev", BtnStyle.SECONDARY);
    private final ModernButton nextBtn = new ModernButton("Next", BtnStyle.SECONDARY);

    private int currentPage = 0;
    private static final int PAGE_SIZE = 10;
    private int totalPages = 1;

    public PatientsPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // Toolbar Card
        RoundedCard toolbar = new RoundedCard(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        searchField.setPreferredSize(new Dimension(240, 36));
        allergyField.setPreferredSize(new Dimension(145, 36));
        statusFilter.setPreferredSize(new Dimension(125, 36));
        sortBox.setPreferredSize(new Dimension(120, 36));

        filters.add(searchField);
        filters.add(allergyField);
        filters.add(statusFilter);
        filters.add(sortBox);

        ModernButton addBtn = new ModernButton("Add Patient", Icons.Name.PLUS, BtnStyle.BLUE);
        addBtn.addActionListener(e -> openPatientDialog(null));

        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(addBtn, BorderLayout.EAST);

        // Table Card
        RoundedCard tableCard = new RoundedCard(new BorderLayout(0, 12));
        model = new DefaultTableModel(new String[]{
                "Patient ID", "Full Name", "Phone", "Age", "Allergies", "Last Visit", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UiComponents.createModernTable(model, 6);
        table.getColumnModel().getColumn(0).setPreferredWidth(95);
        table.getColumnModel().getColumn(1).setPreferredWidth(185);
        table.getColumnModel().getColumn(2).setPreferredWidth(135);
        table.getColumnModel().getColumn(3).setPreferredWidth(60);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);

        // Card header with action buttons
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        ModernButton viewBtn = new ModernButton("History", Icons.Name.ACTIVITY, BtnStyle.SECONDARY);
        ModernButton editBtn = new ModernButton("Edit", Icons.Name.EDIT, BtnStyle.SECONDARY);
        ModernButton deactBtn = new ModernButton("Deactivate", Icons.Name.TRASH, BtnStyle.DANGER);

        viewBtn.addActionListener(e -> viewSelectedHistory());
        editBtn.addActionListener(e -> {
            Patient p = selectedPatient();
            if (p != null) openPatientDialog(p);
        });
        deactBtn.addActionListener(e -> deactivateSelected());

        actions.add(viewBtn);
        actions.add(editBtn);
        actions.add(deactBtn);

        tableCard.add(UiComponents.sectionHeader("Patient Directory", "Double-click any row to inspect medical history & invoices", actions), BorderLayout.NORTH);
        tableCard.add(UiComponents.modernScroll(table), BorderLayout.CENTER);

        // Footer pagination
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        pageInfo.setFont(UiTheme.small());
        pageInfo.setForeground(UiTheme.textMuted());
        JPanel pgBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pgBtns.setOpaque(false);
        prevBtn.addActionListener(e -> { if (currentPage > 0) { currentPage--; refreshData(); } });
        nextBtn.addActionListener(e -> { if (currentPage + 1 < totalPages) { currentPage++; refreshData(); } });
        pgBtns.add(prevBtn);
        pgBtns.add(nextBtn);
        footer.add(pageInfo, BorderLayout.WEST);
        footer.add(pgBtns, BorderLayout.EAST);
        tableCard.add(footer, BorderLayout.SOUTH);

        add(toolbar, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);

        // Listeners
        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { currentPage = 0; refreshData(); }
            @Override public void removeUpdate(DocumentEvent e) { currentPage = 0; refreshData(); }
            @Override public void changedUpdate(DocumentEvent e) { currentPage = 0; refreshData(); }
        };
        searchField.getDocument().addDocumentListener(dl);
        allergyField.getDocument().addDocumentListener(dl);
        statusFilter.addActionListener(e -> { currentPage = 0; refreshData(); });
        sortBox.addActionListener(e -> { currentPage = 0; refreshData(); });

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) viewSelectedHistory();
            }
        });

        refreshData();
    }

    @Override
    public void refreshData() {
        PatientFilter filter = new PatientFilter();
        if (!searchField.getText().isBlank()) filter.withKeyword(searchField.getText().trim());
        if (!allergyField.getText().isBlank()) filter.withAllergy(allergyField.getText().trim());
        String st = String.valueOf(statusFilter.getSelectedItem());
        if (!"All Status".equals(st)) filter.withStatus(PatientStatus.valueOf(st));

        String sortKey = switch (String.valueOf(sortBox.getSelectedItem())) {
            case "Name" -> "fullname";
            case "Age" -> "age";
            case "Last Visit" -> "lastvisitdate";
            case "Status" -> "status";
            default -> "id";
        };

        PagedResult<Patient> page = ctx.patientDirectoryService.search(filter, PageRequest.of(currentPage, PAGE_SIZE, sortKey, true));
        totalPages = Math.max(1, page.getTotalPages());

        model.setRowCount(0);
        for (Patient p : page.getItems()) {
            String allergies = p.getAllergies().isEmpty() ? "None" : String.join(", ", p.getAllergies());
            String last = p.getLastVisitDate() == null ? "—" : p.getLastVisitDate().toString();
            model.addRow(new Object[]{
                    p.getId(), p.getFullName(), p.getPhone(), p.getAge(), allergies, last, p.getStatus().name()
            });
        }
        pageInfo.setText("Showing " + page.getItems().size() + " of " + page.getTotalItems()
                + " patients  •  Page " + (currentPage + 1) + " / " + totalPages);
        prevBtn.setEnabled(currentPage > 0);
        nextBtn.setEnabled(currentPage + 1 < totalPages);
    }

    private Patient selectedPatient() {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiComponents.toastWarn(this, "Please select a patient first.");
            return null;
        }
        String id = String.valueOf(model.getValueAt(r, 0));
        return ctx.patientService.getPatientById(id);
    }

    private void openPatientDialog(Patient existing) {
        Permission perm = existing == null ? Permission.REGISTER_PATIENT : Permission.UPDATE_PATIENT;
        if (!ctx.hasPermission(perm)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: " + perm);
            return;
        }

        JDialog d = UiComponents.createDialog(this, existing == null ? "Register New Patient" : "Edit Patient — " + existing.getId(), 500, 560);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(20, 24, 16, 24));

        ModernTextField nameF = new ModernTextField("Full name");
        ModernTextField phoneF = new ModernTextField("+20 100 555 0100");
        ModernTextField addrF = new ModernTextField("Street, District, City");
        ModernTextField dobF = new ModernTextField("YYYY-MM-DD");
        ModernTextField emergF = new ModernTextField("Emergency contact name & phone");
        ModernTextField allergyF = new ModernTextField("Comma-separated (e.g. Penicillin, Aspirin)");
        JComboBox<PatientStatus> statusBox = UiComponents.styledCombo(new JComboBox<>(PatientStatus.values()));

        if (existing != null) {
            nameF.setText(existing.getFullName());
            phoneF.setText(existing.getPhone());
            addrF.setText(existing.getAddress());
            dobF.setText(existing.getDateOfBirth().toString());
            emergF.setText(existing.getEmergencyContact());
            allergyF.setText(String.join(", ", existing.getAllergies()));
            statusBox.setSelectedItem(existing.getStatus());
        } else {
            dobF.setText("1995-01-15");
        }

        for (JComponent row : List.of(
                UiComponents.formRow("Full Name *", nameF),
                UiComponents.formRow("Phone Number * (7–15 digits)", phoneF),
                UiComponents.formRow("Address *", addrF),
                UiComponents.formRow("Date of Birth * (YYYY-MM-DD)", dobF),
                UiComponents.formRow("Emergency Contact *", emergF),
                UiComponents.formRow("Allergies (optional)", allergyF)
        )) {
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            form.add(row);
            form.add(Box.createVerticalStrut(10));
        }

        if (existing != null) {
            JPanel stRow = UiComponents.formRow("Patient Status", statusBox);
            stRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            form.add(stRow);
        }

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btns.setBackground(UiTheme.surface());
        btns.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.border()));
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton save = new ModernButton(existing == null ? "Register Patient" : "Save Changes", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                LocalDate dob = LocalDate.parse(dobF.getText().trim());
                List<String> allergies = Arrays.stream(allergyF.getText().split(","))
                        .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());

                ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), perm, s -> {
                    if (existing == null) {
                        Patient p = ctx.patientService.registerPatient(nameF.getText(), phoneF.getText(), addrF.getText(), dob, emergF.getText(), allergies);
                        ctx.logAudit("PATIENT_REGISTERED", "Registered patient " + p.getFullName() + " (" + p.getId() + ")");
                        return p;
                    } else {
                        Patient p = ctx.patientService.updatePatient(existing.getId(), nameF.getText(), phoneF.getText(), addrF.getText(), dob, emergF.getText(), allergies, (PatientStatus) statusBox.getSelectedItem());
                        ctx.logAudit("PATIENT_UPDATED", "Updated patient " + p.getId());
                        return p;
                    }
                });
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, existing == null ? "Patient registered successfully!" : "Patient updated!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Validation / Save Error", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);

        d.add(UiComponents.modernScroll(form), BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void deactivateSelected() {
        Patient p = selectedPatient();
        if (p == null) return;
        if (!UiComponents.confirmAction(this, "Deactivate Patient", "Mark " + p.getFullName() + " (" + p.getId() + ") as INACTIVE?")) return;
        try {
            ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.UPDATE_PATIENT, s -> {
                ctx.patientService.deactivatePatient(p.getId());
                ctx.logAudit("PATIENT_DEACTIVATED", "Deactivated patient " + p.getId());
                return null;
            });
            refreshData();
            UiComponents.toastSuccess(this, "Patient deactivated.");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Operation Failed", ex.getMessage());
        }
    }

    private void viewSelectedHistory() {
        Patient p = selectedPatient();
        if (p == null) return;
        PatientProfileSummary sum = ctx.patientService.getPatientHistorySummary(p.getId());

        JDialog d = UiComponents.createDialog(this, "Patient Profile — " + p.getFullName() + " (" + p.getId() + ")", 680, 560);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(18, 22, 18, 22));

        // Top summary card
        RoundedCard head = new RoundedCard(new BorderLayout(12, 6));
        head.accentTop(UiTheme.statusColor(p.getStatus().name()));
        JPanel info = new JPanel(new GridLayout(3, 2, 12, 6));
        info.setOpaque(false);
        info.add(kv("Patient ID", p.getId()));
        info.add(kv("Age / DOB", p.getAge() + " yrs  (" + p.getDateOfBirth() + ")"));
        info.add(kv("Phone", p.getPhone()));
        info.add(kv("Emergency", p.getEmergencyContact()));
        info.add(kv("Address", p.getAddress()));
        info.add(kv("Allergies", p.getAllergies().isEmpty() ? "None" : String.join(", ", p.getAllergies())));
        head.add(info, BorderLayout.CENTER);
        head.add(new StatusPill(UiTheme.prettyEnum(p.getStatus().name()), UiTheme.statusColor(p.getStatus().name())), BorderLayout.EAST);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        content.add(head);
        content.add(Box.createVerticalStrut(12));
        content.add(historyCard("Medical History", sum.getMedicalHistorySummaries(), UiTheme.primary()));
        content.add(Box.createVerticalStrut(10));
        content.add(historyCard("Appointments", sum.getAppointmentSummaries(), UiTheme.sky()));
        content.add(Box.createVerticalStrut(10));
        content.add(historyCard("Invoices", sum.getInvoiceSummaries(), UiTheme.violet()));

        d.add(UiComponents.modernScroll(content), BorderLayout.CENTER);
        d.setVisible(true);
    }

    private JPanel kv(String k, String v) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JLabel kl = new JLabel(k + ":");
        kl.setFont(UiTheme.smallBold());
        kl.setForeground(UiTheme.textMuted());
        JLabel vl = new JLabel(v);
        vl.setFont(UiTheme.smallBold());
        vl.setForeground(UiTheme.textPrimary());
        p.add(kl);
        p.add(vl);
        return p;
    }

    private RoundedCard historyCard(String title, List<String> lines, Color accent) {
        RoundedCard c = new RoundedCard(new BorderLayout(0, 8));
        c.accentTop(accent);
        JLabel t = new JLabel(title + " (" + lines.size() + ")");
        t.setFont(UiTheme.h3());
        t.setForeground(UiTheme.textPrimary());
        c.add(t, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        if (lines.isEmpty()) {
            JLabel none = new JLabel("No records found.");
            none.setFont(UiTheme.small());
            none.setForeground(UiTheme.textMuted());
            list.add(none);
        } else {
            for (String s : lines) {
                JLabel lbl = new JLabel("•  " + s);
                lbl.setFont(UiTheme.small());
                lbl.setForeground(UiTheme.textPrimary());
                lbl.setBorder(new EmptyBorder(3, 2, 3, 2));
                list.add(lbl);
            }
        }
        c.add(list, BorderLayout.CENTER);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        return c;
    }
}
