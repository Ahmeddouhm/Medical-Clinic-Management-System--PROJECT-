package com.clinic;

import com.clinic.ui.ClinicAppController;
import com.clinic.ui.ClinicMainFrame;
import com.clinic.ui.ThemeManager;
import com.clinic.ui.UiComponents;

import javax.swing.SwingUtilities;

/**
 * Application entry point launching the Medical Clinic Management System GUI.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ThemeManager.applyDefaultTheme();

        SwingUtilities.invokeLater(() -> {
            try {
                ClinicAppController controller = new ClinicAppController();
                new ClinicMainFrame(controller).setVisible(true);
            } catch (Exception ex) {
                UiComponents.showError(null,
                        "Could not connect to PostgreSQL:\n" + ex.getMessage());
            }
        });
    }
}
