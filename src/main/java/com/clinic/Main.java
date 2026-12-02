package com.clinic;

import com.clinic.persistence.PostgresClinicRepository;
import com.clinic.ui.ClinicAppController;
import com.clinic.ui.ClinicMainFrame;
import com.clinic.ui.ThemeManager;
import com.clinic.ui.UiComponents;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Application entry point launching the Medical Clinic Management System GUI.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ThemeManager.applyDefaultTheme();

        SwingUtilities.invokeLater(() -> {
            ClinicAppController controller = new ClinicAppController();
            ClinicMainFrame frame = new ClinicMainFrame(controller);
            frame.setVisible(true);

            new SwingWorker<PostgresClinicRepository, Void>() {
                @Override
                protected PostgresClinicRepository doInBackground() throws Exception {
                    return controller.prepareAutoConnectIfConfigured();
                }

                @Override
                protected void done() {
                    try {
                        PostgresClinicRepository pgRepo = get();
                        if (pgRepo != null) {
                            controller.activatePostgres(controller.getCurrentConfig(), pgRepo);
                        }
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        UiComponents.showError(frame,
                                "Saved PostgreSQL connection failed (running in In-Memory Mode):\n"
                                        + cause.getMessage()
                                        + "\n\nClick 'PostgreSQL Settings' in the top-right to update credentials.");
                    }
                }
            }.execute();
        });
    }
}
