package com.hospital.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Main entry point for CareFlow — Smart Hospital Management System GUI.
 * Leaves the provided backend code and archive 100% unmodified.
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Clean base UI defaults matching CareFlow typography
        Font base = UiTheme.body();
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", UiTheme.smallBold());
        UIManager.put("TabbedPane.font", UiTheme.smallBold());
        UIManager.put("ToolTip.font", UiTheme.small());
        UIManager.put("ToolTip.background", new Color(0x0F172A));
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));

        SwingUtilities.invokeLater(() -> {
            try {
                AppContext ctx = new AppContext();
                LoginFrame login = new LoginFrame(ctx);
                login.setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Failed to start CareFlow:\n" + ex.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
