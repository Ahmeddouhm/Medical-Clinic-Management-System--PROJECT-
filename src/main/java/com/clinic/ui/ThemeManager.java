package com.clinic.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Single Responsibility Principle (SRP): manages FlatLaf Look &amp; Feel setup and light/dark switching,
 * keeping theme mechanics out of {@link ClinicMainFrame}.
 */
public final class ThemeManager {

    private boolean darkTheme = false;

    public static void applyDefaultTheme() {
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
    }

    public void toggleTheme(JFrame frame) {
        darkTheme = !darkTheme;
        if (darkTheme) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        FlatLaf.updateUI();
        SwingUtilities.updateComponentTreeUI(frame);
    }
}

