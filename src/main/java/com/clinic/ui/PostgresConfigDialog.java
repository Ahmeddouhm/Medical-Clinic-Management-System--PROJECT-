package com.clinic.ui;

import com.clinic.persistence.DatabaseConfig;
import com.clinic.persistence.DatabaseConnectionManager;
import com.clinic.persistence.PostgresClinicRepository;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;

/**
 * Modal dialog allowing the user to configure, test, and connect their PostgreSQL database.
 */
public class PostgresConfigDialog extends JDialog {

    private final ClinicAppController controller;
    private final JTextField hostField;
    private final JTextField portField;
    private final JTextField dbNameField;
    private final JTextField userField;
    private final JPasswordField passwordField;
    private final JCheckBox autoSchemaCheck;
    private final JCheckBox seedDataCheck;
    private final JLabel statusLabel;
    private JButton testBtn;
    private JButton connectBtn;

    public PostgresConfigDialog(Frame owner, ClinicAppController controller) {
        super(owner, "PostgreSQL Database Connection", true);
        this.controller = controller;

        DatabaseConfig cfg = controller.getCurrentConfig();
        this.hostField = new JTextField(cfg.getHost(), 20);
        this.portField = new JTextField(String.valueOf(cfg.getPort()), 8);
        this.dbNameField = new JTextField(cfg.getDatabaseName(), 20);
        this.userField = new JTextField(cfg.getUsername(), 20);
        this.passwordField = new JPasswordField(cfg.getPassword(), 20);
        this.autoSchemaCheck = new JCheckBox("Auto-create database & tables (schema.sql)", true);
        this.seedDataCheck = new JCheckBox("Seed sample clinic data if database is empty", true);
        this.statusLabel = UiComponents.mutedLabel("Enter your PostgreSQL credentials to connect.");

        buildLayout();
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JPanel form = UiComponents.buildFormGrid(new Object[][]{
                {"Host:", hostField},
                {"Port:", portField},
                {"Database Name:", dbNameField},
                {"Username:", userField},
                {"Password:", passwordField}
        });

        JPanel options = new JPanel(new BorderLayout(4, 6));
        options.add(autoSchemaCheck, BorderLayout.NORTH);
        options.add(seedDataCheck, BorderLayout.CENTER);
        options.add(statusLabel, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.add(form, BorderLayout.CENTER);
        center.add(options, BorderLayout.SOUTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        testBtn = UiComponents.secondaryButton("Test Connection");
        JButton memoryBtn = UiComponents.secondaryButton("Use In-Memory Mode");
        connectBtn = UiComponents.primaryButton("Connect & Save");
        JButton cancelBtn = UiComponents.secondaryButton("Close");

        testBtn.addActionListener(e -> onTestConnection());
        memoryBtn.addActionListener(e -> {
            controller.switchToInMemory();
            dispose();
        });
        connectBtn.addActionListener(e -> onConnectAndSave());
        cancelBtn.addActionListener(e -> dispose());

        buttons.add(memoryBtn);
        buttons.add(testBtn);
        buttons.add(connectBtn);
        buttons.add(cancelBtn);

        root.add(center, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private DatabaseConfig readConfigFromForm() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port <= 0 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 1 and 65535.");
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Port must be a valid number (e.g. 5432).");
        }
        return new DatabaseConfig(
                hostField.getText(),
                port,
                dbNameField.getText(),
                userField.getText(),
                new String(passwordField.getPassword())
        );
    }

    private void setBusy(boolean busy, String message) {
        testBtn.setEnabled(!busy);
        connectBtn.setEnabled(!busy);
        if (message != null) {
            statusLabel.setForeground(UiComponents.ACCENT_BLUE);
            statusLabel.setText(message);
        }
    }

    private void onTestConnection() {
        final DatabaseConfig cfg;
        try {
            cfg = readConfigFromForm();
        } catch (Exception ex) {
            statusLabel.setForeground(UiComponents.ACCENT_RED);
            statusLabel.setText("Invalid input: " + ex.getMessage());
            return;
        }
        setBusy(true, "Testing connection to " + cfg.toJdbcUrl() + "...");
        new SwingWorker<DatabaseConnectionManager.TestResult, Void>() {
            @Override
            protected DatabaseConnectionManager.TestResult doInBackground() throws Exception {
                return new DatabaseConnectionManager(cfg).testServerAndDatabase();
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    DatabaseConnectionManager.TestResult result = get();
                    statusLabel.setForeground(result.schemaReady()
                            ? UiComponents.ACCENT_TEAL
                            : UiComponents.ACCENT_AMBER);
                    statusLabel.setText(result.message());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setForeground(UiComponents.ACCENT_RED);
                    statusLabel.setText("Failed: " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void onConnectAndSave() {
        final DatabaseConfig cfg;
        try {
            cfg = readConfigFromForm();
        } catch (Exception ex) {
            statusLabel.setForeground(UiComponents.ACCENT_RED);
            statusLabel.setText("Invalid input: " + ex.getMessage());
            return;
        }
        boolean autoSchema = autoSchemaCheck.isSelected();
        boolean seedIfEmpty = seedDataCheck.isSelected();
        setBusy(true, "Connecting to PostgreSQL...");

        new SwingWorker<PostgresClinicRepository, Void>() {
            @Override
            protected PostgresClinicRepository doInBackground() throws Exception {
                return controller.preparePostgresRepository(cfg, autoSchema, seedIfEmpty, true);
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    PostgresClinicRepository pgRepo = get();
                    controller.activatePostgres(cfg, pgRepo);
                    UiComponents.showInfo(PostgresConfigDialog.this, "PostgreSQL Connected",
                            "Connected to " + cfg.toJdbcUrl() + "\nSettings saved to config/db.properties.");
                    dispose();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setForeground(UiComponents.ACCENT_RED);
                    statusLabel.setText("Connection error: " + cause.getMessage());
                    UiComponents.showError(PostgresConfigDialog.this,
                            "Could not connect to PostgreSQL:\n" + cause.getMessage());
                }
            }
        }.execute();
    }
}
