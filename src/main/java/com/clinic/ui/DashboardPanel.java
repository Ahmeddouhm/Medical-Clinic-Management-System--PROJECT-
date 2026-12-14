package com.clinic.ui;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.MedicalRecord;
import com.clinic.model.Patient;
import com.clinic.observer.ClinicObserver;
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
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clinic overview dashboard showing summary counts, quick navigation, and recent items.
 */
public class DashboardPanel extends JPanel implements ClinicObserver {

    private final ClinicAppController controller;
    private final ClinicMainFrame mainFrame;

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

    public DashboardPanel(ClinicAppController controller, ClinicMainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(16, 16));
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
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.add(UiComponents.createKpiCard("Registered Patients", patientsCountLabel, UiComponents.ACCENT_TEAL));
        kpiGrid.add(UiComponents.createKpiCard("Doctors on Staff", doctorsCountLabel, UiComponents.ACCENT_BLUE));
        kpiGrid.add(UiComponents.createKpiCard("Active Appointments", scheduledCountLabel, UiComponents.ACCENT_AMBER));
        kpiGrid.add(UiComponents.createKpiCard("Medical Records", recordsCountLabel, new Color(124, 58, 237)));

        JPanel quickActions = UiComponents.createCardPanel(12);
        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionButtons.setOpaque(false);

        JButton managePatientsBtn = UiComponents.primaryButton("Manage Patients");
        JButton manageDoctorsBtn = UiComponents.secondaryButton("Doctors & Schedules");
        JButton bookAppointmentBtn = UiComponents.primaryButton("Book Appointment");
        JButton addRecordBtn = UiComponents.secondaryButton("Medical Records");

        managePatientsBtn.addActionListener(e -> mainFrame.navigateTo(ClinicMainFrame.NAV_PATIENTS));
        manageDoctorsBtn.addActionListener(e -> mainFrame.navigateTo(ClinicMainFrame.NAV_DOCTORS));
        bookAppointmentBtn.addActionListener(e -> mainFrame.navigateTo(ClinicMainFrame.NAV_APPOINTMENTS));
        addRecordBtn.addActionListener(e -> mainFrame.navigateTo(ClinicMainFrame.NAV_RECORDS));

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

        long activeAppointments = 0;
        for (Appointment a : appointments) {
            if (a.getStatus() == AppointmentStatus.SCHEDULED) {
                activeAppointments++;
            }
        }

        patientsCountLabel.setText(String.valueOf(patients.size()));
        doctorsCountLabel.setText(String.valueOf(doctors.size()));
        scheduledCountLabel.setText(String.valueOf(activeAppointments));
        recordsCountLabel.setText(String.valueOf(records.size()));

        Map<Long, String> patientNames = new HashMap<>();
        for (Patient p : patients) {
            patientNames.put(p.getId(), p.getFullName());
        }
        Map<Long, String> doctorNames = new HashMap<>();
        for (Doctor d : doctors) {
            doctorNames.put(d.getId(), d.getFullName());
        }

        upcomingModel.setRowCount(0);
        int maxAppts = Math.min(12, appointments.size());
        for (int i = 0; i < maxAppts; i++) {
            Appointment a = appointments.get(i);
            upcomingModel.addRow(new Object[]{
                    a.getAppointmentDate(),
                    a.getTimeSlot(),
                    patientNames.getOrDefault(a.getPatientId(), "#" + a.getPatientId()),
                    doctorNames.getOrDefault(a.getDoctorId(), "#" + a.getDoctorId()),
                    a.getStatus().getDisplayName(),
                    a.getReason()
            });
        }

        recentRecordsModel.setRowCount(0);
        int maxRecords = Math.min(12, records.size());
        for (int i = 0; i < maxRecords; i++) {
            MedicalRecord r = records.get(i);
            recentRecordsModel.addRow(new Object[]{
                    r.getRecordDate(),
                    r.getRecordType().getDisplayName(),
                    patientNames.getOrDefault(r.getPatientId(), "#" + r.getPatientId()),
                    r.getTitle(),
                    r.getHighlightLine()
            });
        }
    }
}
