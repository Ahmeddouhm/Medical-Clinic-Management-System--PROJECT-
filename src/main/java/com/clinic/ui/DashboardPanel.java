package com.clinic.ui;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.MedicalRecord;
import com.clinic.model.Patient;
import com.clinic.persistence.ClinicRepository;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Clinic overview dashboard showing KPI metrics, quick actions, and recent activity.
 */
public class DashboardPanel extends JPanel {

    private final ClinicAppController controller;
    private final Consumer<String> navigator;

    private final JLabel patientsCountLabel = new JLabel("0");
    private final JLabel doctorsCountLabel = new JLabel("0");
    private final JLabel scheduledCountLabel = new JLabel("0");
    private final JLabel recordsCountLabel = new JLabel("0");

    private final DefaultTableModel upcomingModel = UiComponents.readOnlyTableModel(
            "Date", "Time", "Patient", "Doctor", "Status", "Reason"
    );
    private final DefaultTableModel recentRecordsModel = UiComponents.readOnlyTableModel(
            "Date", "Type", "Patient", "Title", "Highlight"
    );

    public DashboardPanel(ClinicAppController controller, Consumer<String> navigator) {
        this.controller = controller;
        this.navigator = navigator;
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        buildUi();
        refresh();
    }

    private void buildUi() {
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.add(UiComponents.createKpiCard("Registered Patients", patientsCountLabel, UiComponents.ACCENT_TEAL));
        kpiGrid.add(UiComponents.createKpiCard("Doctors on Staff", doctorsCountLabel, UiComponents.ACCENT_BLUE));
        kpiGrid.add(UiComponents.createKpiCard("Active Appointments", scheduledCountLabel, UiComponents.ACCENT_AMBER));
        kpiGrid.add(UiComponents.createKpiCard("Medical Records", recordsCountLabel, new java.awt.Color(124, 58, 237)));

        JPanel quickActions = UiComponents.createCardPanel(12);
        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionButtons.setOpaque(false);

        JButton managePatientsBtn = UiComponents.primaryButton("Manage Patients");
        JButton manageDoctorsBtn = UiComponents.secondaryButton("Doctors & Schedules");
        JButton bookAppointmentBtn = UiComponents.primaryButton("Book Appointment");
        JButton addRecordBtn = UiComponents.secondaryButton("Medical Records");

        managePatientsBtn.addActionListener(e -> navigator.accept(ClinicMainFrame.NAV_PATIENTS));
        manageDoctorsBtn.addActionListener(e -> navigator.accept(ClinicMainFrame.NAV_DOCTORS));
        bookAppointmentBtn.addActionListener(e -> navigator.accept(ClinicMainFrame.NAV_APPOINTMENTS));
        addRecordBtn.addActionListener(e -> navigator.accept(ClinicMainFrame.NAV_RECORDS));

        actionButtons.add(managePatientsBtn);
        actionButtons.add(bookAppointmentBtn);
        actionButtons.add(manageDoctorsBtn);
        actionButtons.add(addRecordBtn);
        quickActions.add(UiComponents.sectionTitle("Quick Navigation"), BorderLayout.NORTH);
        quickActions.add(actionButtons, BorderLayout.CENTER);

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.add(kpiGrid, BorderLayout.NORTH);
        topStack.add(quickActions, BorderLayout.CENTER);

        JPanel tablesSplit = new JPanel(new GridLayout(1, 2, 14, 0));

        JPanel upcomingCard = UiComponents.createCardPanel(12);
        upcomingCard.add(UiComponents.sectionTitle("Upcoming & Recent Appointments"), BorderLayout.NORTH);
        JTable upcomingTable = UiComponents.createStyledTable(upcomingModel);
        upcomingCard.add(UiComponents.wrapTable(upcomingTable), BorderLayout.CENTER);

        JPanel recordsCard = UiComponents.createCardPanel(12);
        recordsCard.add(UiComponents.sectionTitle("Latest Medical Records"), BorderLayout.NORTH);
        JTable recordsTable = UiComponents.createStyledTable(recentRecordsModel);
        recordsCard.add(UiComponents.wrapTable(recordsTable), BorderLayout.CENTER);

        tablesSplit.add(upcomingCard);
        tablesSplit.add(recordsCard);

        add(topStack, BorderLayout.NORTH);
        add(tablesSplit, BorderLayout.CENTER);
    }

    public void refresh() {
        ClinicRepository repo = controller.getActiveRepository();
        List<Patient> patients = PatientDatabaseManager.getInstance().getAllPatients();
        List<Doctor> doctors = repo.findAllDoctors();
        List<Appointment> appointments = AppointmentSchedulingSystem.getInstance().getAllAppointments();
        List<MedicalRecord> records = repo.findAllMedicalRecords();

        long activeAppointments = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED)
                .count();

        patientsCountLabel.setText(String.valueOf(patients.size()));
        doctorsCountLabel.setText(String.valueOf(doctors.size()));
        scheduledCountLabel.setText(String.valueOf(activeAppointments));
        recordsCountLabel.setText(String.valueOf(records.size()));

        Map<Long, String> patientNames = patients.stream()
                .collect(Collectors.toMap(Patient::getId, Patient::getFullName, (a, b) -> a));
        Map<Long, String> doctorNames = doctors.stream()
                .collect(Collectors.toMap(Doctor::getId, Doctor::getFullName, (a, b) -> a));

        upcomingModel.setRowCount(0);
        appointments.stream().limit(12).forEach(a -> upcomingModel.addRow(new Object[]{
                a.getAppointmentDate(),
                a.getTimeSlot(),
                patientNames.getOrDefault(a.getPatientId(), "#" + a.getPatientId()),
                doctorNames.getOrDefault(a.getDoctorId(), "#" + a.getDoctorId()),
                a.getStatus().getDisplayName(),
                a.getReason()
        }));

        recentRecordsModel.setRowCount(0);
        records.stream().limit(12).forEach(r -> recentRecordsModel.addRow(new Object[]{
                r.getRecordDate(),
                r.getRecordType().getDisplayName(),
                patientNames.getOrDefault(r.getPatientId(), "#" + r.getPatientId()),
                r.getTitle(),
                r.getHighlightLine()
        }));
    }
}

