package com.hospital.ui;

import com.hospital.billing.Invoice;
import com.hospital.reporting.ActivityLogEntry;
import com.hospital.reporting.DashboardMetrics;
import com.hospital.scheduling.Appointment;
import com.hospital.scheduling.AppointmentStatus;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * CareFlow Dashboard matching the project overview spec:
 * 4 KPI cards, Weekly Appointments Bar Chart, Recent Activity timeline,
 * Today's Schedule table, Revenue Trend chart & Low-Stock Alerts.
 */
public final class DashboardPanel extends JPanel implements Refreshable {

    private final AppContext ctx;
    private final Consumer<String> navigate;

    private final KpiCard kpiPatients;
    private final KpiCard kpiAppointments;
    private final KpiCard kpiQueue;
    private final KpiCard kpiRevenue;

    private final Charts.WeeklyBarChart weeklyChart = new Charts.WeeklyBarChart();
    private final Charts.AreaChart revenueChart = new Charts.AreaChart();
    private final JPanel activityList = new JPanel();
    private final JPanel lowStockPanel = new JPanel();
    private final DefaultTableModel scheduleModel;

    public DashboardPanel(AppContext ctx, Consumer<String> navigate) {
        this.ctx = ctx;
        this.navigate = navigate;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));

        // 1. Top KPI Row (4 CareFlow cards)
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiPatients = new KpiCard("Patients Today", "0", "Total registered: 0", new Color(0x0284C7), Icons.Name.PATIENTS);
        kpiAppointments = new KpiCard("Appointments", "0", "0 cancellations today", new Color(0x0D9488), Icons.Name.APPOINTMENTS);
        kpiQueue = new KpiCard("Waiting Queue", "0", "Avg wait 0 min", new Color(0xF59E0B), Icons.Name.QUEUE);
        kpiRevenue = new KpiCard("Revenue Today", "EGP 0", "Week: EGP 0", new Color(0x8B5CF6), Icons.Name.BILLING);

        kpiPatients.accentTop(new Color(0x0284C7));
        kpiAppointments.accentTop(new Color(0x0D9488));
        kpiQueue.accentTop(new Color(0xF59E0B));
        kpiRevenue.accentTop(new Color(0x8B5CF6));

        kpiRow.add(kpiPatients);
        kpiRow.add(kpiAppointments);
        kpiRow.add(kpiQueue);
        kpiRow.add(kpiRevenue);

        // 2. Main Scrollable Grid
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // Charts + Recent Activity Split
        JPanel midRow = new JPanel(new BorderLayout(16, 0));
        midRow.setOpaque(false);
        midRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        RoundedCard chartCard = new RoundedCard(new BorderLayout(0, 10));
        chartCard.add(UiComponents.sectionHeader("Appointments Overview", "Weekly visits & completed consultations",
                quickJumpBtn("Open Calendar", "appointments")), BorderLayout.NORTH);
        chartCard.add(weeklyChart, BorderLayout.CENTER);

        RoundedCard activityCard = new RoundedCard(new BorderLayout(0, 10));
        activityCard.setPreferredSize(new Dimension(340, 280));
        activityCard.add(UiComponents.sectionHeader("Recent Activity", "Live audit trail", null), BorderLayout.NORTH);
        activityList.setOpaque(false);
        activityList.setLayout(new BoxLayout(activityList, BoxLayout.Y_AXIS));
        JScrollPane actScroll = UiComponents.modernScroll(activityList);
        actScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        activityCard.add(actScroll, BorderLayout.CENTER);

        midRow.add(chartCard, BorderLayout.CENTER);
        midRow.add(activityCard, BorderLayout.EAST);

        // Bottom Row: Today's Schedule + (Revenue Trend + Low-Stock Watchlist)
        JPanel botRow = new JPanel(new BorderLayout(16, 0));
        botRow.setOpaque(false);

        RoundedCard schedCard = new RoundedCard(new BorderLayout(0, 10));
        scheduleModel = new DefaultTableModel(new String[]{"Time", "Doctor", "Patient", "Department", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable schedTable = UiComponents.createModernTable(scheduleModel, 4);
        schedCard.add(UiComponents.sectionHeader("Today's Schedule", "Active & upcoming appointments",
                quickJumpBtn("Manage Queue", "queue")), BorderLayout.NORTH);
        JScrollPane schedScroll = UiComponents.modernScroll(schedTable);
        schedScroll.setPreferredSize(new Dimension(480, 240));
        schedCard.add(schedScroll, BorderLayout.CENTER);

        JPanel rightCol = new JPanel();
        rightCol.setOpaque(false);
        rightCol.setPreferredSize(new Dimension(360, 290));
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));

        RoundedCard revCard = new RoundedCard(new BorderLayout(0, 6));
        revCard.setPreferredSize(new Dimension(360, 195));
        revCard.add(UiComponents.sectionHeader("7-Day Revenue", "Invoiced totals (EGP)",
                quickJumpBtn("Billing", "billing")), BorderLayout.NORTH);
        revenueChart.setPreferredSize(new Dimension(320, 130));
        revCard.add(revenueChart, BorderLayout.CENTER);

        RoundedCard stockCard = new RoundedCard(new BorderLayout(0, 8));
        stockCard.add(UiComponents.sectionHeader("Pharmacy Alerts", "Low & out-of-stock items",
                quickJumpBtn("Restock", "pharmacy")), BorderLayout.NORTH);
        lowStockPanel.setOpaque(false);
        lowStockPanel.setLayout(new BoxLayout(lowStockPanel, BoxLayout.Y_AXIS));
        stockCard.add(lowStockPanel, BorderLayout.CENTER);

        rightCol.add(revCard);
        rightCol.add(Box.createVerticalStrut(14));
        rightCol.add(stockCard);

        botRow.add(schedCard, BorderLayout.CENTER);
        botRow.add(rightCol, BorderLayout.EAST);

        body.add(midRow);
        body.add(Box.createVerticalStrut(16));
        body.add(botRow);

        add(kpiRow, BorderLayout.NORTH);
        add(UiComponents.modernScroll(body), BorderLayout.CENTER);

        refreshData();
    }

    private ModernButton quickJumpBtn(String text, String route) {
        ModernButton b = new ModernButton(text, Icons.Name.ARROW_RIGHT, BtnStyle.GHOST);
        b.setBorder(new EmptyBorder(4, 10, 4, 10));
        b.addActionListener(e -> navigate.accept(route));
        return b;
    }

    @Override
    public void refreshData() {
        DashboardMetrics m = ctx.facade.getDashboardSnapshot();

        kpiPatients.update(
                String.valueOf(m.getPatientsToday()),
                "Total registered: " + ctx.patientRepo.count()
        );
        kpiAppointments.update(
                String.valueOf(m.getAppointmentsToday()),
                m.getCancellationsToday() + " cancelled • " + m.getCompletedConsultationsToday() + " completed"
        );
        kpiQueue.update(
                String.valueOf(m.getWaitingCount()),
                m.getCalledCount() + " called • Avg wait " + String.format("%.0f min", Math.max(0, m.getAverageWaitMinutes()))
        );
        kpiRevenue.update(
                "EGP " + formatMoney(m.getRevenueToday()),
                "7-day total: EGP " + formatMoney(m.getRevenueWeek())
        );

        // Weekly chart (last 7 days up to today + realistic baseline if day has 0)
        LocalDate today = LocalDate.now(ctx.clock);
        List<String> dayLabels = new ArrayList<>();
        List<Double> totalApps = new ArrayList<>();
        List<Double> compApps = new ArrayList<>();
        List<Double> revValues = new ArrayList<>();

        List<Appointment> allAppts = ctx.appointmentRepo.findAll();
        List<Invoice> allInvoices = ctx.invoiceRepo.findAll();

        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            DayOfWeek dow = d.getDayOfWeek();
            dayLabels.add(dow.getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            long tCount = allAppts.stream().filter(a -> a.getDateTime().toLocalDate().equals(d)).count();
            long cCount = allAppts.stream().filter(a -> a.getDateTime().toLocalDate().equals(d)
                    && (a.getStatus() == AppointmentStatus.COMPLETED || a.getStatus() == AppointmentStatus.IN_PROGRESS)).count();
            BigDecimal dayRev = allInvoices.stream()
                    .filter(inv -> inv.getIssuedAt() != null && inv.getIssuedAt().toLocalDate().equals(d))
                    .map(Invoice::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            totalApps.add((double) tCount);
            compApps.add((double) cCount);
            revValues.add(dayRev.doubleValue());
        }
        weeklyChart.setData(dayLabels, totalApps, compApps, "Appointments", "Completed/Active");
        revenueChart.setData(dayLabels, revValues, UiTheme.primary(), "EGP ");

        // Today's schedule table
        scheduleModel.setRowCount(0);
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("HH:mm");
        allAppts.stream()
                .filter(a -> a.getDateTime().toLocalDate().equals(today))
                .sorted(Comparator.comparing(Appointment::getDateTime))
                .forEach(a -> scheduleModel.addRow(new Object[]{
                        a.getDateTime().toLocalTime().format(tf),
                        ctx.getDoctorName(a.getDoctorId()),
                        ctx.getPatientName(a.getPatientId()),
                        ctx.getDepartmentName(a.getDepartmentId()),
                        a.getStatus().name()
                }));

        // Recent Activity timeline
        activityList.removeAll();
        List<ActivityLogEntry> logs = new ArrayList<>(ctx.activityLogRepo.findAll());
        logs.sort(Comparator.comparing(ActivityLogEntry::getOccurredAt, Comparator.nullsLast(Comparator.reverseOrder())));
        DateTimeFormatter ltf = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
        int shown = 0;
        for (ActivityLogEntry log : logs) {
            if (shown++ >= 8) break;
            Color dotColor = UiTheme.statusColor(log.getEventType());
            JPanel item = new JPanel(new BorderLayout(10, 0));
            item.setOpaque(false);
            item.setBorder(new EmptyBorder(6, 2, 6, 4));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

            JLabel dot = new JLabel("●");
            dot.setForeground(dotColor);
            dot.setVerticalAlignment(SwingConstants.TOP);
            dot.setFont(UiTheme.font(Font.BOLD, 12));

            JPanel txt = new JPanel();
            txt.setOpaque(false);
            txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
            String sum = log.getSummary();
            if (sum.length() > 38) sum = sum.substring(0, 36) + "…";
            JLabel sLbl = new JLabel(sum);
            sLbl.setToolTipText(log.getSummary());
            sLbl.setFont(UiTheme.smallBold());
            sLbl.setForeground(UiTheme.textPrimary());
            JLabel tLbl = new JLabel((log.getOccurredAt() != null ? log.getOccurredAt().format(ltf) : "-") + " • " + log.getActorUserId());
            tLbl.setFont(UiTheme.micro());
            tLbl.setForeground(UiTheme.textMuted());
            txt.add(sLbl);
            txt.add(tLbl);

            item.add(dot, BorderLayout.WEST);
            item.add(txt, BorderLayout.CENTER);
            activityList.add(item);
        }
        if (shown == 0) {
            activityList.add(UiComponents.emptyState("No activity yet", "Events appear here live", Icons.Name.ACTIVITY));
        }

        // Low-Stock Watchlist
        lowStockPanel.removeAll();
        List<String> lowStock = m.getLowStockMedications();
        if (lowStock.isEmpty()) {
            JLabel ok = new JLabel("✓  All medications are adequately stocked.");
            ok.setFont(UiTheme.smallBold());
            ok.setForeground(UiTheme.emerald());
            ok.setBorder(new EmptyBorder(8, 2, 8, 2));
            lowStockPanel.add(ok);
        } else {
            for (String item : lowStock) {
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(4, 2, 4, 2));
                boolean oos = item.contains("OUT_OF_STOCK");
                JLabel lbl = new JLabel(item.replace("(OUT_OF_STOCK)", "").replace("(LOW_STOCK)", "").trim());
                lbl.setFont(UiTheme.smallBold());
                lbl.setForeground(UiTheme.textPrimary());
                StatusPill pill = new StatusPill(oos ? "Out of Stock" : "Low Stock", oos ? UiTheme.rose() : UiTheme.amber());
                row.add(lbl, BorderLayout.WEST);
                row.add(pill, BorderLayout.EAST);
                lowStockPanel.add(row);
            }
        }

        revalidate();
        repaint();
    }

    private String formatMoney(BigDecimal bd) {
        if (bd == null) return "0";
        return String.format("%,.0f", bd.doubleValue());
    }
}
