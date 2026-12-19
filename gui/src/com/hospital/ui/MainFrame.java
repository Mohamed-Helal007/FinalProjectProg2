package com.hospital.ui;

import com.hospital.clinical.event.LowStockEvent;
import com.hospital.security.Permission;
import com.hospital.security.UserSession;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Primary CareFlow application shell with deep navy sidebar navigation,
 * RBAC enforcement, live event bell popover, clock, theme switcher, and CardLayout pages.
 */
public final class MainFrame extends JFrame {

    private final AppContext ctx;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, Refreshable> pages = new LinkedHashMap<>();
    private final Map<String, NavItem> navItems = new LinkedHashMap<>();

    private final JLabel pageTitle = new JLabel("Dashboard");
    private final JLabel pageSub = new JLabel("Hospital operations • Live CSV data");
    private final JLabel clockLbl = new JLabel();
    private final JLabel bellBadge = new JLabel();
    private final javax.swing.Timer clockTimer;

    private String currentKey = "dashboard";
    private JPanel rootContainer;

    public MainFrame(AppContext ctx) {
        this.ctx = ctx;
        UserSession session = ctx.getCurrentSession();
        setTitle("CareFlow — Smart Hospital Management System [" + session.getRole() + "]");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 860);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);

        // Live event notifications from HospitalEventBus (LowStockEvent, SchedulingEvent)
        ctx.addUiEventListener(event -> SwingUtilities.invokeLater(() -> {
            updateBadges();
            if (event instanceof LowStockEvent) {
                UiComponents.toastWarn(this, event.getSummary());
            } else {
                UiComponents.toastInfo(this, event.getSummary());
            }
            Refreshable active = pages.get(currentKey);
            if (active != null) active.refreshData();
        }));

        buildShell();

        clockTimer = new javax.swing.Timer(1000, e -> updateClock());
        clockTimer.start();
        updateClock();
        updateBadges();
    }

    private void buildShell() {
        rootContainer = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(UiTheme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };

        JPanel sidebar = buildSidebar();
        JPanel mainCol = new JPanel(new BorderLayout());
        mainCol.setOpaque(false);

        JPanel topbar = buildTopbar();

        // Register all 9 modules
        contentArea.setOpaque(false);
        contentArea.setBorder(new EmptyBorder(20, 24, 22, 24));
        pages.clear();
        contentArea.removeAll();

        registerPage("dashboard", "Dashboard", "Hospital operations • Live system metrics", new DashboardPanel(ctx, this::navigateTo));
        registerPage("patients", "Patients", "Searchable patient directory, registration & history", new PatientsPanel(ctx));
        registerPage("appointments", "Appointments", "Doctor schedules, time slots & appointment lifecycle", new AppointmentsPanel(ctx));
        registerPage("queue", "Patient Queue", "Live triage board, tokens & priority strategies", new QueuePanel(ctx));
        registerPage("consultations", "Consultations", "Patient summary, vitals, diagnosis, labs & prescriptions", new ConsultationsPanel(ctx));
        registerPage("pharmacy", "Pharmacy", "Prescriptions dispensing, stock levels & low-stock alerts", new PharmacyPanel(ctx));
        registerPage("billing", "Billing", "Invoices, decorator pricing, payments & history", new BillingPanel(ctx));
        registerPage("reports", "Reports", "Financial & operational reports with CSV export", new ReportsPanel(ctx));
        registerPage("admin", "Admin & RBAC", "Departments, doctors, user accounts & permission matrix", new AdminPanel(ctx));

        mainCol.add(topbar, BorderLayout.NORTH);
        mainCol.add(contentArea, BorderLayout.CENTER);

        rootContainer.add(sidebar, BorderLayout.WEST);
        rootContainer.add(mainCol, BorderLayout.CENTER);

        setContentPane(rootContainer);
        navigateTo(currentKey);
    }

    private void registerPage(String key, String title, String sub, JPanel panel) {
        contentArea.add(panel, key);
        if (panel instanceof Refreshable r) {
            pages.put(key, r);
        }
        panel.putClientProperty("pageTitle", title);
        panel.putClientProperty("pageSub", sub);
    }

    private JPanel buildSidebar() {
        JPanel sb = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(UiTheme.sidebarBg());
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 16));
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        sb.setPreferredSize(new Dimension(238, 0));

        // Brand Logo Header
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(22, 18, 22, 16));
        JLabel logo = new JLabel(Icons.of(Icons.Name.LOGO, 34, Color.WHITE));
        JPanel bText = new JPanel();
        bText.setOpaque(false);
        bText.setLayout(new BoxLayout(bText, BoxLayout.Y_AXIS));
        JLabel bName = new JLabel("CareFlow");
        bName.setFont(UiTheme.font(Font.BOLD, 19));
        bName.setForeground(Color.WHITE);
        JLabel bTag = new JLabel("HOSPITAL SYSTEM");
        bTag.setFont(UiTheme.micro());
        bTag.setForeground(new Color(0x5EEAD4));
        bText.add(bName);
        bText.add(bTag);
        brand.add(logo);
        brand.add(bText);

        // Navigation links
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(4, 12, 12, 12));
        navItems.clear();

        addNavGroupLabel(nav, "OVERVIEW");
        addNavItem(nav, "dashboard", "Overview", Icons.Name.DASHBOARD, Permission.VIEW_DASHBOARD);

        nav.add(Box.createVerticalStrut(12));
        addNavGroupLabel(nav, "CLINICAL");
        addNavItem(nav, "patients", "Patients", Icons.Name.PATIENTS, Permission.VIEW_PATIENT);
        addNavItem(nav, "appointments", "Appointments", Icons.Name.APPOINTMENTS, null); // schedule viewable by authorized roles
        addNavItem(nav, "queue", "Patient Queue", Icons.Name.QUEUE, null);
        addNavItem(nav, "consultations", "Consultations", Icons.Name.CONSULTATIONS, Permission.RECORD_CONSULTATION);

        nav.add(Box.createVerticalStrut(12));
        addNavGroupLabel(nav, "OPERATIONS");
        addNavItem(nav, "pharmacy", "Pharmacy", Icons.Name.PHARMACY, Permission.VIEW_PRESCRIPTIONS);
        addNavItem(nav, "billing", "Billing", Icons.Name.BILLING, Permission.GENERATE_INVOICE);
        addNavItem(nav, "reports", "Reports", Icons.Name.REPORTS, Permission.VIEW_REPORTS);

        nav.add(Box.createVerticalStrut(12));
        addNavGroupLabel(nav, "SYSTEM");
        addNavItem(nav, "admin", "Admin & RBAC", Icons.Name.ADMIN, Permission.MANAGE_USERS);

        nav.add(Box.createVerticalGlue());

        // Bottom user profile card
        JPanel userFooter = buildUserFooter();

        sb.add(brand, BorderLayout.NORTH);
        sb.add(UiComponents.modernScroll(nav), BorderLayout.CENTER);
        sb.add(userFooter, BorderLayout.SOUTH);
        return sb;
    }

    private void addNavGroupLabel(JPanel nav, String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.micro());
        l.setForeground(new Color(0x475569));
        l.setBorder(new EmptyBorder(4, 12, 6, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.add(l);
    }

    private void addNavItem(JPanel nav, String key, String label, Icons.Name icon, Permission requiredPerm) {
        boolean allowed = isModuleAllowed(key, requiredPerm);
        NavItem item = new NavItem(key, label, icon, allowed);
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        navItems.put(key, item);
        nav.add(item);
        nav.add(Box.createVerticalStrut(3));
    }

    private boolean isModuleAllowed(String key, Permission requiredPerm) {
        return switch (key) {
            case "appointments" -> ctx.hasPermission(Permission.BOOK_APPOINTMENT) || ctx.hasPermission(Permission.VIEW_SCHEDULE);
            case "queue" -> ctx.hasPermission(Permission.MANAGE_QUEUE) || ctx.hasPermission(Permission.CALL_NEXT_PATIENT);
            case "consultations" -> ctx.hasPermission(Permission.RECORD_CONSULTATION) || ctx.hasPermission(Permission.VIEW_MEDICAL_HISTORY);
            case "pharmacy" -> ctx.hasPermission(Permission.VIEW_PRESCRIPTIONS) || ctx.hasPermission(Permission.MANAGE_INVENTORY);
            case "billing" -> ctx.hasPermission(Permission.GENERATE_INVOICE) || ctx.hasPermission(Permission.RECORD_PAYMENT) || ctx.hasPermission(Permission.VIEW_BILLING_REPORTS);
            case "reports" -> ctx.hasPermission(Permission.VIEW_REPORTS) || ctx.hasPermission(Permission.VIEW_BILLING_REPORTS);
            case "admin" -> ctx.hasPermission(Permission.MANAGE_USERS) || ctx.hasPermission(Permission.MANAGE_DOCTORS) || ctx.hasPermission(Permission.MANAGE_DEPARTMENTS);
            default -> requiredPerm == null || ctx.hasPermission(requiredPerm);
        };
    }

    private JPanel buildUserFooter() {
        UserSession s = ctx.getCurrentSession();
        JPanel wrap = new JPanel(new BorderLayout(8, 0));
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(12, 12, 16, 12));

        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(new Color(255, 255, 255, 24));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 14, 14));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(10, 12, 10, 10));

        // Avatar circle
        String initials = s.getUser().getUsername().substring(0, Math.min(2, s.getUser().getUsername().length())).toUpperCase();
        Color roleColor = UiTheme.statusColor(s.getRole().name());
        JPanel avatar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(roleColor);
                g2.fill(new Ellipse2D.Float(0, 0, 34, 34));
                g2.setColor(Color.WHITE);
                g2.setFont(UiTheme.smallBold());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initials, (34 - fm.stringWidth(initials)) / 2, (34 + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setOpaque(false);
        avatar.setPreferredSize(new Dimension(34, 34));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel uName = new JLabel(s.getUser().getUsername());
        uName.setFont(UiTheme.smallBold());
        uName.setForeground(Color.WHITE);
        JLabel uRole = new JLabel(UiTheme.prettyEnum(s.getRole().name()));
        uRole.setFont(UiTheme.micro());
        uRole.setForeground(new Color(0x94A3B8));
        info.add(uName);
        info.add(uRole);

        JButton logoutBtn = new JButton(Icons.of(Icons.Name.LOGOUT, 16, new Color(0x94A3B8)));
        logoutBtn.setToolTipText("Sign Out");
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> logout());

        card.add(avatar, BorderLayout.WEST);
        card.add(info, BorderLayout.CENTER);
        card.add(logoutBtn, BorderLayout.EAST);
        wrap.add(card, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel buildTopbar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(UiTheme.topbarBg());
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(UiTheme.border());
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        bar.setPreferredSize(new Dimension(0, 68));
        bar.setBorder(new EmptyBorder(10, 26, 10, 24));

        // Left Title Stack
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitle.setFont(UiTheme.title());
        pageTitle.setForeground(UiTheme.textPrimary());
        pageSub.setFont(UiTheme.small());
        pageSub.setForeground(UiTheme.textMuted());
        titles.add(pageTitle);
        titles.add(pageSub);

        // Right Controls
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        controls.setOpaque(false);

        // Online Status pill
        JPanel onlinePill = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(UiTheme.alpha(UiTheme.emerald(), UiTheme.isDark() ? 38 : 24));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.setColor(UiTheme.alpha(UiTheme.emerald(), 90));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 20, 20));
                g2.dispose();
            }
        };
        onlinePill.setOpaque(false);
        JLabel dot = new JLabel("●");
        dot.setForeground(UiTheme.emerald());
        dot.setFont(UiTheme.small());
        clockLbl.setFont(UiTheme.smallBold());
        clockLbl.setForeground(UiTheme.isDark() ? new Color(0x6EE7B7) : new Color(0x047857));
        onlinePill.add(dot);
        onlinePill.add(clockLbl);

        // Refresh button
        ModernButton refreshBtn = new ModernButton("", Icons.Name.REFRESH, BtnStyle.SECONDARY);
        refreshBtn.setToolTipText("Refresh current page data");
        refreshBtn.setPreferredSize(new Dimension(38, 36));
        refreshBtn.addActionListener(e -> {
            Refreshable r = pages.get(currentKey);
            if (r != null) r.refreshData();
            updateBadges();
            UiComponents.toastInfo(this, "Data synced with CSV storage");
        });

        // Theme toggle button
        ModernButton themeBtn = new ModernButton(
                UiTheme.isDark() ? "Light" : "Dark",
                UiTheme.isDark() ? Icons.Name.SUN : Icons.Name.MOON,
                BtnStyle.SECONDARY);
        themeBtn.setToolTipText("Toggle Dark / Light theme");
        themeBtn.addActionListener(e -> {
            UiTheme.toggle();
            buildShell();
            revalidate();
            repaint();
        });

        // Alerts bell button with badge
        JPanel bellWrap = new JPanel(null);
        bellWrap.setOpaque(false);
        bellWrap.setPreferredSize(new Dimension(42, 36));
        ModernButton bellBtn = new ModernButton("", Icons.Name.BELL, BtnStyle.SECONDARY);
        bellBtn.setBounds(0, 0, 38, 36);
        bellBtn.setToolTipText("View low-stock & system alerts");
        bellBtn.addActionListener(e -> showAlertsPopover(bellBtn));
        bellBadge.setFont(UiTheme.font(Font.BOLD, 9));
        bellBadge.setForeground(Color.WHITE);
        bellBadge.setHorizontalAlignment(SwingConstants.CENTER);
        bellBadge.setOpaque(true);
        bellBadge.setBackground(UiTheme.rose());
        bellBadge.setBounds(23, -1, 18, 16);
        bellWrap.add(bellBadge);
        bellWrap.add(bellBtn);

        controls.add(onlinePill);
        controls.add(refreshBtn);
        controls.add(bellWrap);
        controls.add(themeBtn);

        bar.add(titles, BorderLayout.WEST);
        bar.add(controls, BorderLayout.EAST);
        return bar;
    }

    public void navigateTo(String key) {
        NavItem target = navItems.get(key);
        if (target != null && !target.allowed) {
            UiComponents.showErrorDialog(this, "Access Denied (RBAC)",
                    "Your current role (" + UiTheme.prettyEnum(ctx.getCurrentSession().getRole().name())
                            + ") does not have permission to access this module.");
            ctx.logAudit("UNAUTHORIZED_ACCESS", "Role " + ctx.getCurrentSession().getRole() + " blocked from module: " + key);
            return;
        }
        currentKey = key;
        cardLayout.show(contentArea, key);
        for (Map.Entry<String, NavItem> e : navItems.entrySet()) {
            e.getValue().setActive(e.getKey().equals(key));
        }
        for (Component c : contentArea.getComponents()) {
            if (c.isVisible() && c instanceof JComponent jc) {
                Object t = jc.getClientProperty("pageTitle");
                Object s = jc.getClientProperty("pageSub");
                if (t != null) pageTitle.setText(t.toString());
                if (s != null) pageSub.setText(s.toString());
            }
        }
        Refreshable r = pages.get(key);
        if (r != null) r.refreshData();
        updateBadges();
    }

    public void updateBadges() {
        int alerts = ctx.getCurrentLowStockAlerts().size();
        bellBadge.setText(alerts > 9 ? "9+" : String.valueOf(alerts));
        bellBadge.setVisible(alerts > 0);

        NavItem qItem = navItems.get("queue");
        if (qItem != null) qItem.setBadge(ctx.countWaitingQueueToday(), new Color(0x0EA5E9));
        NavItem pItem = navItems.get("pharmacy");
        if (pItem != null) pItem.setBadge(alerts, UiTheme.rose());
    }

    private void updateClock() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        clockLbl.setText("Online • " + time);
    }

    private void showAlertsPopover(Component anchor) {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(UiTheme.surface());
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.border(), 1),
                new EmptyBorder(8, 8, 8, 8)
        ));
        JLabel hdr = new JLabel("  Pharmacy & Live Alerts");
        hdr.setFont(UiTheme.smallBold());
        hdr.setForeground(UiTheme.textPrimary());
        menu.add(hdr);
        menu.addSeparator();

        List<LowStockEvent> low = ctx.getCurrentLowStockAlerts();
        if (low.isEmpty()) {
            JMenuItem ok = new JMenuItem("All medications are well stocked ✓");
            ok.setFont(UiTheme.small());
            ok.setForeground(UiTheme.emerald());
            menu.add(ok);
        } else {
            for (LowStockEvent ev : low) {
                JMenuItem mi = new JMenuItem("⚠ " + ev.getMedicationName() + " — " + ev.getRemainingStock() + " left (min " + ev.getReorderThreshold() + ")");
                mi.setFont(UiTheme.small());
                mi.setForeground(ev.getRemainingStock() == 0 ? UiTheme.rose() : UiTheme.amber());
                mi.addActionListener(e -> navigateTo("pharmacy"));
                menu.add(mi);
            }
        }
        menu.show(anchor, -200, anchor.getHeight() + 6);
    }

    private void logout() {
        if (!UiComponents.confirmAction(this, "Sign Out", "Are you sure you want to sign out of CareFlow?")) return;
        clockTimer.stop();
        UserSession s = ctx.getCurrentSession();
        if (s != null) {
            ctx.logAudit("LOGOUT", "User " + s.getUser().getUsername() + " signed out");
            ctx.authService.logout(s.getSessionId());
            ctx.setCurrentSession(null);
        }
        dispose();
        new LoginFrame(ctx).setVisible(true);
    }

    /**
     * Custom painted sidebar navigation item with glowing active state, icon, badge, and lock indicator.
     */
    private final class NavItem extends JPanel {
        private final String key;
        private final String label;
        private final Icons.Name icon;
        private final boolean allowed;
        private boolean active = false;
        private boolean hovered = false;
        private int badgeCount = 0;
        private Color badgeColor = UiTheme.rose();

        NavItem(String key, String label, Icons.Name icon, boolean allowed) {
            this.key = key;
            this.label = label;
            this.icon = icon;
            this.allowed = allowed;
            setOpaque(false);
            setPreferredSize(new Dimension(212, 40));
            setMaximumSize(new Dimension(212, 40));
            setCursor(Cursor.getPredefinedCursor(allowed ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { navigateTo(key); }
            });
        }

        void setActive(boolean a) { this.active = a; repaint(); }
        void setBadge(int count, Color c) { this.badgeCount = count; this.badgeColor = c; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            int w = getWidth(), h = getHeight();

            if (active) {
                g2.setPaint(new GradientPaint(0, 0, new Color(0x0284C7), w, h, new Color(0x0D9488)));
                g2.fill(new RoundRectangle2D.Float(0, 1, w, h - 2, 10, 10));
            } else if (hovered && allowed) {
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fill(new RoundRectangle2D.Float(0, 1, w, h - 2, 10, 10));
            }

            Color fg = !allowed ? new Color(0x475569) : active ? Color.WHITE : hovered ? Color.WHITE : new Color(0xCBD5E1);
            g2.translate(14, (h - 18) / 2);
            Icons.draw(g2, icon, 18, fg);
            g2.translate(-14, -(h - 18) / 2);

            g2.setFont(active ? UiTheme.bodyBold() : UiTheme.body());
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, 42, (h + fm.getAscent() - fm.getDescent()) / 2);

            if (!allowed) {
                g2.translate(w - 28, (h - 14) / 2);
                Icons.draw(g2, Icons.Name.LOCK, 14, new Color(0x475569));
                g2.translate(-(w - 28), -(h - 14) / 2);
            } else if (badgeCount > 0) {
                String b = badgeCount > 99 ? "99+" : String.valueOf(badgeCount);
                g2.setFont(UiTheme.font(Font.BOLD, 10));
                int bw = Math.max(20, g2.getFontMetrics().stringWidth(b) + 10);
                int bx = w - bw - 10, by = (h - 18) / 2;
                g2.setColor(active ? new Color(255, 255, 255, 65) : badgeColor);
                g2.fill(new RoundRectangle2D.Float(bx, by, bw, 18, 9, 9));
                g2.setColor(Color.WHITE);
                g2.drawString(b, bx + (bw - g2.getFontMetrics().stringWidth(b)) / 2, by + 13);
            }
            g2.dispose();
        }
    }
}
