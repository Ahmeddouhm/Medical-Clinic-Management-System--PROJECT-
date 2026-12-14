package com.clinic.ui;

import com.clinic.adapter.ExternalLabReport;
import com.clinic.adapter.ExternalLabReportAdapter;
import com.clinic.decorator.ConfidentialRecordDecorator;
import com.clinic.decorator.UrgentRecordDecorator;
import com.clinic.factory.MedicalRecordFactory;
import com.clinic.factory.MedicalRecordRequest;
import com.clinic.model.Doctor;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.Patient;
import com.clinic.observer.ClinicObserver;
import com.clinic.persistence.ClinicRepository;
import com.clinic.singleton.PatientDatabaseManager;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Medical records panel powered by {@link MedicalRecordFactory} for creating and viewing
 * Patient History, Prescription, and Lab Result records.
 */
public class MedicalRecordsPanel extends JPanel implements ClinicObserver {

    private final ClinicAppController controller;
    private final JComboBox<Object> patientFilterBox = new JComboBox<>();
    private final JComboBox<Object> typeFilterBox = new JComboBox<>();

    private final DefaultTableModel tableModel = UiComponents.readOnlyTableModel(
            "ID", "Date", "Type", "Patient", "Title", "Highlight"
    );
    private final JTable table = UiComponents.createStyledTable(tableModel);
    private final JTextArea detailArea = new JTextArea();
    private final JCheckBox urgentDecoratorCheck = new JCheckBox("Urgent Flag");
    private final JCheckBox confidentialDecoratorCheck = new JCheckBox("Confidential View");
    private List<MedicalRecord> displayedRecords = new ArrayList<>();
    private boolean refreshing = false;

    public MedicalRecordsPanel(ClinicAppController controller) {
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
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        typeFilterBox.addItem("All Types");
        for (MedicalRecordType type : MedicalRecordType.values()) {
            typeFilterBox.addItem(type);
        }
        patientFilterBox.addActionListener(e -> {
            if (!refreshing) {
                reloadTableOnly();
            }
        });
        typeFilterBox.addActionListener(e -> {
            if (!refreshing) {
                reloadTableOnly();
            }
        });

        left.add(new JLabel("Patient:"));
        left.add(patientFilterBox);
        left.add(new JLabel("Record Type:"));
        left.add(typeFilterBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton importLabBtn = UiComponents.secondaryButton("Import External Lab (Adapter)");
        JButton createBtn = UiComponents.primaryButton("+ Create Medical Record (Factory)");
        JButton deleteBtn = UiComponents.dangerButton("Delete Selected");
        importLabBtn.addActionListener(e -> openImportExternalLabDialog());
        createBtn.addActionListener(e -> openCreateRecordDialog());
        deleteBtn.addActionListener(e -> onDeleteSelected());
        right.add(importLabBtn);
        right.add(createBtn);
        right.add(deleteBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel detailCard = UiComponents.createCardPanel(12);
        JPanel detailHeader = new JPanel(new BorderLayout());
        detailHeader.setOpaque(false);
        detailHeader.add(UiComponents.sectionTitle("Clinical Record Details"), BorderLayout.WEST);

        JPanel decoratorToggles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        decoratorToggles.setOpaque(false);
        urgentDecoratorCheck.addActionListener(e -> showSelectedDetails());
        confidentialDecoratorCheck.addActionListener(e -> showSelectedDetails());
        decoratorToggles.add(urgentDecoratorCheck);
        decoratorToggles.add(confidentialDecoratorCheck);
        detailHeader.add(decoratorToggles, BorderLayout.EAST);

        detailCard.add(detailHeader, BorderLayout.NORTH);
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        detailArea.setBorder(new EmptyBorder(8, 8, 8, 8));
        detailCard.add(new JScrollPane(detailArea), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedDetails();
            }
        });

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, UiComponents.wrapTable(table), detailCard);
        split.setResizeWeight(0.62);

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    public void refresh() {
        refreshing = true;
        try {
            Object prevPatient = patientFilterBox.getSelectedItem();
            Long prevId = (prevPatient instanceof Patient) ? ((Patient) prevPatient).getId() : null;

            patientFilterBox.removeAllItems();
            patientFilterBox.addItem("All Patients");
            for (Patient p : PatientDatabaseManager.getInstance().getAllPatients()) {
                patientFilterBox.addItem(p);
            }
            if (prevId != null) {
                for (int i = 1; i < patientFilterBox.getItemCount(); i++) {
                    Patient item = (Patient) patientFilterBox.getItemAt(i);
                    if (item.getId().equals(prevId)) {
                        patientFilterBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            refreshing = false;
        }
        reloadTableOnly();
    }

    private void reloadTableOnly() {
        ClinicRepository repo = controller.getActiveRepository();
        Object selectedPatient = patientFilterBox.getSelectedItem();
        Object selectedType = typeFilterBox.getSelectedItem();

        List<MedicalRecord> records;
        if (selectedPatient instanceof Patient) {
            records = repo.findMedicalRecordsByPatient(((Patient) selectedPatient).getId());
        } else {
            records = repo.findAllMedicalRecords();
        }

        if (selectedType instanceof MedicalRecordType) {
            MedicalRecordType targetType = (MedicalRecordType) selectedType;
            List<MedicalRecord> filtered = new ArrayList<>();
            for (MedicalRecord r : records) {
                if (r.getRecordType() == targetType) {
                    filtered.add(r);
                }
            }
            records = filtered;
        }
        displayedRecords = records;

        Map<Long, String> patientNames = new HashMap<>();
        for (Patient p : PatientDatabaseManager.getInstance().getAllPatients()) {
            patientNames.put(p.getId(), p.getFullName());
        }

        tableModel.setRowCount(0);
        for (MedicalRecord r : displayedRecords) {
            tableModel.addRow(new Object[]{
                    r.getId(),
                    r.getRecordDate(),
                    r.getRecordType().getDisplayName(),
                    patientNames.getOrDefault(r.getPatientId(), "#" + r.getPatientId()),
                    r.getTitle(),
                    r.getHighlightLine()
            });
        }
        detailArea.setText(displayedRecords.isEmpty()
                ? "No medical records match the current filter."
                : "Select a record row to inspect its full clinical details.");
    }

    private void showSelectedDetails() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < displayedRecords.size()) {
            MedicalRecord record = displayedRecords.get(modelRow);
            if (confidentialDecoratorCheck.isSelected()) {
                record = new ConfidentialRecordDecorator(record);
            }
            if (urgentDecoratorCheck.isSelected()) {
                record = new UrgentRecordDecorator(record);
            }
            detailArea.setText(record.formatDetails());
        }
    }

    private void onDeleteSelected() {
        Long id = UiComponents.getSelectedRowId(this, table, tableModel, "medical record");
        if (id == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete this medical record?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                controller.getActiveRepository().deleteMedicalRecord(id);
                controller.notifyObservers();
            } catch (Exception ex) {
                UiComponents.showError(this, ex.getMessage());
            }
        }
    }

    private void openCreateRecordDialog() {
        List<Patient> patients = PatientDatabaseManager.getInstance().getAllPatients();
        if (patients.isEmpty()) {
            UiComponents.showError(this, "Register at least one patient before creating a medical record.");
            return;
        }
        List<Doctor> doctors = controller.getActiveRepository().findAllDoctors();

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Create Medical Record via MedicalRecordFactory", true);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JComboBox<MedicalRecordType> typeBox = new JComboBox<>(MedicalRecordType.values());
        JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
        JComboBox<Doctor> doctorBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
        JTextField titleField = new JTextField(24);
        JTextField dateField = new JTextField(LocalDate.now().toString(), 12);
        JTextArea summaryArea = new JTextArea(3, 24);
        summaryArea.setLineWrap(true);
        summaryArea.setWrapStyleWord(true);

        // Subtype-specific inputs
        JTextField diagnosisField = new JTextField(24);
        JTextField pastCondField = new JTextField(24);
        JTextField familyHistField = new JTextField(24);

        JTextField medNameField = new JTextField(20);
        JTextField dosageField = new JTextField(14);
        JTextField freqField = new JTextField(14);
        JTextField durationField = new JTextField("14", 6);
        JTextField instructionsField = new JTextField(24);

        JTextField testNameField = new JTextField(20);
        JTextField testValueField = new JTextField(12);
        JTextField unitField = new JTextField(10);
        JTextField refRangeField = new JTextField(16);
        JCheckBox abnormalCheck = new JCheckBox("Flag as Abnormal");

        CardLayout subtypeLayout = new CardLayout();
        JPanel subtypeCards = new JPanel(subtypeLayout);
        subtypeCards.add(UiComponents.buildFormGrid(new Object[][]{
                {"Diagnosis*:", diagnosisField},
                {"Past Conditions:", pastCondField},
                {"Family History:", familyHistField}
        }), MedicalRecordType.PATIENT_HISTORY.name());

        subtypeCards.add(UiComponents.buildFormGrid(new Object[][]{
                {"Medication Name*:", medNameField},
                {"Dosage* (e.g. 500 mg):", dosageField},
                {"Frequency* (e.g. Twice daily):", freqField},
                {"Duration (days)*:", durationField},
                {"Instructions:", instructionsField}
        }), MedicalRecordType.PRESCRIPTION.name());

        subtypeCards.add(UiComponents.buildFormGrid(new Object[][]{
                {"Test Name*:", testNameField},
                {"Measured Value*:", testValueField},
                {"Unit (e.g. mg/dL):", unitField},
                {"Reference Range:", refRangeField},
                {"Status:", abnormalCheck}
        }), MedicalRecordType.LAB_RESULT.name());

        typeBox.addActionListener(e -> {
            MedicalRecordType selected = (MedicalRecordType) typeBox.getSelectedItem();
            if (selected != null) {
                subtypeLayout.show(subtypeCards, selected.name());
                dialog.pack();
            }
        });

        JPanel commonPanel = UiComponents.buildFormGrid(new Object[][]{
                {"Record Type*:", typeBox},
                {"Patient*:", patientBox},
                {"Doctor:", doctorBox},
                {"Title*:", titleField},
                {"Record Date (YYYY-MM-DD)*:", dateField},
                {"Clinical Summary:", new JScrollPane(summaryArea)}
        });

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.add(commonPanel, BorderLayout.NORTH);
        body.add(subtypeCards, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton createBtn = UiComponents.primaryButton("Create Record");
        JButton cancelBtn = UiComponents.secondaryButton("Cancel");

        createBtn.addActionListener(e -> {
            try {
                MedicalRecordType type = (MedicalRecordType) typeBox.getSelectedItem();
                Patient patient = (Patient) patientBox.getSelectedItem();
                Doctor doctor = (Doctor) doctorBox.getSelectedItem();
                LocalDate date = LocalDate.parse(dateField.getText().trim());

                MedicalRecordRequest request = new MedicalRecordRequest()
                        .patientId(patient.getId())
                        .doctorId(doctor != null ? doctor.getId() : null)
                        .recordType(type)
                        .title(titleField.getText())
                        .recordDate(date)
                        .summary(summaryArea.getText());

                if (type == MedicalRecordType.PATIENT_HISTORY) {
                    request.diagnosis(diagnosisField.getText())
                            .pastConditions(pastCondField.getText())
                            .familyHistory(familyHistField.getText());
                } else if (type == MedicalRecordType.PRESCRIPTION) {
                    request.medicationName(medNameField.getText())
                            .dosage(dosageField.getText())
                            .frequency(freqField.getText())
                            .durationDays(Integer.parseInt(durationField.getText().trim()))
                            .instructions(instructionsField.getText());
                } else if (type == MedicalRecordType.LAB_RESULT) {
                    request.testName(testNameField.getText())
                            .testValue(testValueField.getText())
                            .unit(unitField.getText())
                            .referenceRange(refRangeField.getText())
                            .abnormal(abnormalCheck.isSelected());
                }

                MedicalRecord record = MedicalRecordFactory.createRecord(request);
                controller.getActiveRepository().saveMedicalRecord(record);
                controller.notifyObservers();
                dialog.dispose();
            } catch (Exception ex) {
                UiComponents.showError(dialog, "Could not create medical record:\n" + ex.getMessage());
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        buttons.add(cancelBtn);
        buttons.add(createBtn);

        root.add(body, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void openImportExternalLabDialog() {
        List<Patient> patients = PatientDatabaseManager.getInstance().getAllPatients();
        if (patients.isEmpty()) {
            UiComponents.showError(this, "Register at least one patient before importing a lab report.");
            return;
        }
        List<Doctor> doctors = controller.getActiveRepository().findAllDoctors();

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Import External Lab Report (Adapter Pattern)", true);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(new Patient[0]));
        JComboBox<Doctor> doctorBox = new JComboBox<>(doctors.toArray(new Doctor[0]));
        JTextField codeField = new JTextField("HBA1C", 12);
        JTextField analyteField = new JTextField("Hemoglobin A1c", 20);
        JTextField readingField = new JTextField("6.8", 10);
        JTextField unitField = new JTextField("%", 8);
        JTextField rangeField = new JTextField("4.0 - 5.6 %", 14);
        JTextField dateField = new JTextField(LocalDate.now().toString(), 12);
        JTextField notesField = new JTextField("Imported from external diagnostic lab", 22);
        JCheckBox flaggedCheck = new JCheckBox("Flagged Abnormal", true);

        JPanel form = UiComponents.buildFormGrid(new Object[][]{
                {"Patient*:", patientBox},
                {"Doctor:", doctorBox},
                {"External Test Code*:", codeField},
                {"Analyte Name*:", analyteField},
                {"Numeric Reading*:", readingField},
                {"Unit:", unitField},
                {"Normal Range:", rangeField},
                {"Report Date (YYYY-MM-DD)*:", dateField},
                {"External Notes:", notesField},
                {"Status:", flaggedCheck}
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton importBtn = UiComponents.primaryButton("Adapt & Save");
        JButton cancelBtn = UiComponents.secondaryButton("Cancel");

        importBtn.addActionListener(e -> {
            try {
                Patient patient = (Patient) patientBox.getSelectedItem();
                Doctor doctor = (Doctor) doctorBox.getSelectedItem();
                ExternalLabReport externalReport = new ExternalLabReport(
                        codeField.getText().trim(),
                        analyteField.getText().trim(),
                        Double.parseDouble(readingField.getText().trim()),
                        unitField.getText().trim(),
                        rangeField.getText().trim(),
                        flaggedCheck.isSelected(),
                        dateField.getText().trim(),
                        notesField.getText().trim()
                );
                MedicalRecord adapted = new ExternalLabReportAdapter(
                        patient.getId(),
                        doctor != null ? doctor.getId() : null,
                        externalReport
                );
                controller.getActiveRepository().saveMedicalRecord(adapted);
                controller.notifyObservers();
                dialog.dispose();
            } catch (Exception ex) {
                UiComponents.showError(dialog, "Could not import external lab report:\n" + ex.getMessage());
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        buttons.add(cancelBtn);
        buttons.add(importBtn);

        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}

