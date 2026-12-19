package com.hospital.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Hand-crafted anti-aliased Java2D charts & animated ECG waveform.
 */
public final class Charts {

    private Charts() {}

    /**
     * Weekly stacked/grouped rounded bar chart (inspired by CareFlow Appointments Overview).
     */
    public static final class WeeklyBarChart extends JPanel {
        private List<String> labels = List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun");
        private List<Double> primary = List.of(1.0, 2.0, 1.5, 3.0, 2.5, 3.2, 2.8);
        private List<Double> secondary = List.of(0.5, 1.2, 1.0, 1.8, 1.5, 2.0, 1.7);
        private String primaryLabel = "Appointments";
        private String secondaryLabel = "Completed";
        private int hoverIndex = -1;

        public WeeklyBarChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int n = labels.size();
                    if (n == 0) return;
                    int left = 44, right = 18;
                    int w = getWidth() - left - right;
                    if (w <= 0) return;
                    int idx = (int) ((e.getX() - left) / (w / (double) n));
                    if (e.getX() < left || idx < 0 || idx >= n) idx = -1;
                    if (idx != hoverIndex) {
                        hoverIndex = idx;
                        if (idx >= 0) {
                            setToolTipText(labels.get(idx) + " — " + primaryLabel + ": "
                                    + String.format("%.0f", primary.get(idx)) + " | "
                                    + secondaryLabel + ": " + String.format("%.0f", secondary.get(idx)));
                        } else {
                            setToolTipText(null);
                        }
                        repaint();
                    }
                }
            });
        }

        public void setData(List<String> labels, List<Double> primary, List<Double> secondary, String pLabel, String sLabel) {
            this.labels = new ArrayList<>(labels);
            this.primary = new ArrayList<>(primary);
            this.secondary = new ArrayList<>(secondary);
            this.primaryLabel = pLabel;
            this.secondaryLabel = sLabel;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);

            int W = getWidth(), H = getHeight();
            int left = 42, right = 16, top = 28, bottom = 30;
            int chartW = W - left - right;
            int chartH = H - top - bottom;
            if (chartW <= 0 || chartH <= 0 || labels.isEmpty()) { g2.dispose(); return; }

            // Legend
            g2.setFont(UiTheme.small());
            drawLegendDot(g2, left, 8, new Color(0x0284C7), primaryLabel);
            drawLegendDot(g2, left + 115, 8, new Color(0x2DD4BF), secondaryLabel);

            double maxVal = 1.0;
            for (int i = 0; i < labels.size(); i++) {
                maxVal = Math.max(maxVal, Math.max(primary.get(i), secondary.get(i)));
            }
            maxVal = Math.ceil(maxVal * 1.15);

            // Grid lines
            int steps = 4;
            g2.setFont(UiTheme.small());
            for (int i = 0; i <= steps; i++) {
                int y = top + chartH - (int) (chartH * (i / (double) steps));
                g2.setColor(UiTheme.borderSoft());
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(left, y, left + chartW, y);
                g2.setColor(UiTheme.textMuted());
                String lbl = String.format("%.0f", maxVal * i / steps);
                g2.drawString(lbl, left - g2.getFontMetrics().stringWidth(lbl) - 8, y + 4);
            }

            // Bars
            int n = labels.size();
            double slotW = chartW / (double) n;
            int barW = Math.max(10, Math.min(26, (int) (slotW * 0.34)));

            for (int i = 0; i < n; i++) {
                double cx = left + slotW * i + slotW / 2.0;

                if (i == hoverIndex) {
                    g2.setColor(UiTheme.alpha(UiTheme.primary(), UiTheme.isDark() ? 22 : 16));
                    g2.fill(new RoundRectangle2D.Double(left + slotW * i + 3, top, slotW - 6, chartH, 10, 10));
                }

                double pVal = primary.get(i);
                double sVal = secondary.get(i);
                int pH = Math.max(4, (int) (chartH * (pVal / maxVal)));
                int sH = Math.max(4, (int) (chartH * (sVal / maxVal)));

                // Background total bar (Blue gradient)
                int x1 = (int) (cx - barW - 2);
                int y1 = top + chartH - pH;
                g2.setPaint(new GradientPaint(x1, y1, new Color(0x2563EB), x1, y1 + pH, new Color(0x38BDF8)));
                g2.fill(new RoundRectangle2D.Double(x1, y1, barW, pH, 8, 8));

                // Completed/Secondary bar (Teal gradient)
                int x2 = (int) (cx + 2);
                int y2 = top + chartH - sH;
                g2.setPaint(new GradientPaint(x2, y2, new Color(0x0D9488), x2, y2 + sH, new Color(0x5EEAD4)));
                g2.fill(new RoundRectangle2D.Double(x2, y2, barW, sH, 8, 8));

                // Day label
                g2.setColor(i == hoverIndex ? UiTheme.textPrimary() : UiTheme.textMuted());
                g2.setFont(i == hoverIndex ? UiTheme.smallBold() : UiTheme.small());
                String lbl = labels.get(i);
                g2.drawString(lbl, (int) (cx - g2.getFontMetrics().stringWidth(lbl) / 2.0), top + chartH + 20);
            }

            g2.dispose();
        }

        private void drawLegendDot(Graphics2D g2, int x, int y, Color c, String text) {
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Float(x, y, 10, 10, 4, 4));
            g2.setColor(UiTheme.textSecondary());
            g2.drawString(text, x + 15, y + 9);
        }
    }

    /**
     * Smooth gradient area chart for Revenue trends.
     */
    public static final class AreaChart extends JPanel {
        private List<String> labels = List.of();
        private List<Double> values = List.of();
        private Color accent = new Color(0x14B8A6);
        private String prefix = "EGP ";

        public AreaChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(380, 185));
        }

        public void setData(List<String> labels, List<Double> values, Color accent, String prefix) {
            this.labels = new ArrayList<>(labels);
            this.values = new ArrayList<>(values);
            this.accent = accent;
            this.prefix = prefix;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);

            int W = getWidth(), H = getHeight();
            int left = 52, right = 16, top = 16, bottom = 28;
            int cw = W - left - right, ch = H - top - bottom;
            if (cw <= 0 || ch <= 0 || values.isEmpty()) { g2.dispose(); return; }

            double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(100);
            if (max <= 0) max = 100;
            max *= 1.2;

            // Grid
            g2.setFont(UiTheme.micro());
            int ticks = ch < 95 ? 2 : 3;
            for (int i = 0; i <= ticks; i++) {
                int y = top + ch - (int) (ch * i / (double) ticks);
                g2.setColor(UiTheme.borderSoft());
                g2.drawLine(left, y, left + cw, y);
                g2.setColor(UiTheme.textMuted());
                String s = String.format("%.0f", max * i / ticks);
                g2.drawString(s, left - g2.getFontMetrics().stringWidth(s) - 6, y + 4);
            }

            int n = values.size();
            double[] px = new double[n];
            double[] py = new double[n];
            for (int i = 0; i < n; i++) {
                px[i] = left + (n == 1 ? cw / 2.0 : cw * i / (double) (n - 1));
                py[i] = top + ch - ch * (values.get(i) / max);
            }

            Path2D line = new Path2D.Double();
            line.moveTo(px[0], py[0]);
            for (int i = 1; i < n; i++) {
                double midX = (px[i - 1] + px[i]) / 2.0;
                line.curveTo(midX, py[i - 1], midX, py[i], px[i], py[i]);
            }

            Path2D area = new Path2D.Double(line);
            area.lineTo(px[n - 1], top + ch);
            area.lineTo(px[0], top + ch);
            area.closePath();

            g2.setPaint(new GradientPaint(0, top, UiTheme.alpha(accent, 90), 0, top + ch, UiTheme.alpha(accent, 5)));
            g2.fill(area);

            g2.setColor(accent);
            g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(line);

            for (int i = 0; i < n; i++) {
                g2.setColor(UiTheme.surface());
                g2.fill(new Ellipse2D.Double(px[i] - 5, py[i] - 5, 10, 10));
                g2.setColor(accent);
                g2.setStroke(new BasicStroke(2.2f));
                g2.draw(new Ellipse2D.Double(px[i] - 5, py[i] - 5, 10, 10));

                if (i < labels.size()) {
                    g2.setColor(UiTheme.textMuted());
                    String l = labels.get(i);
                    g2.drawString(l, (int) (px[i] - g2.getFontMetrics().stringWidth(l) / 2.0), top + ch + 19);
                }
            }

            g2.dispose();
        }
    }

    /**
     * Donut chart with center total label and side legend.
     */
    public static final class DonutChart extends JPanel {
        private List<String> labels = List.of();
        private List<Integer> values = List.of();
        private List<Color> colors = List.of();
        private String centerTitle = "Total";

        public DonutChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(280, 180));
        }

        public void setData(List<String> labels, List<Integer> values, List<Color> colors, String centerTitle) {
            this.labels = new ArrayList<>(labels);
            this.values = new ArrayList<>(values);
            this.colors = new ArrayList<>(colors);
            this.centerTitle = centerTitle;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);

            int W = getWidth(), H = getHeight();
            int size = Math.min(H - 20, Math.min(150, W / 2));
            if (size < 40) { g2.dispose(); return; }
            int x = 14, y = (H - size) / 2;
            int total = values.stream().mapToInt(Integer::intValue).sum();

            float strokeW = size * 0.19f;
            g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            double pad = strokeW / 2.0;

            if (total == 0) {
                g2.setColor(UiTheme.border());
                g2.draw(new Ellipse2D.Double(x + pad, y + pad, size - strokeW, size - strokeW));
            } else {
                double angle = 90;
                for (int i = 0; i < values.size(); i++) {
                    int v = values.get(i);
                    if (v <= 0) continue;
                    double sweep = -(v / (double) total) * 360.0;
                    g2.setColor(colors.get(i % colors.size()));
                    g2.draw(new Arc2D.Double(x + pad, y + pad, size - strokeW, size - strokeW, angle, sweep, Arc2D.OPEN));
                    angle += sweep;
                }
            }

            // Center label
            String num = String.valueOf(total);
            g2.setFont(UiTheme.font(Font.BOLD, 22));
            g2.setColor(UiTheme.textPrimary());
            g2.drawString(num, x + size / 2 - g2.getFontMetrics().stringWidth(num) / 2, y + size / 2 + 3);
            g2.setFont(UiTheme.small());
            g2.setColor(UiTheme.textMuted());
            g2.drawString(centerTitle, x + size / 2 - g2.getFontMetrics().stringWidth(centerTitle) / 2, y + size / 2 + 19);

            // Legend
            int lx = x + size + 24;
            int ly = y + Math.max(8, (size - values.size() * 24) / 2);
            for (int i = 0; i < labels.size(); i++) {
                g2.setColor(colors.get(i % colors.size()));
                g2.fill(new RoundRectangle2D.Float(lx, ly + 2, 10, 10, 4, 4));
                g2.setFont(UiTheme.smallBold());
                g2.setColor(UiTheme.textPrimary());
                String valStr = String.valueOf(values.get(i));
                g2.drawString(labels.get(i), lx + 16, ly + 11);
                g2.setColor(UiTheme.textMuted());
                g2.setFont(UiTheme.small());
                g2.drawString(valStr, Math.min(W - 28, lx + 118), ly + 11);
                ly += 24;
            }

            g2.dispose();
        }
    }

    /**
     * Live animated ECG heartbeat monitor line (for Login Hero & visual polish).
     */
    public static final class EcgPulsePanel extends JPanel {
        private double phase = 0;
        private final Timer timer;
        private final Color color;

        public EcgPulsePanel(Color color) {
            this.color = color;
            setOpaque(false);
            setPreferredSize(new Dimension(320, 72));
            timer = new Timer(32, e -> {
                phase = (phase + 0.025) % 1.0;
                repaint();
            });
            timer.start();
        }

        public void stop() { timer.stop(); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UiTheme.enableQuality(g2);
            int w = getWidth(), h = getHeight();
            double mid = h / 2.0;
            double amp = h * 0.42;

            // Subtle baseline
            g2.setColor(UiTheme.alpha(color, 35));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(0, (int) mid, w, (int) mid);

            Path2D p = new Path2D.Double();
            int steps = Math.max(80, w / 2);
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                double wave = ecgValue((t * 2.0 + phase) % 1.0);
                double x = t * w;
                double y = mid - wave * amp;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }

            // Soft glow stroke
            g2.setColor(UiTheme.alpha(color, 55));
            g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(p);

            // Crisp pulse stroke
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(p);

            // Glowing sweep head
            double headX = phase * w;
            double headY = mid - ecgValue((phase * 2.0 + phase) % 1.0) * amp;
            g2.setColor(UiTheme.alpha(Color.WHITE, 210));
            g2.fill(new Ellipse2D.Double(headX - 3.5, headY - 3.5, 7, 7));

            g2.dispose();
        }

        private double ecgValue(double x) {
            if (x > 0.12 && x < 0.20) return 0.18 * Math.sin((x - 0.12) / 0.08 * Math.PI);
            if (x > 0.26 && x < 0.29) return -0.22 * Math.sin((x - 0.26) / 0.03 * Math.PI);
            if (x > 0.29 && x < 0.34) return 1.0 * Math.sin((x - 0.29) / 0.05 * Math.PI);
            if (x > 0.34 && x < 0.38) return -0.45 * Math.sin((x - 0.34) / 0.04 * Math.PI);
            if (x > 0.46 && x < 0.58) return 0.28 * Math.sin((x - 0.46) / 0.12 * Math.PI);
            return 0;
        }
    }
}
