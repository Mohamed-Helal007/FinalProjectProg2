package com.hospital.ui;

import com.hospital.security.Role;
import com.hospital.security.UserSession;
import com.hospital.ui.UiComponents.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Split-screen CareFlow login portal with animated ECG waveform,
 * live system metrics, and instant quick-role login chips.
 */
public final class LoginFrame extends JFrame {

    private final AppContext ctx;
    private final ModernTextField usernameField = new ModernTextField("Enter username (e.g. admin)");
    private final ModernPasswordField passwordField = new ModernPasswordField("Enter password");
    private final JLabel errorLabel = new JLabel(" ");
    private final Charts.EcgPulsePanel ecgPanel = new Charts.EcgPulsePanel(new Color(0x2DD4BF));
    private final JPanel formCardHolder;

    public LoginFrame(AppContext ctx) {
        this.ctx = ctx;
        setTitle("CareFlow — Smart Hospital Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1080, 680);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        getContentPane().setLayout(new GridLayout(1, 2));

        // Left Hero Panel (Deep Midnight Gradient + ECG + Live Stats)
        JPanel hero = buildHeroPanel();

        // Right Auth Panel
        JPanel right = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(UiTheme.bg());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        right.setBorder(new EmptyBorder(36, 48, 36, 48));

        formCardHolder = buildAuthCard();
        right.add(formCardHolder);

        add(hero);
        add(right);

        getRootPane().setDefaultButton(findDefaultButton(formCardHolder));
    }

    private JButton findDefaultButton(Container c) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof ModernButton mb && mb.getText().contains("Sign In")) return mb;
            if (comp instanceof Container sub) {
                JButton f = findDefaultButton(sub);
                if (f != null) return f;
            }
        }
        return null;
    }

    private JPanel buildHeroPanel() {
        JPanel hero = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                int w = getWidth(), h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, new Color(0x0B1120), w, h, new Color(0x0F2942)));
                g2.fillRect(0, 0, w, h);

                // Ambient glowing orbs
                g2.setColor(new Color(20, 184, 166, 40));
                g2.fill(new Ellipse2D.Double(-80, -80, 340, 340));
                g2.setColor(new Color(14, 165, 233, 35));
                g2.fill(new Ellipse2D.Double(w - 220, h - 220, 360, 360));
                g2.setColor(new Color(99, 102, 241, 25));
                g2.fill(new Ellipse2D.Double(w - 150, 80, 220, 220));

                // Subtle medical grid
                g2.setColor(new Color(255, 255, 255, 8));
                for (int x = 0; x < w; x += 38) g2.drawLine(x, 0, x, h);
                for (int y = 0; y < h; y += 38) g2.drawLine(0, y, w, y);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(42, 46, 40, 46));

        // Top Brand Mark
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(Icons.of(Icons.Name.LOGO, 42, Color.WHITE));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("CareFlow");
        name.setFont(UiTheme.font(Font.BOLD, 24));
        name.setForeground(Color.WHITE);
        JLabel tag = new JLabel("SMART HOSPITAL SYSTEM");
        tag.setFont(UiTheme.micro());
        tag.setForeground(new Color(0x5EEAD4));
        brandText.add(name);
        brandText.add(tag);
        brand.add(logo);
        brand.add(brandText);

        // Center Message + Live ECG
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(Box.createVerticalGlue());

        JLabel headline = new JLabel("<html>Next-Gen Clinical<br>Command Center.</html>");
        headline.setFont(UiTheme.font(Font.BOLD, 34));
        headline.setForeground(Color.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:340px;color:#94A3B8;'>"
                + "Unified platform for patient records, doctor scheduling, live triage queues, "
                + "clinical consultations, pharmacy inventory, billing, and RBAC security."
                + "</div></html>");
        desc.setFont(UiTheme.font(Font.PLAIN, 13.5f));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        ecgPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        ecgPanel.setMaximumSize(new Dimension(440, 76));

        // Mini stat strip
        JPanel stats = new JPanel(new GridLayout(1, 3, 12, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setMaximumSize(new Dimension(440, 76));
        stats.add(heroStat(String.valueOf(ctx.patientRepo.count()), "Patients"));
        stats.add(heroStat(String.valueOf(ctx.doctorRepo.count()), "Doctors"));
        stats.add(heroStat(String.valueOf(ctx.departmentRepo.count()), "Departments"));

        center.add(headline);
        center.add(Box.createVerticalStrut(14));
        center.add(desc);
        center.add(Box.createVerticalStrut(26));
        center.add(ecgPanel);
        center.add(Box.createVerticalStrut(22));
        center.add(stats);
        center.add(Box.createVerticalGlue());

        // Bottom university badge
        JLabel footer = new JLabel("Alexandria University  •  Programming II  •  Java Swing + CSV Persistence");
        footer.setFont(UiTheme.small());
        footer.setForeground(new Color(0x64748B));

        hero.add(brand, BorderLayout.NORTH);
        hero.add(center, BorderLayout.CENTER);
        hero.add(footer, BorderLayout.SOUTH);
        return hero;
    }

    private JPanel heroStat(String value, String label) {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(new Color(255, 255, 255, 28));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 14, 14));
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel v = new JLabel(value);
        v.setFont(UiTheme.font(Font.BOLD, 22));
        v.setForeground(new Color(0x5EEAD4));
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.small());
        l.setForeground(new Color(0xCBD5E1));
        p.add(v);
        p.add(l);
        return p;
    }

    private JPanel buildAuthCard() {
        RoundedCard card = new RoundedCard(new BorderLayout(0, 14)).radius(20);
        card.setPreferredSize(new Dimension(436, 520));
        card.setBorder(new EmptyBorder(32, 34, 28, 34));

        // Header
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel t = new JLabel("Welcome back");
        t.setFont(UiTheme.font(Font.BOLD, 24));
        t.setForeground(UiTheme.textPrimary());
        t.setBorder(new EmptyBorder(0, 0, 0, 16));
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Sign in with your CareFlow staff credentials");
        sub.setFont(UiTheme.body());
        sub.setForeground(UiTheme.textSecondary());
        sub.setBorder(new EmptyBorder(0, 0, 0, 16));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(t);
        head.add(Box.createVerticalStrut(4));
        head.add(sub);

        // Form fields
        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));

        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        usernameField.setText("admin");
        passwordField.setText("1234");

        JPanel userRow = UiComponents.formRow("Username", usernameField);
        userRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        JPanel pwWrap = new JPanel(new BorderLayout(6, 0));
        pwWrap.setOpaque(false);
        pwWrap.add(passwordField, BorderLayout.CENTER);
        JButton toggleEye = new JButton("Show");
        toggleEye.setFont(UiTheme.smallBold());
        toggleEye.setForeground(UiTheme.primary());
        toggleEye.setContentAreaFilled(false);
        toggleEye.setBorderPainted(false);
        toggleEye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        char defaultEcho = passwordField.getEchoChar();
        toggleEye.addActionListener(e -> {
            if (passwordField.getEchoChar() == 0) {
                passwordField.setEchoChar(defaultEcho);
                toggleEye.setText("Show");
            } else {
                passwordField.setEchoChar((char) 0);
                toggleEye.setText("Hide");
            }
        });
        pwWrap.add(toggleEye, BorderLayout.EAST);
        JPanel passRow = UiComponents.formRow("Password", pwWrap);
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        errorLabel.setFont(UiTheme.smallBold());
        errorLabel.setForeground(UiTheme.rose());
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        userRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        passRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        ModernButton signInBtn = new ModernButton("Sign In to CareFlow", Icons.Name.ARROW_RIGHT, BtnStyle.PRIMARY);
        signInBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signInBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        signInBtn.setPreferredSize(new Dimension(360, 44));
        signInBtn.addActionListener(e -> attemptLogin());

        fields.add(userRow);
        fields.add(Box.createVerticalStrut(14));
        fields.add(passRow);
        fields.add(Box.createVerticalStrut(8));
        fields.add(errorLabel);
        fields.add(Box.createVerticalStrut(10));
        fields.add(signInBtn);

        // Quick role demo selector
        JPanel quick = new JPanel(new BorderLayout(0, 8));
        quick.setOpaque(false);
        JLabel ql = new JLabel("QUICK ROLE LOGIN (PASSWORD: 1234)");
        ql.setFont(UiTheme.micro());
        ql.setForeground(UiTheme.textMuted());

        JPanel chips = new JPanel(new GridLayout(2, 3, 8, 8));
        chips.setOpaque(false);
        chips.add(roleChip("admin", Role.ADMINISTRATOR));
        chips.add(roleChip("doctor", Role.DOCTOR));
        chips.add(roleChip("reception", Role.RECEPTIONIST));
        chips.add(roleChip("pharmacist", Role.PHARMACIST));
        chips.add(roleChip("accountant", Role.ACCOUNTANT));

        // Theme switch chip
        ModernButton themeChip = new ModernButton(
                UiTheme.isDark() ? "Light Mode" : "Dark Mode",
                UiTheme.isDark() ? Icons.Name.SUN : Icons.Name.MOON,
                BtnStyle.SECONDARY);
        themeChip.setFont(UiTheme.smallBold());
        themeChip.addActionListener(e -> {
            UiTheme.toggle();
            themeChip.setText(UiTheme.isDark() ? "Light Mode" : "Dark Mode");
            repaint();
            SwingUtilities.updateComponentTreeUI(this);
        });
        chips.add(themeChip);

        quick.add(ql, BorderLayout.NORTH);
        quick.add(chips, BorderLayout.CENTER);

        card.add(head, BorderLayout.NORTH);
        card.add(fields, BorderLayout.CENTER);
        card.add(quick, BorderLayout.SOUTH);
        return card;
    }

    private JButton roleChip(String username, Role role) {
        Color c = UiTheme.statusColor(role.name());
        JButton b = new JButton(UiTheme.prettyEnum(role.name()).replace("Administrator", "Admin")) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.setColor(UiTheme.alpha(c, UiTheme.isDark() ? 45 : 24));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
                g2.setColor(UiTheme.alpha(c, 110));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 9, 9));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(UiTheme.smallBold());
        b.setForeground(UiTheme.isDark() ? UiTheme.blend(c, Color.WHITE, 0.3) : UiTheme.blend(c, Color.BLACK, 0.25));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(100, 32));
        b.addActionListener(e -> {
            usernameField.setText(username);
            passwordField.setText("1234");
            errorLabel.setText(" ");
            attemptLogin();
        });
        return b;
    }

    private void attemptLogin() {
        String u = usernameField.getText().trim();
        String p = new String(passwordField.getPassword());
        try {
            UserSession session = ctx.authService.login(u, p);
            ctx.setCurrentSession(session);
            ctx.logAudit("LOGIN", "User " + session.getUser().getUsername() + " signed in as " + session.getRole());
            ecgPanel.stop();
            dispose();
            MainFrame mainFrame = new MainFrame(ctx);
            mainFrame.setVisible(true);
            UiComponents.toastSuccess(mainFrame, "Welcome, " + session.getUser().getUsername() + " (" + UiTheme.prettyEnum(session.getRole().name()) + ")");
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
            shakeWindow();
        }
    }

    private void shakeWindow() {
        final Point orig = getLocation();
        final int[] offsets = {-8, 8, -6, 6, -3, 3, 0};
        final int[] idx = {0};
        Timer t = new Timer(25, e -> {
            setLocation(orig.x + offsets[idx[0]], orig.y);
            idx[0]++;
            if (idx[0] >= offsets.length) {
                setLocation(orig);
                ((Timer) e.getSource()).stop();
            }
        });
        t.start();
    }
}
