package com.hospital.ui;

import com.hospital.scheduling.*;
import com.hospital.security.Permission;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Live Patient Queue & Triage Board powered by QueueService + Strategy Pattern switcher.
 */
public final class QueuePanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final KpiCard kpiWaiting;
    private final KpiCard kpiCalled;
    private final KpiCard kpiInConsult;
    private final KpiCard kpiAvgWait;

    private final JComboBox<String> doctorFilter = UiComponents.styledCombo(new JComboBox<>());
    private final JComboBox<String> strategyBox = UiComponents.styledCombo(
            new JComboBox<>(new String[]{"Urgency Triage", "FIFO", "Appointment Slot"}));

    private final DefaultTableModel model;
    private final JTable table;
    private final JPanel laneWaiting = laneContainer();
    private final JPanel laneCalled = laneContainer();
    private final JPanel laneConsult = laneContainer();
    private final CardLayout viewLayout = new CardLayout();
    private final JPanel viewCards = new JPanel(viewLayout);

    public QueuePanel(AppContext ctx) {
        this.ctx = ctx;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        // 1. Metric Strip (matches PDF p. 5)
        JPanel metrics = new JPanel(new GridLayout(1, 4, 16, 0));
        metrics.setOpaque(false);
        kpiWaiting = new KpiCard("Waiting", "0", "In triage queue", new Color(0xF59E0B), Icons.Name.CLOCK);
        kpiCalled = new KpiCard("Called", "0", "Proceeding to room", new Color(0x0284C7), Icons.Name.BELL);
        kpiInConsult = new KpiCard("In Consultation", "0", "Active visits", new Color(0x0D9488), Icons.Name.CONSULTATIONS);
        kpiAvgWait = new KpiCard("Avg. Wait", "0 min", "Strategy: Urgency Triage", new Color(0x6366F1), Icons.Name.ACTIVITY);
        kpiWaiting.accentTop(new Color(0xF59E0B));
        kpiCalled.accentTop(new Color(0x0284C7));
        kpiInConsult.accentTop(new Color(0x0D9488));
        kpiAvgWait.accentTop(new Color(0x6366F1));
        metrics.add(kpiWaiting);
        metrics.add(kpiCalled);
        metrics.add(kpiInConsult);
        metrics.add(kpiAvgWait);

        // 2. Controls Bar
        RoundedCard bar = new RoundedCard(new BorderLayout(10, 0));
        bar.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(UiComponents.formLabel("Doctor:"));
        left.add(doctorFilter);
        left.add(Box.createHorizontalStrut(6));
        left.add(UiComponents.formLabel("Strategy:"));
        left.add(strategyBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        ModernButton tableViewBtn = new ModernButton("Table", BtnStyle.SECONDARY);
        ModernButton boardViewBtn = new ModernButton("Board", BtnStyle.SECONDARY);
        ModernButton callNextBtn = new ModernButton("Call Next Patient", Icons.Name.ARROW_RIGHT, BtnStyle.PRIMARY);
        tableViewBtn.addActionListener(e -> viewLayout.show(viewCards, "table"));
        boardViewBtn.addActionListener(e -> viewLayout.show(viewCards, "board"));
        callNextBtn.addActionListener(e -> callNextPatient());
        right.add(tableViewBtn);
        right.add(boardViewBtn);
        right.add(callNextBtn);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        // 3. Table View
        RoundedCard tableCard = new RoundedCard(new BorderLayout(0, 10));
        model = new DefaultTableModel(new String[]{"Token", "Patient", "Doctor", "Priority", "Wait", "Misses", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = UiComponents.createModernTable(model, 3, 6);

        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rowActions.setOpaque(false);
        ModernButton startBtn = new ModernButton("Start Consultation", Icons.Name.CHECK, BtnStyle.BLUE);
        ModernButton noRespBtn = new ModernButton("No Response", Icons.Name.ALERT, BtnStyle.WARNING);
        ModernButton completeBtn = new ModernButton("Complete", Icons.Name.CHECK, BtnStyle.SUCCESS);
        startBtn.addActionListener(e -> withSelectedToken(this::startConsultation));
        noRespBtn.addActionListener(e -> withSelectedToken(this::markNoResponse));
        completeBtn.addActionListener(e -> withSelectedToken(this::completeConsultation));
        rowActions.add(startBtn);
        rowActions.add(noRespBtn);
        rowActions.add(completeBtn);

        tableCard.add(UiComponents.sectionHeader("Live Patient Queue", "Sorted dynamically using active QueuePriorityStrategy", rowActions), BorderLayout.NORTH);
        tableCard.add(UiComponents.modernScroll(table), BorderLayout.CENTER);

        // 4. 3-Lane Kanban Board View
        JPanel board = new JPanel(new GridLayout(1, 3, 14, 0));
        board.setOpaque(false);
        board.add(buildLane("WAITING", new Color(0xF59E0B), laneWaiting));
        board.add(buildLane("CALLED", new Color(0x0284C7), laneCalled));
        board.add(buildLane("IN CONSULTATION", new Color(0x0D9488), laneConsult));

        viewCards.setOpaque(false);
        viewCards.add(tableCard, "table");
        viewCards.add(board, "board");

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(metrics, BorderLayout.NORTH);
        top.add(bar, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(viewCards, BorderLayout.CENTER);

        populateDoctors();
        doctorFilter.addActionListener(e -> refreshData());
        strategyBox.addActionListener(e -> {
            String sel = String.valueOf(strategyBox.getSelectedItem());
            ctx.setQueueStrategy(sel);
            refreshData();
            UiComponents.toastInfo(this, "Queue strategy switched to: " + sel);
        });

        refreshData();
    }

    private JPanel laneContainer() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private RoundedCard buildLane(String title, Color accent, JPanel body) {
        RoundedCard c = new RoundedCard(new BorderLayout(0, 10));
        c.accentTop(accent);
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.smallBold());
        t.setForeground(accent);
        c.add(t, BorderLayout.NORTH);
        c.add(UiComponents.modernScroll(body), BorderLayout.CENTER);
        return c;
    }

    private void populateDoctors() {
        doctorFilter.removeAllItems();
        doctorFilter.addItem("ALL — All Doctors");
        for (Doctor d : ctx.doctorRepo.findAll()) {
            if (d.isActive()) doctorFilter.addItem(d.getId() + " — " + d.getFullName());
        }
    }

    private String selectedDoctorId() {
        Object sel = doctorFilter.getSelectedItem();
        if (sel == null) return null;
        String s = sel.toString();
        if (s.startsWith("ALL")) return null;
        return s.split(" — ")[0];
    }

    @Override
    public void refreshData() {
        QueueMetrics m = ctx.queueService.getQueueMetrics();
        kpiWaiting.update(String.valueOf(m.waiting()), "In waiting queue");
        kpiCalled.update(String.valueOf(m.called()), "Ready for room");
        kpiInConsult.update(String.valueOf(m.inConsultation()), "Being examined");
        kpiAvgWait.update(String.format("%.0f min", Math.max(0, m.averageWaitMinutes())), "Strategy: " + ctx.getCurrentStrategyName());

        LocalDate today = LocalDate.now(ctx.clock);
        LocalDateTime now = LocalDateTime.now(ctx.clock);
        String docId = selectedDoctorId();

        List<QueueEntry> allToday = new ArrayList<>();
        if (docId != null) {
            allToday.addAll(ctx.queueService.getWaitingList(docId));
            ctx.queueRepo.findAll().stream()
                    .filter(e -> e.getDoctorId().equals(docId)
                            && e.getCheckInTime() != null && e.getCheckInTime().toLocalDate().equals(today)
                            && e.getStatus() != QueueStatus.WAITING)
                    .forEach(allToday::add);
        } else {
            ctx.queueRepo.findAll().stream()
                    .filter(e -> e.getCheckInTime() != null && e.getCheckInTime().toLocalDate().equals(today))
                    .forEach(allToday::add);
        }

        model.setRowCount(0);
        laneWaiting.removeAll();
        laneCalled.removeAll();
        laneConsult.removeAll();

        for (QueueEntry e : allToday) {
            long waitMin = e.getCheckInTime() != null ? Math.max(0, Duration.between(e.getCheckInTime(), now).toMinutes()) : 0;
            model.addRow(new Object[]{
                    e.getTokenId(),
                    ctx.getPatientName(e.getPatientId()),
                    ctx.getDoctorName(e.getDoctorId()),
                    e.getPriority().name(),
                    waitMin + " min",
                    e.getNoResponseCount() + " / 2",
                    e.getStatus().name()
            });

            JPanel card = buildQueueCard(e, waitMin);
            if (e.getStatus() == QueueStatus.WAITING) {
                laneWaiting.add(card);
                laneWaiting.add(Box.createVerticalStrut(8));
            } else if (e.getStatus() == QueueStatus.CALLED) {
                laneCalled.add(card);
                laneCalled.add(Box.createVerticalStrut(8));
            } else if (e.getStatus() == QueueStatus.IN_CONSULTATION) {
                laneConsult.add(card);
                laneConsult.add(Box.createVerticalStrut(8));
            }
        }
        if (laneWaiting.getComponentCount() == 0) laneWaiting.add(UiComponents.emptyState("Empty", "No waiting tokens", Icons.Name.CLOCK));
        if (laneCalled.getComponentCount() == 0) laneCalled.add(UiComponents.emptyState("Empty", "Call next patient", Icons.Name.BELL));
        if (laneConsult.getComponentCount() == 0) laneConsult.add(UiComponents.emptyState("Empty", "No active visits", Icons.Name.CONSULTATIONS));

        revalidate();
        repaint();
    }

    private JPanel buildQueueCard(QueueEntry e, long waitMin) {
        RoundedCard c = new RoundedCard(new BorderLayout(0, 6)).radius(12);
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));
        c.accentTop(UiTheme.statusColor(e.getPriority().name()));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel tok = new JLabel(e.getTokenId() + "  •  " + ctx.getPatientName(e.getPatientId()));
        tok.setFont(UiTheme.smallBold());
        tok.setForeground(UiTheme.textPrimary());
        top.add(tok, BorderLayout.CENTER);
        top.add(new StatusPill(e.getPriority().name(), UiTheme.statusColor(e.getPriority().name())), BorderLayout.EAST);

        JLabel meta = new JLabel(ctx.getDoctorName(e.getDoctorId()) + "  •  Wait " + waitMin + " min");
        meta.setFont(UiTheme.small());
        meta.setForeground(UiTheme.textMuted());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btns.setOpaque(false);
        if (e.getStatus() == QueueStatus.CALLED) {
            ModernButton s = new ModernButton("Start", BtnStyle.BLUE);
            s.setBorder(new EmptyBorder(4, 10, 4, 10));
            s.addActionListener(ev -> startConsultation(e.getTokenId()));
            ModernButton nr = new ModernButton("No Resp.", BtnStyle.WARNING);
            nr.setBorder(new EmptyBorder(4, 10, 4, 10));
            nr.addActionListener(ev -> markNoResponse(e.getTokenId()));
            btns.add(s);
            btns.add(nr);
        } else if (e.getStatus() == QueueStatus.IN_CONSULTATION) {
            ModernButton comp = new ModernButton("Complete", BtnStyle.SUCCESS);
            comp.setBorder(new EmptyBorder(4, 10, 4, 10));
            comp.addActionListener(ev -> completeConsultation(e.getTokenId()));
            btns.add(comp);
        }

        c.add(top, BorderLayout.NORTH);
        c.add(meta, BorderLayout.CENTER);
        c.add(btns, BorderLayout.SOUTH);
        return c;
    }

    private void withSelectedToken(java.util.function.Consumer<String> action) {
        int r = table.getSelectedRow();
        if (r < 0) {
            UiComponents.toastWarn(this, "Select a queue entry first.");
            return;
        }
        action.accept(String.valueOf(model.getValueAt(r, 0)));
    }

    private void callNextPatient() {
        if (!ctx.hasPermission(Permission.CALL_NEXT_PATIENT) && !ctx.hasPermission(Permission.MANAGE_QUEUE)) {
            UiComponents.showErrorDialog(this, "Access Denied", "Your role cannot call queue patients.");
            return;
        }
        String docId = selectedDoctorId();
        if (docId == null) {
            List<Doctor> docs = ctx.doctorRepo.findAll().stream().filter(Doctor::isActive).toList();
            String[] choices = docs.stream().map(d -> d.getId() + " — " + d.getFullName()).toArray(String[]::new);
            String picked = (String) JOptionPane.showInputDialog(this, "Choose doctor to call next patient:", "Call Next Patient",
                    JOptionPane.QUESTION_MESSAGE, null, choices, choices.length > 0 ? choices[0] : null);
            if (picked == null) return;
            docId = picked.split(" — ")[0];
        }
        try {
            Optional<QueueEntry> next = ctx.queueService.callNextPatient(docId);
            if (next.isPresent()) {
                UiComponents.toastSuccess(this, "Called token " + next.get().getTokenId() + " — " + ctx.getPatientName(next.get().getPatientId()));
            } else {
                UiComponents.toastInfo(this, "No waiting patients for this doctor.");
            }
            refreshData();
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Queue Conflict", ex.getMessage());
        }
    }

    private void startConsultation(String tokenId) {
        try {
            ctx.queueService.startConsultation(tokenId);
            ctx.logAudit("CONSULTATION_STARTED", "Started consultation for token " + tokenId);
            refreshData();
            UiComponents.toastSuccess(this, "Consultation started for " + tokenId);
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Invalid Transition", ex.getMessage());
        }
    }

    private void markNoResponse(String tokenId) {
        try {
            ctx.queueService.markNoResponse(tokenId);
            ctx.logAudit("NO_RESPONSE", "Marked no-response for token " + tokenId);
            refreshData();
            UiComponents.toastWarn(this, "No-response recorded for " + tokenId);
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Invalid Transition", ex.getMessage());
        }
    }

    private void completeConsultation(String tokenId) {
        if (!UiComponents.confirmAction(this, "Complete Visit", "Mark token " + tokenId + " as COMPLETED?")) return;
        try {
            ctx.queueService.completeConsultation(tokenId);
            ctx.logAudit("CONSULTATION_COMPLETED", "Completed queue token " + tokenId);
            refreshData();
            UiComponents.toastSuccess(this, "Consultation completed!");
        } catch (Exception ex) {
            UiComponents.showErrorDialog(this, "Invalid Transition", ex.getMessage());
        }
    }
}
