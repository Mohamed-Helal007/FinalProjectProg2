package com.hospital.ui;

import com.hospital.patient.Patient;
import com.hospital.scheduling.*;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * CareFlow Appointments workspace featuring:
 * - Visual Doctor Schedule Grid (Calendar view inspired by PDF p. 4)
 * - List View with status filtering
 * - Book Appointment dialog using real AppointmentService.getAvailableSlots()
 * - Reschedule, Check-In to Queue (QueueService.checkIn), and Cancel actions
 */
public final class AppointmentsPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final CardLayout viewLayout = new CardLayout();
    private final JPanel viewCards = new JPanel(viewLayout);
    private final JPanel scheduleGridHost = new JPanel(new BorderLayout());
    private final DefaultTableModel listModel;
    private final JTable listTable;

    private final ModernTextField dateField = new ModernTextField("YYYY-MM-DD");
    private final JComboBox<String> statusFilter = UiComponents.styledCombo(new JComboBox<>(
            new String[]{"All Status", "BOOKED", "CHECKED_IN", "IN_PROGRESS", "COMPLETED", "CANCELLED", "NO_SHOW"}));
    private boolean gridMode = true;

    public AppointmentsPanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        dateField.setText(LocalDate.now(ctx.clock).toString());
        dateField.setPreferredSize(new Dimension(125, 36));
        statusFilter.setPreferredSize(new Dimension(135, 36));

        // Top toolbar
        RoundedCard toolbar = new RoundedCard(new BorderLayout(10, 0));
        toolbar.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        ModernButton prevDay = new ModernButton("<", BtnStyle.SECONDARY);
        prevDay.setPreferredSize(new Dimension(42, 36));
        ModernButton nextDay = new ModernButton(">", BtnStyle.SECONDARY);
        nextDay.setPreferredSize(new Dimension(42, 36));
        ModernButton todayBtn = new ModernButton("Today", BtnStyle.SECONDARY);
        prevDay.addActionListener(e -> shiftDate(-1));
        nextDay.addActionListener(e -> shiftDate(1));
        todayBtn.addActionListener(e -> { dateField.setText(LocalDate.now(ctx.clock).toString()); refreshData(); });
        dateField.addActionListener(e -> refreshData());
        statusFilter.addActionListener(e -> refreshData());

        left.add(prevDay);
        left.add(dateField);
        left.add(nextDay);
        left.add(todayBtn);
        left.add(statusFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        ModernButton gridBtn = new ModernButton("Schedule Grid", BtnStyle.PRIMARY);
        ModernButton listBtn = new ModernButton("List View", BtnStyle.SECONDARY);
        ModernButton bookBtn = new ModernButton("Book Appointment", Icons.Name.PLUS, BtnStyle.BLUE);
        gridBtn.addActionListener(e -> { gridMode = true; viewLayout.show(viewCards, "grid"); refreshData(); });
        listBtn.addActionListener(e -> { gridMode = false; viewLayout.show(viewCards, "list"); refreshData(); });
        bookBtn.addActionListener(e -> openBookDialog());
        right.add(gridBtn);
        right.add(listBtn);
        right.add(bookBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        // Grid View
        RoundedCard gridCard = new RoundedCard(new BorderLayout(0, 10));
        gridCard.add(UiComponents.sectionHeader("Doctor Schedule", "Click any appointment slot to Check-In, Reschedule, or Cancel", null), BorderLayout.NORTH);
        gridCard.add(UiComponents.modernScroll(scheduleGridHost), BorderLayout.CENTER);

        // List View
        RoundedCard listCard = new RoundedCard(new BorderLayout(0, 10));
        listModel = new DefaultTableModel(new String[]{"ID", "Date & Time", "Patient", "Doctor", "Department", "Duration", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        listTable = UiComponents.createModernTable(listModel, 6);
        JPanel listActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        listActions.setOpaque(false);
        ModernButton checkInBtn = new ModernButton("Check-In", Icons.Name.CHECK, BtnStyle.SUCCESS);
        ModernButton reschBtn = new ModernButton("Reschedule", Icons.Name.CLOCK, BtnStyle.WARNING);
        ModernButton cancelBtn = new ModernButton("Cancel", Icons.Name.CLOSE, BtnStyle.DANGER);
        checkInBtn.addActionListener(e -> { Appointment a = selectedListAppt(); if (a != null) doCheckIn(a); });
        reschBtn.addActionListener(e -> { Appointment a = selectedListAppt(); if (a != null) openRescheduleDialog(a); });
        cancelBtn.addActionListener(e -> { Appointment a = selectedListAppt(); if (a != null) doCancel(a); });
        listActions.add(checkInBtn);
        listActions.add(reschBtn);
        listActions.add(cancelBtn);
        listCard.add(UiComponents.sectionHeader("All Appointments", "Enforces Appointment State Pattern transitions", listActions), BorderLayout.NORTH);
        listCard.add(UiComponents.modernScroll(listTable), BorderLayout.CENTER);

        viewCards.setOpaque(false);
        viewCards.add(gridCard, "grid");
        viewCards.add(listCard, "list");

        add(toolbar, BorderLayout.NORTH);
        add(viewCards, BorderLayout.CENTER);
        refreshData();
    }

    private void shiftDate(int delta) {
        try {
            LocalDate d = LocalDate.parse(dateField.getText().trim()).plusDays(delta);
            dateField.setText(d.toString());
            refreshData();
        } catch (Exception ex) {
            dateField.setText(LocalDate.now(ctx.clock).toString());
        }
    }

    private LocalDate parseSelectedDate() {
        try { return LocalDate.parse(dateField.getText().trim()); }
        catch (Exception e) { return LocalDate.now(ctx.clock); }
    }

    @Override
    public void refreshData() {
        LocalDate date = parseSelectedDate();
        String stFilter = String.valueOf(statusFilter.getSelectedItem());
        List<Appointment> all = ctx.appointmentRepo.findAll();

        // Populate List View
        listModel.setRowCount(0);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm");
        all.stream()
                .filter(a -> "All Status".equals(stFilter) || a.getStatus().name().equals(stFilter))
                .sorted(Comparator.comparing(Appointment::getDateTime).reversed())
                .forEach(a -> listModel.addRow(new Object[]{
                        a.getId(), a.getDateTime().format(fmt), ctx.getPatientName(a.getPatientId()),
                        ctx.getDoctorName(a.getDoctorId()), ctx.getDepartmentName(a.getDepartmentId()),
                        a.getDurationMinutes() + " min", a.getStatus().name()
                }));

        // Build Visual Schedule Grid (Doctors as columns, Hours 08:00..20:00 as rows)
        List<Doctor> docs = ctx.doctorRepo.findAll().stream().filter(Doctor::isActive).toList();
        JPanel grid = new JPanel(new GridLayout(14, docs.size() + 1, 8, 6));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(4, 4, 8, 4));

        // Header row
        JLabel timeHdr = new JLabel("Time", SwingConstants.CENTER);
        timeHdr.setFont(UiTheme.smallBold());
        timeHdr.setForeground(UiTheme.textMuted());
        grid.add(timeHdr);
        for (Doctor doc : docs) {
            JPanel dh = new JPanel();
            dh.setOpaque(false);
            dh.setLayout(new BoxLayout(dh, BoxLayout.Y_AXIS));
            JLabel dn = new JLabel(doc.getFullName(), SwingConstants.CENTER);
            dn.setFont(UiTheme.smallBold());
            dn.setForeground(UiTheme.textPrimary());
            dn.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel sp = new JLabel(ctx.getDepartmentName(doc.getDepartmentId()), SwingConstants.CENTER);
            sp.setFont(UiTheme.micro());
            sp.setForeground(UiTheme.textMuted());
            sp.setAlignmentX(Component.CENTER_ALIGNMENT);
            dh.add(dn);
            dh.add(sp);
            grid.add(dh);
        }

        // Hour slots 08:00 to 20:00
        for (int hour = 8; hour <= 20; hour++) {
            final int h = hour;
            JLabel hl = new JLabel(String.format("%02d:00", h), SwingConstants.CENTER);
            hl.setFont(UiTheme.small());
            hl.setForeground(UiTheme.textMuted());
            hl.setPreferredSize(new Dimension(60, 48));
            grid.add(hl);

            for (Doctor doc : docs) {
                Appointment match = all.stream()
                        .filter(a -> a.getDoctorId().equals(doc.getId())
                                && a.getDateTime().toLocalDate().equals(date)
                                && a.getDateTime().getHour() == h
                                && ("All Status".equals(stFilter) || a.getStatus().name().equals(stFilter)))
                        .findFirst().orElse(null);

                if (match != null) {
                    grid.add(buildSlotCard(match));
                } else {
                    JPanel empty = new JPanel() {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            UiTheme.enableQuality(g2);
                            g2.setColor(UiTheme.surfaceAlt());
                            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                            g2.setColor(UiTheme.borderSoft());
                            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 8, 8));
                            g2.dispose();
                        }
                    };
                    empty.setOpaque(false);
                    empty.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    empty.setToolTipText("Click to book " + doc.getFullName() + " at " + String.format("%02d:00", h));
                    empty.addMouseListener(new java.awt.event.MouseAdapter() {
                        @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                            openBookDialogPreset(doc, date.atTime(h, 0));
                        }
                    });
                    grid.add(empty);
                }
            }
        }

        scheduleGridHost.removeAll();
        scheduleGridHost.setOpaque(false);
        scheduleGridHost.add(grid, BorderLayout.CENTER);
        scheduleGridHost.revalidate();
        scheduleGridHost.repaint();
    }

    private JPanel buildSlotCard(Appointment a) {
        Color c = UiTheme.statusColor(a.getStatus().name());
        JPanel card = new JPanel(new BorderLayout(0, 2)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(UiTheme.alpha(c, UiTheme.isDark() ? 55 : 30));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.setColor(c);
                g2.fill(new RoundRectangle2D.Float(0, 0, 4, getHeight(), 4, 4));
                g2.setColor(UiTheme.alpha(c, 120));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 8, 8));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(6, 10, 6, 8));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel pName = new JLabel(ctx.getPatientName(a.getPatientId()));
        pName.setFont(UiTheme.smallBold());
        pName.setForeground(UiTheme.textPrimary());
        JLabel st = new JLabel(a.getDateTime().toLocalTime() + " • " + UiTheme.prettyEnum(a.getStatus().name()));
        st.setFont(UiTheme.micro());
        st.setForeground(UiTheme.isDark() ? UiTheme.blend(c, Color.WHITE, 0.35) : UiTheme.blend(c, Color.BLACK, 0.25));
        card.add(pName, BorderLayout.NORTH);
        card.add(st, BorderLayout.SOUTH);

        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                showAppointmentActionsPopup(card, a);
            }
        });
        return card;
    }

    private void showAppointmentActionsPopup(Component anchor, Appointment a) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(UiTheme.surface());
        JMenuItem info = new JMenuItem(a.getId() + " — " + ctx.getPatientName(a.getPatientId()) + " [" + a.getStatus() + "]");
        info.setEnabled(false);
        menu.add(info);
        menu.addSeparator();

        JMenuItem checkIn = new JMenuItem("Check-In to Queue");
        checkIn.addActionListener(e -> doCheckIn(a));
        JMenuItem resch = new JMenuItem("Reschedule");
        resch.addActionListener(e -> openRescheduleDialog(a));
        JMenuItem cancel = new JMenuItem("Cancel Appointment");
        cancel.setForeground(UiTheme.rose());
        cancel.addActionListener(e -> doCancel(a));
        menu.add(checkIn);
        menu.add(resch);
        menu.add(cancel);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private Appointment selectedListAppt() {
        int r = listTable.getSelectedRow();
        if (r < 0) {
            UiComponents.toastWarn(this, "Select an appointment row first.");
            return null;
        }
        return ctx.appointmentService.getAppointment(String.valueOf(listModel.getValueAt(r, 0)));
    }

    private void openBookDialog() { openBookDialogPreset(null, null); }

    private void openBookDialogPreset(Doctor presetDoc, LocalDateTime presetTime) {
        if (!ctx.hasPermission(Permission.BOOK_APPOINTMENT)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: BOOK_APPOINTMENT");
            return;
        }
        JDialog d = UiComponents.createDialog(this, "Book Appointment", 460, 420);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(20, 24, 16, 24));

        List<Patient> patients = ctx.patientDirectoryService.findAllActive();
        List<Doctor> doctors = ctx.doctorRepo.findAll().stream().filter(Doctor::isActive).toList();

        JComboBox<String> patientBox = UiComponents.styledCombo(new JComboBox<>());
        for (Patient p : patients) patientBox.addItem(p.getId() + " — " + p.getFullName());

        JComboBox<String> docBox = UiComponents.styledCombo(new JComboBox<>());
        for (Doctor doc : doctors) docBox.addItem(doc.getId() + " — " + doc.getFullName());
        if (presetDoc != null) docBox.setSelectedItem(presetDoc.getId() + " — " + presetDoc.getFullName());

        ModernTextField dateIn = new ModernTextField("YYYY-MM-DD");
        dateIn.setText(presetTime != null ? presetTime.toLocalDate().toString() : parseSelectedDate().toString());
        ModernTextField timeIn = new ModernTextField("HH:mm");
        timeIn.setText(presetTime != null ? presetTime.toLocalTime().toString() : "11:00");

        JComboBox<String> slotPicker = UiComponents.styledCombo(new JComboBox<>());
        ModernButton loadSlots = new ModernButton("Load Available Slots", BtnStyle.SECONDARY);
        loadSlots.addActionListener(e -> {
            slotPicker.removeAllItems();
            try {
                String docId = String.valueOf(docBox.getSelectedItem()).split(" — ")[0];
                LocalDate dt = LocalDate.parse(dateIn.getText().trim());
                List<LocalDateTime> slots = ctx.appointmentService.getAvailableSlots(docId, dt);
                for (LocalDateTime s : slots) slotPicker.addItem(s.toLocalTime().toString());
                if (slots.isEmpty()) slotPicker.addItem("No slots available");
            } catch (Exception ex) {
                UiComponents.toastError(d, ex.getMessage());
            }
        });
        slotPicker.addActionListener(e -> {
            Object sel = slotPicker.getSelectedItem();
            if (sel != null && sel.toString().contains(":")) timeIn.setText(sel.toString());
        });

        form.add(UiComponents.formRow("Patient *", patientBox));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Doctor *", docBox));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Date * (YYYY-MM-DD)", dateIn));
        form.add(Box.createVerticalStrut(10));
        JPanel slotRow = new JPanel(new BorderLayout(8, 0));
        slotRow.setOpaque(false);
        slotRow.add(slotPicker, BorderLayout.CENTER);
        slotRow.add(loadSlots, BorderLayout.EAST);
        form.add(UiComponents.formRow("Available Slots Helper", slotRow));
        form.add(Box.createVerticalStrut(10));
        form.add(UiComponents.formRow("Selected Time * (HH:mm)", timeIn));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        btns.setBackground(UiTheme.surface());
        ModernButton cancel = new ModernButton("Cancel", BtnStyle.SECONDARY);
        ModernButton confirm = new ModernButton("Confirm Booking", Icons.Name.CHECK, BtnStyle.PRIMARY);
        cancel.addActionListener(e -> d.dispose());
        confirm.addActionListener(e -> {
            try {
                String pid = String.valueOf(patientBox.getSelectedItem()).split(" — ")[0];
                String did = String.valueOf(docBox.getSelectedItem()).split(" — ")[0];
                LocalDateTime dt = LocalDateTime.of(LocalDate.parse(dateIn.getText().trim()), LocalTime.parse(timeIn.getText().trim()));
                Appointment created = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.BOOK_APPOINTMENT,
                        s -> ctx.appointmentService.bookAppointment(pid, did, dt));
                ctx.logAudit("APPOINTMENT_BOOKED", "Booked " + created.getId() + " for " + pid + " with " + did);
                d.dispose();
                refreshData();
                UiComponents.toastSuccess(this, "Appointment " + created.getId() + " booked!");
            } catch (Exception ex) {
                UiComponents.showErrorDialog(d, "Booking Rejected", ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(confirm);

        d.add(form, BorderLayout.CENTER);
        d.add(btns, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void openRescheduleDialog(Appointment a) {
        if (!ctx.hasPermission(Permission.RESCHEDULE_APPOINTMENT)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: RESCHEDULE_APPOINTMENT");
            return;
        }
        String input = JOptionPane.showInputDialog(this, "Enter new date/time (YYYY-MM-DDTHH:mm):", a.getDateTime().plusDays(1).toString().substring(0, 16));
        if (input == null || input.isBlank()) return;
        try {
            LocalDateTime newDt = LocalDateTime.parse(input.trim());
            ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.RESCHEDULE_APPOINTMENT, s -> {
                ctx.appointmentService.reschedule(a.getId(), newDt);
                ctx.logAudit("APPOINTMENT_RESCHEDULED", "Rescheduled " + a.getId() + " to " + newDt);
                return null;
            });
            refreshData();
            UiComponents.toastSuccess(this, "Appointment rescheduled!");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Cannot Reschedule", ex.getMessage());
        }
    }

    private void doCheckIn(Appointment a) {
        if (!ctx.hasPermission(Permission.CHECK_IN_PATIENT)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: CHECK_IN_PATIENT");
            return;
        }
        QueuePriority prio = (QueuePriority) JOptionPane.showInputDialog(this,
                "Select triage priority for " + ctx.getPatientName(a.getPatientId()) + ":",
                "Patient Check-In", JOptionPane.QUESTION_MESSAGE, null, QueuePriority.values(), QueuePriority.NORMAL);
        if (prio == null) return;
        try {
            QueueEntry entry = ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.CHECK_IN_PATIENT,
                    s -> ctx.queueService.checkIn(a.getPatientId(), a.getId(), prio));
            refreshData();
            UiComponents.toastSuccess(this, "Checked in! Token: " + entry.getTokenId() + " [" + prio + "]");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Check-In Failed", ex.getMessage());
        }
    }

    private void doCancel(Appointment a) {
        if (!ctx.hasPermission(Permission.CANCEL_APPOINTMENT)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role lacks permission: CANCEL_APPOINTMENT");
            return;
        }
        if (!UiComponents.confirmAction(this, "Cancel Appointment", "Cancel appointment " + a.getId() + " for " + ctx.getPatientName(a.getPatientId()) + "?")) return;
        try {
            ctx.authProxy.executeWithAuth(ctx.getCurrentSession(), Permission.CANCEL_APPOINTMENT, s -> {
                ctx.appointmentService.cancel(a.getId());
                ctx.logAudit("APPOINTMENT_CANCELLED", "Cancelled appointment " + a.getId());
                return null;
            });
            refreshData();
            UiComponents.toastSuccess(this, "Appointment cancelled.");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Invalid Transition", ex.getMessage());
        }
    }
}
