package com.clinic.ui;

import com.clinic.model.Patient;
import com.clinic.observer.ClinicObserver;
import com.clinic.singleton.PatientDatabaseManager;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.time.LocalDate;
import java.util.List;

/**
 * Patient management panel backed by {@link PatientDatabaseManager} Singleton.
 */
public class PatientsPanel extends JPanel implements ClinicObserver {

    private final ClinicAppController controller;
    private final JTextField searchField = new JTextField(22);
    private final DefaultTableModel tableModel = UiComponents.readOnlyTableModel(
            "ID", "Full Name", "Date of Birth", "Age", "Gender", "Phone", "Email", "Blood Type", "Allergies"
    );
    private final JTable table = UiComponents.createStyledTable(tableModel);

    public PatientsPanel(ClinicAppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        buildUi();
        controller.addObserver(this);
        refresh();
    }

    @Override
    public void onClinicDataChanged() {
        refresh();
    }

    private void buildUi() {
        JPanel toolbar = UiComponents.createCardPanel(10);
        JPanel leftSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftSearch.setOpaque(false);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Search by name, phone, or email...");
        JButton searchBtn = UiComponents.secondaryButton("Search");
        JButton resetBtn = UiComponents.secondaryButton("Show All");

        searchBtn.addActionListener(e -> refreshWithQuery(searchField.getText()));
        searchField.addActionListener(e -> refreshWithQuery(searchField.getText()));
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });

        leftSearch.add(searchField);
        leftSearch.add(searchBtn);
        leftSearch.add(resetBtn);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        JButton addBtn = UiComponents.primaryButton("+ Register Patient");
        JButton editBtn = UiComponents.secondaryButton("Edit Selected");
        JButton deleteBtn = UiComponents.dangerButton("Delete");

        addBtn.addActionListener(e -> openPatientDialog(null));
        editBtn.addActionListener(e -> onEditSelected());
        deleteBtn.addActionListener(e -> onDeleteSelected());

        rightActions.add(addBtn);
        rightActions.add(editBtn);
        rightActions.add(deleteBtn);

        toolbar.add(leftSearch, BorderLayout.WEST);
        toolbar.add(rightActions, BorderLayout.EAST);

        add(toolbar, BorderLayout.NORTH);
        add(UiComponents.wrapTable(table), BorderLayout.CENTER);
    }

    public void refresh() {
        refreshWithQuery(searchField.getText());
    }

    public void searchFromHeader(String query) {
        searchField.setText(query == null ? "" : query.trim());
        refreshWithQuery(searchField.getText());
    }

    private void refreshWithQuery(String query) {
        List<Patient> list = PatientDatabaseManager.getInstance().searchPatients(query);
        tableModel.setRowCount(0);
        for (Patient p : list) {
            tableModel.addRow(new Object[]{
                    p.getId(),
                    p.getFullName(),
                    p.getDateOfBirth(),
                    p.getAge(),
                    p.getGender(),
                    p.getPhone(),
                    p.getEmail(),
                    p.getBloodType(),
                    p.getAllergies()
            });
        }
    }

    private Long getSelectedPatientId() {
        return UiComponents.getSelectedRowId(this, table, tableModel, "patient");
    }

    private void onEditSelected() {
        Long id = getSelectedPatientId();
        if (id == null) {
            return;
        }
        Patient found = PatientDatabaseManager.getInstance().getPatientById(id).orElse(null);
        if (found != null) {
            openPatientDialog(found);
        } else {
            UiComponents.showError(this, "Patient no longer exists.");
        }
    }

    private void onDeleteSelected() {
        Long id = getSelectedPatientId();
        if (id == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete selected patient and all their appointments/records?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                PatientDatabaseManager.getInstance().deletePatient(id);
                controller.notifyObservers();
            } catch (Exception ex) {
                UiComponents.showError(this, ex.getMessage());
            }
        }
    }

    private void openPatientDialog(Patient existing) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, existing == null ? "Register New Patient" : "Edit Patient", true);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JTextField nameField = new JTextField(existing != null ? existing.getFullName() : "", 22);
        JTextField dobField = new JTextField(existing != null ? existing.getDateOfBirth().toString() : "1990-01-01", 14);
        JComboBox<String> genderBox = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        genderBox.setEditable(true);
        if (existing != null) {
            genderBox.setSelectedItem(existing.getGender());
        }
        JTextField phoneField = new JTextField(existing != null ? existing.getPhone() : "", 18);
        JTextField emailField = new JTextField(existing != null ? existing.getEmail() : "", 22);
        JTextField addressField = new JTextField(existing != null ? existing.getAddress() : "", 22);
        JComboBox<String> bloodBox = new JComboBox<>(new String[]{"", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"});
        bloodBox.setEditable(true);
        if (existing != null) {
            bloodBox.setSelectedItem(existing.getBloodType());
        }
        JTextField allergiesField = new JTextField(existing != null ? existing.getAllergies() : "None", 22);

        JPanel form = UiComponents.buildFormGrid(new Object[][]{
                {"Full Name*:", nameField},
                {"Birth Date (YYYY-MM-DD)*:", dobField},
                {"Gender*:", genderBox},
                {"Phone*:", phoneField},
                {"Email:", emailField},
                {"Address:", addressField},
                {"Blood Type:", bloodBox},
                {"Allergies:", allergiesField}
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton saveBtn = UiComponents.primaryButton(existing == null ? "Register Patient" : "Save Changes");
        JButton cancelBtn = UiComponents.secondaryButton("Cancel");

        saveBtn.addActionListener(e -> {
            try {
                LocalDate dob = LocalDate.parse(dobField.getText().trim());
                String blood = bloodBox.getSelectedItem() == null ? "" : bloodBox.getSelectedItem().toString();
                Patient patient = new Patient(
                        existing != null ? existing.getId() : null,
                        nameField.getText(),
                        dob,
                        String.valueOf(genderBox.getSelectedItem()),
                        phoneField.getText(),
                        emailField.getText(),
                        addressField.getText(),
                        blood,
                        allergiesField.getText()
                );
                if (existing == null) {
                    PatientDatabaseManager.getInstance().registerPatient(patient);
                } else {
                    PatientDatabaseManager.getInstance().updatePatient(patient);
                }
                controller.notifyObservers();
                dialog.dispose();
            } catch (Exception ex) {
                UiComponents.showError(dialog, "Invalid patient input:\n" + ex.getMessage());
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}

