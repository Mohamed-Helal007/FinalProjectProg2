package com.hospital.ui;

import java.awt.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Dual-mode design system supporting Obsidian Clinical Dark & Porcelain Medical Light.
 */
public final class UiTheme {

    public enum Mode { DARK, LIGHT }

    private static Mode mode = Mode.LIGHT;
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    // Font family selection
    public static final String FONT_FAMILY = resolveFontFamily();

    private UiTheme() {}

    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Display", "Roboto", "SansSerif"};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String p : preferred) {
            for (String a : available) {
                if (a.equalsIgnoreCase(p)) return a;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Mode getMode() { return mode; }
    public static boolean isDark() { return mode == Mode.DARK; }

    public static void toggle() {
        setMode(mode == Mode.DARK ? Mode.LIGHT : Mode.DARK);
    }

    public static void setMode(Mode newMode) {
        if (mode != newMode) {
            mode = newMode;
            for (Runnable r : listeners) r.run();
        }
    }

    public static void onThemeChange(Runnable r) { listeners.add(r); }

    // Palette tokens
    public static Color bg() { return isDark() ? new Color(0x0B1120) : new Color(0xF1F5F9); }
    public static Color sidebarBg() { return isDark() ? new Color(0x080D1A) : new Color(0x0F172A); }
    public static Color topbarBg() { return isDark() ? new Color(0x0E1629) : new Color(0xFFFFFF); }
    public static Color surface() { return isDark() ? new Color(0x111A2E) : new Color(0xFFFFFF); }
    public static Color surfaceAlt() { return isDark() ? new Color(0x16223A) : new Color(0xF8FAFC); }
    public static Color surfaceHover() { return isDark() ? new Color(0x1C2B47) : new Color(0xEFF6FF); }
    public static Color inputBg() { return isDark() ? new Color(0x0D1526) : new Color(0xF8FAFC); }
    public static Color border() { return isDark() ? new Color(0x22304D) : new Color(0xE2E8F0); }
    public static Color borderSoft() { return isDark() ? new Color(0x1A2540) : new Color(0xEEF2F7); }

    public static Color textPrimary() { return isDark() ? new Color(0xF1F5F9) : new Color(0x0F172A); }
    public static Color textSecondary() { return isDark() ? new Color(0x94A3B8) : new Color(0x475569); }
    public static Color textMuted() { return isDark() ? new Color(0x64748B) : new Color(0x94A3B8); }

    // Brand accents
    public static Color primary() { return isDark() ? new Color(0x14B8A6) : new Color(0x0D9488); } // Medical Teal
    public static Color primaryHover() { return isDark() ? new Color(0x2DD4BF) : new Color(0x0F766E); }
    public static Color primaryDark() { return new Color(0x0D9488); }
    public static Color cyan() { return new Color(0x06B6D4); }
    public static Color indigo() { return new Color(0x6366F1); }
    public static Color violet() { return new Color(0x8B5CF6); }
    public static Color emerald() { return new Color(0x10B981); }
    public static Color amber() { return new Color(0xF59E0B); }
    public static Color rose() { return new Color(0xF43F5E); }
    public static Color sky() { return new Color(0x0EA5E9); }

    public static Color shadowColor() {
        return isDark() ? new Color(0, 0, 0, 90) : new Color(15, 23, 42, 18);
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color blend(Color c1, Color c2, double ratio) {
        double r = Math.max(0, Math.min(1, ratio));
        return new Color(
                (int) (c1.getRed() * (1 - r) + c2.getRed() * r),
                (int) (c1.getGreen() * (1 - r) + c2.getGreen() * r),
                (int) (c1.getBlue() * (1 - r) + c2.getBlue() * r)
        );
    }

    // Typography helpers
    public static Font font(int style, float size) {
        return new Font(FONT_FAMILY, style, Math.round(size));
    }

    public static Font title() { return font(Font.BOLD, 22); }
    public static Font h1() { return font(Font.BOLD, 18); }
    public static Font h2() { return font(Font.BOLD, 15); }
    public static Font h3() { return font(Font.BOLD, 13); }
    public static Font body() { return font(Font.PLAIN, 13); }
    public static Font bodyBold() { return font(Font.BOLD, 13); }
    public static Font small() { return font(Font.PLAIN, 11.5f); }
    public static Font smallBold() { return font(Font.BOLD, 11.5f); }
    public static Font micro() { return font(Font.BOLD, 10); }
    public static Font kpi() { return font(Font.BOLD, 26); }

    public static void enableQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static Color statusColor(String status) {
        if (status == null) return textMuted();
        return switch (status.toUpperCase()) {
            case "ACTIVE", "COMPLETED", "PAID", "DISPENSED", "IN_STOCK", "SUCCESS", "SYSTEM_BOOT" -> emerald();
            case "BOOKED", "REQUESTED", "NORMAL", "RECEPTIONIST", "INFO" -> sky();
            case "CHECKED_IN", "CALLED", "DOCTOR", "PATIENT_CALLED" -> cyan();
            case "IN_PROGRESS", "IN_CONSULTATION", "ADMINISTRATOR", "PHARMACIST" -> indigo();
            case "HIGH", "PARTIALLY_PAID", "PARTIALLY_DISPENSED", "LOW_STOCK", "WARNING", "ACCOUNTANT", "STRATEGY_CHANGED" -> amber();
            case "URGENT", "CANCELLED", "NO_SHOW", "NO_RESPONSE", "UNPAID", "OUT_OF_STOCK", "INACTIVE", "ERROR" -> rose();
            default -> primary();
        };
    }

    public static String prettyEnum(String raw) {
        if (raw == null || raw.isBlank()) return "-";
        String[] parts = raw.replace('_', ' ').toLowerCase().split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }
}
