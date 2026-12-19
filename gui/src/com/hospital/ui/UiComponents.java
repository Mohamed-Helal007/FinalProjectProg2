package com.hospital.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Reusable modern Java2D Swing components: rounded cards, buttons, inputs,
 * KPI tiles, status pills, styled tables, custom scrollbars, and toasts.
 */
public final class UiComponents {

    private UiComponents() {}

    /**
     * Soft-shadow rounded surface card with crisp border.
     */
    public static class RoundedCard extends JPanel {
        private int radius = 16;
        private boolean elevated = true;
        private Color accentTop;
        private Color customBg;

        public RoundedCard() {
            this(new BorderLayout());
        }

        public RoundedCard(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(18, 20, 18, 20));
        }

        public RoundedCard radius(int r) { this.radius = r; return this; }
        public RoundedCard elevated(boolean e) { this.elevated = e; return this; }
        public RoundedCard accentTop(Color c) { this.accentTop = c; return this; }
        public RoundedCard bgColor(Color c) { this.customBg = c; return this; }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            int w = getWidth(), h = getHeight();
            int sh = elevated ? 4 : 0;

            if (elevated) {
                g2.setColor(UiTheme.shadowColor());
                g2.fill(new RoundRectangle2D.Float(2, 3, w - 4, h - 4, radius, radius));
            }

            Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1 - sh / 2f, h - 1 - sh, radius, radius);
            g2.setColor(customBg != null ? customBg : UiTheme.surface());
            g2.fill(shape);

            if (accentTop != null) {
                Shape oldClip = g2.getClip();
                g2.setClip(shape);
                g2.setColor(accentTop);
                g2.fillRect(0, 0, w, 4);
                g2.setClip(oldClip);
            }

            g2.setColor(UiTheme.border());
            g2.setStroke(new BasicStroke(1f));
            g2.draw(shape);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Animated CareFlow KPI stat card with colored rounded icon square & subtitle.
     */
    public static class KpiCard extends RoundedCard {
        private final JLabel titleLbl = new JLabel();
        private final JLabel valueLbl = new JLabel("0");
        private final JLabel subLbl = new JLabel();
        private final Color accent;
        private final Icons.Name iconName;

        public KpiCard(String title, String initialValue, String subtitle, Color accent, Icons.Name iconName) {
            super(new BorderLayout(10, 6));
            this.accent = accent;
            this.iconName = iconName;
            setBorder(new EmptyBorder(16, 18, 16, 18));

            JPanel top = new JPanel(new BorderLayout(10, 0));
            top.setOpaque(false);

            JPanel iconBox = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    UiTheme.enableQuality(g2);
                    g2.setColor(UiTheme.alpha(accent, UiTheme.isDark() ? 45 : 32));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                    g2.translate(9, 9);
                    Icons.draw(g2, iconName, 20, accent);
                    g2.dispose();
                }
            };
            iconBox.setOpaque(false);
            iconBox.setPreferredSize(new Dimension(38, 38));

            titleLbl.setText(title);
            titleLbl.setFont(UiTheme.smallBold());
            titleLbl.setForeground(UiTheme.textSecondary());

            top.add(iconBox, BorderLayout.WEST);
            top.add(titleLbl, BorderLayout.CENTER);

            valueLbl.setText(initialValue);
            valueLbl.setFont(UiTheme.kpi());
            valueLbl.setForeground(UiTheme.textPrimary());

            subLbl.setText(subtitle);
            subLbl.setFont(UiTheme.small());
            subLbl.setForeground(UiTheme.textMuted());

            JPanel bottom = new JPanel(new BorderLayout(0, 3));
            bottom.setOpaque(false);
            bottom.add(valueLbl, BorderLayout.NORTH);
            bottom.add(subLbl, BorderLayout.SOUTH);

            add(top, BorderLayout.NORTH);
            add(bottom, BorderLayout.CENTER);
        }

        public void update(String value, String subtitle) {
            titleLbl.setForeground(UiTheme.textSecondary());
            valueLbl.setForeground(UiTheme.textPrimary());
            subLbl.setForeground(UiTheme.textMuted());
            valueLbl.setText(value);
            subLbl.setText(subtitle);
            repaint();
        }
    }

    /**
     * Modern flat rounded button with hover & press transitions.
     */
    public enum BtnStyle { PRIMARY, BLUE, SUCCESS, DANGER, WARNING, SECONDARY, GHOST }

    public static class ModernButton extends JButton {
        private BtnStyle style;
        private boolean hovered = false;
        private boolean pressed = false;
        private Icons.Name iconName;
        private int radius = 10;

        public ModernButton(String text, BtnStyle style) {
            this(text, null, style);
        }

        public ModernButton(String text, Icons.Name iconName, BtnStyle style) {
            super(text);
            this.style = style;
            this.iconName = iconName;
            setFont(UiTheme.smallBold());
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        public ModernButton radius(int r) { this.radius = r; return this; }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            int extra = (iconName != null) ? 22 : 0;
            return new Dimension(d.width + extra, Math.max(36, d.height));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            int w = getWidth(), h = getHeight();
            Shape r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, radius, radius);

            Color fg;
            if (!isEnabled()) {
                g2.setColor(UiTheme.surfaceAlt());
                g2.fill(r);
                g2.setColor(UiTheme.border());
                g2.draw(r);
                fg = UiTheme.textMuted();
            } else {
                switch (style) {
                    case PRIMARY -> {
                        Color c1 = pressed ? new Color(0x0F766E) : hovered ? new Color(0x2DD4BF) : new Color(0x14B8A6);
                        Color c2 = pressed ? new Color(0x0E7490) : hovered ? new Color(0x0EA5E9) : new Color(0x0D9488);
                        g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
                        g2.fill(r);
                        fg = Color.WHITE;
                    }
                    case BLUE -> {
                        Color c = pressed ? new Color(0x1D4ED8) : hovered ? new Color(0x3B82F6) : new Color(0x2563EB);
                        g2.setColor(c);
                        g2.fill(r);
                        fg = Color.WHITE;
                    }
                    case SUCCESS -> {
                        Color c = pressed ? new Color(0x047857) : hovered ? new Color(0x34D399) : new Color(0x10B981);
                        g2.setColor(c);
                        g2.fill(r);
                        fg = Color.WHITE;
                    }
                    case DANGER -> {
                        Color c = pressed ? new Color(0xBE123C) : hovered ? new Color(0xFB7185) : new Color(0xF43F5E);
                        g2.setColor(c);
                        g2.fill(r);
                        fg = Color.WHITE;
                    }
                    case WARNING -> {
                        Color c = pressed ? new Color(0xB45309) : hovered ? new Color(0xFBBF24) : new Color(0xF59E0B);
                        g2.setColor(c);
                        g2.fill(r);
                        fg = Color.WHITE;
                    }
                    case SECONDARY -> {
                        g2.setColor(pressed ? UiTheme.border() : hovered ? UiTheme.surfaceHover() : UiTheme.surface());
                        g2.fill(r);
                        g2.setColor(UiTheme.border());
                        g2.draw(r);
                        fg = UiTheme.textPrimary();
                    }
                    default -> {
                        if (hovered || pressed) {
                            g2.setColor(UiTheme.alpha(UiTheme.primary(), pressed ? 36 : 20));
                            g2.fill(r);
                        }
                        fg = UiTheme.textSecondary();
                    }
                }
            }

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String text = getText() == null ? "" : getText();
            int iconSz = (iconName != null) ? 15 : 0;
            int gap = (!text.isEmpty() && iconName != null) ? 7 : 0;
            int totalW = iconSz + gap + fm.stringWidth(text);
            int x = (w - totalW) / 2;

            if (iconName != null) {
                g2.translate(x, (h - iconSz) / 2);
                Icons.draw(g2, iconName, iconSz, fg);
                g2.translate(-x, -(h - iconSz) / 2);
                x += iconSz + gap;
            }
            if (!text.isEmpty()) {
                g2.setColor(fg);
                g2.drawString(text, x, (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /**
     * Rounded text input with placeholder & focus ring.
     */
    public static class ModernTextField extends JTextField {
        private String placeholder = "";
        private boolean focused = false;

        public ModernTextField(String placeholder) {
            this.placeholder = placeholder;
            setFont(UiTheme.body());
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setPreferredSize(new Dimension(200, 38));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        public ModernTextField() { this(""); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            setForeground(UiTheme.textPrimary());
            setCaretColor(UiTheme.primary());
            Shape r = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            g2.setColor(UiTheme.inputBg());
            g2.fill(r);
            g2.setColor(focused ? UiTheme.primary() : UiTheme.border());
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1f));
            g2.draw(r);
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty() && !focused) {
                Graphics2D g3 = (Graphics2D) g.create();
                UiTheme.enableQuality(g3);
                g3.setFont(getFont());
                g3.setColor(UiTheme.textMuted());
                FontMetrics fm = g3.getFontMetrics();
                g3.drawString(placeholder, 13, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g3.dispose();
            }
        }
    }

    public static class ModernPasswordField extends JPasswordField {
        private final String placeholder;
        private boolean focused = false;

        public ModernPasswordField(String placeholder) {
            this.placeholder = placeholder;
            setFont(UiTheme.body());
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));
            setPreferredSize(new Dimension(200, 38));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            setForeground(UiTheme.textPrimary());
            setCaretColor(UiTheme.primary());
            Shape r = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 10, 10);
            g2.setColor(UiTheme.inputBg());
            g2.fill(r);
            g2.setColor(focused ? UiTheme.primary() : UiTheme.border());
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1f));
            g2.draw(r);
            g2.dispose();
            super.paintComponent(g);
            if (getPassword().length == 0 && placeholder != null && !focused) {
                Graphics2D g3 = (Graphics2D) g.create();
                UiTheme.enableQuality(g3);
                g3.setFont(getFont());
                g3.setColor(UiTheme.textMuted());
                FontMetrics fm = g3.getFontMetrics();
                g3.drawString(placeholder, 13, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g3.dispose();
            }
        }
    }

    public static <T> JComboBox<T> styledCombo(JComboBox<T> combo) {
        combo.setFont(UiTheme.body());
        combo.setBackground(UiTheme.inputBg());
        combo.setForeground(UiTheme.textPrimary());
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.border(), 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        combo.setPreferredSize(new Dimension(170, 36));
        return combo;
    }

    public static JTextArea styledTextArea(int rows, String tooltip) {
        JTextArea area = new JTextArea(rows, 20);
        area.setFont(UiTheme.body());
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(UiTheme.inputBg());
        area.setForeground(UiTheme.textPrimary());
        area.setCaretColor(UiTheme.primary());
        area.setToolTipText(tooltip);
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.border(), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        return area;
    }

    /**
     * Pill status badge component.
     */
    public static class StatusPill extends JComponent {
        private String text;
        private Color color;

        public StatusPill(String text, Color color) {
            this.text = text;
            this.color = color;
            setFont(UiTheme.smallBold());
            setOpaque(false);
        }

        public void update(String text, Color color) {
            this.text = text;
            this.color = color;
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(text == null ? "" : text) + 20, 24);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(UiTheme.alpha(color, UiTheme.isDark() ? 42 : 28));
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
            g2.setColor(UiTheme.alpha(color, UiTheme.isDark() ? 110 : 80));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, h, h));
            g2.setColor(UiTheme.isDark() ? UiTheme.blend(color, Color.WHITE, 0.3) : UiTheme.blend(color, Color.BLACK, 0.18));
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String t = text == null ? "" : text;
            g2.drawString(t, (w - fm.stringWidth(t)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    /**
     * Modern flat table with hover rows, crisp header, and pill badge column renderer.
     */
    public static JTable createModernTable(DefaultTableModel model, int... pillColumns) {
        JTable table = new JTable(model) {
            private int hoverRow = -1;
            {
                addMouseMotionListener(new MouseMotionAdapter() {
                    @Override public void mouseMoved(MouseEvent e) {
                        int r = rowAtPoint(e.getPoint());
                        if (r != hoverRow) { hoverRow = r; repaint(); }
                    }
                });
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseExited(MouseEvent e) { hoverRow = -1; repaint(); }
                });
            }

            @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                boolean sel = isRowSelected(row);
                if (sel) {
                    c.setBackground(UiTheme.alpha(UiTheme.primary(), UiTheme.isDark() ? 65 : 35));
                    c.setForeground(UiTheme.textPrimary());
                } else if (row == hoverRow) {
                    c.setBackground(UiTheme.surfaceHover());
                    c.setForeground(UiTheme.textPrimary());
                } else {
                    c.setBackground(UiTheme.surface());
                    c.setForeground(UiTheme.textPrimary());
                }
                return c;
            }
        };

        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(UiTheme.body());
        table.setBackground(UiTheme.surface());
        table.setForeground(UiTheme.textPrimary());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = new JLabel(val == null ? "" : val.toString());
                lbl.setFont(UiTheme.smallBold());
                lbl.setForeground(UiTheme.textMuted());
                lbl.setOpaque(true);
                lbl.setBackground(UiTheme.surfaceAlt());
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.border()),
                        new EmptyBorder(0, 12, 0, 12)
                ));
                return lbl;
            }
        });

        DefaultTableCellRenderer defaultRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tbl, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, foc, r, c);
                lbl.setFont(c == 0 ? UiTheme.bodyBold() : UiTheme.body());
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.borderSoft()),
                        new EmptyBorder(0, 12, 0, 12)
                ));
                return lbl;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(defaultRenderer);
        }

        for (int col : pillColumns) {
            if (col >= 0 && col < table.getColumnCount()) {
                table.getColumnModel().getColumn(col).setCellRenderer(pillRenderer());
            }
        }
        return table;
    }

    public static TableCellRenderer pillRenderer() {
        return (tbl, value, sel, foc, row, col) -> {
            String raw = value == null ? "-" : value.toString();
            Color color = UiTheme.statusColor(raw);
            String label = UiTheme.prettyEnum(raw);
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 9));
            wrap.setOpaque(true);
            wrap.setBackground(sel ? UiTheme.alpha(UiTheme.primary(), UiTheme.isDark() ? 65 : 35) : UiTheme.surface());
            wrap.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.borderSoft()));
            wrap.add(new StatusPill(label, color));
            return wrap;
        };
    }

    public static JScrollPane modernScroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ThinScrollBarUI());
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
        return sp;
    }

    private static class ThinScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = UiTheme.alpha(UiTheme.textMuted(), 90);
            trackColor = new Color(0, 0, 0, 0);
        }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            g2.setColor(UiTheme.alpha(UiTheme.textMuted(), isDragging ? 180 : 105));
            g2.fill(new RoundRectangle2D.Float(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 8, 8));
            g2.dispose();
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {}
    }

    public static JLabel formLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.smallBold());
        l.setForeground(UiTheme.textSecondary());
        return l;
    }

    public static JPanel sectionHeader(String title, String subtitle, JComponent rightAction) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.h2());
        t.setForeground(UiTheme.textPrimary());
        left.add(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(UiTheme.small());
            s.setForeground(UiTheme.textMuted());
            left.add(s);
        }
        p.add(left, BorderLayout.WEST);
        if (rightAction != null) p.add(rightAction, BorderLayout.EAST);
        return p;
    }

    public static JPanel emptyState(String title, String hint, Icons.Name icon) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel ic = new JLabel(Icons.of(icon, 36, UiTheme.textMuted()));
        ic.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.h3());
        t.setForeground(UiTheme.textSecondary());
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel h = new JLabel(hint);
        h.setFont(UiTheme.small());
        h.setForeground(UiTheme.textMuted());
        h.setAlignmentX(Component.CENTER_ALIGNMENT);
        inner.add(ic);
        inner.add(Box.createVerticalStrut(10));
        inner.add(t);
        inner.add(Box.createVerticalStrut(4));
        inner.add(h);
        p.add(inner);
        return p;
    }

    /**
     * Floating toast notification overlay.
     */
    public static void showToast(Component anchor, String message, Color accent) {
        Window owner = SwingUtilities.getWindowAncestor(anchor);
        if (owner == null) return;
        JWindow toast = new JWindow(owner);
        toast.setBackground(new Color(0, 0, 0, 0));

        JPanel panel = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                Shape r = new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 14, 14);
                g2.setColor(new Color(0x0F172A));
                g2.fill(r);
                g2.setColor(accent);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(r);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(12, 16, 12, 18));

        JLabel dot = new JLabel("●");
        dot.setForeground(accent);
        dot.setFont(UiTheme.font(Font.BOLD, 14));
        JLabel msg = new JLabel(message);
        msg.setForeground(Color.WHITE);
        msg.setFont(UiTheme.smallBold());

        panel.add(dot, BorderLayout.WEST);
        panel.add(msg, BorderLayout.CENTER);
        toast.add(panel);
        toast.pack();

        Point loc = owner.getLocationOnScreen();
        int x = loc.x + owner.getWidth() - toast.getWidth() - 28;
        int y = loc.y + owner.getHeight() - toast.getHeight() - 28;
        toast.setLocation(x, y);
        toast.setVisible(true);

        Timer t = new Timer(3400, e -> toast.dispose());
        t.setRepeats(false);
        t.start();
    }

    public static void toastSuccess(Component a, String msg) { showToast(a, msg, UiTheme.emerald()); }
    public static void toastError(Component a, String msg) { showToast(a, msg, UiTheme.rose()); }
    public static void toastWarn(Component a, String msg) { showToast(a, msg, UiTheme.amber()); }
    public static void toastInfo(Component a, String msg) { showToast(a, msg, UiTheme.sky()); }

    public static boolean confirmAction(Component parent, String title, String message) {
        int res = JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return res == JOptionPane.YES_OPTION;
    }

    public static void showErrorDialog(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Base helper for sleek modal dialogs.
     */
    public static JDialog createDialog(Component parent, String title, int width, int height) {
        Window win = SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(win, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(width, height);
        d.setLocationRelativeTo(win);
        d.getContentPane().setBackground(UiTheme.bg());
        d.setLayout(new BorderLayout());
        return d;
    }

    public static JPanel formRow(String label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(0, 5));
        row.setOpaque(false);
        row.add(formLabel(label), BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }
}
