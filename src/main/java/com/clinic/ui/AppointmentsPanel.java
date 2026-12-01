package com.clinic.ui;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.persistence.ClinicRepository;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Appointment booking and schedule management panel backed by {@link AppointmentSchedulingSystem} Singleton.
 */
public class AppointmentsPanel extends JPanel {

    private final ClinicAppController controller;

    private final JComboBox<Patient> patientBox = new JComboBox<>();
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<LocalTime> slotBox = new JComboBox<>();
    private final JTextField reasonField = new JTextField(20);
    private final JComboBox<String> statusFilterBox = new JComboBox<>(new String[]{"All", "Scheduled", "Completed", "Cancelled"});

    private final DefaultTableModel tableModel = UiComponents.readOnlyTableModel(
            "ID", "Date", "Time", "Patient", "Doctor", "Specialty", "Status", "Reason", "Notes"
    );
    private final JTable table = UiComponents.createStyledTable(tableModel);
    private boolean refreshing = false;

    public AppointmentsPanel(ClinicAppController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));
        buildUi();
        refresh();
    }

    private void buildUi() {
        JPanel bookingCard = UiComponents.createCardPanel(12);
        bookingCard.add(UiComponents.sectionTitle("Book Appointment (Singleton Slot Lock)"), BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JButton refreshSlotsBtn = UiComponents.secondaryButton("Load Slots");
        JButton bookBtn = UiComponents.primaryButton("Book Slot");

        doctorBox.addActionListener(e -> {
            if (!refreshing) {
                reloadAvailableSlots();
            }
        });
        refreshSlotsBtn.addActionListener(e -> reloadAvailableSlots());
        dateField.addActionListener(e -> reloadAvailableSlots());
        bookBtn.addActionListener(e -> onBookAppointment());

        gbc.gridy = 0;
        gbc.gridx = 0;
        formGrid.add(new JLabel("Patient:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        formGrid.add(patientBox, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        formGrid.add(new JLabel("Doctor:"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 1.0;
        formGrid.add(doctorBox, gbc);

        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.weightx = 0;
        formGrid.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel dateWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dateWrap.setOpaque(false);
        dateWrap.add(dateField);
        dateWrap.add(refreshSlotsBtn);
        formGrid.add(dateWrap, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        formGrid.add(new JLabel("Available Slot:"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 1.0;
        formGrid.add(slotBox, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.weightx = 0;
        formGrid.add(new JLabel("Visit Reason*:"), gbc);
        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        formGrid.add(reasonField, gbc);

        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        formGrid.add(bookBtn, gbc);

        bookingCard.add(formGrid, BorderLayout.CENTER);

        JPanel listCard = UiComponents.createCardPanel(12);
        JPanel listHeader = new JPanel(new BorderLayout());
        listHeader.setOpaque(false);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterPanel.setOpaque(false);
        filterPanel.add(UiComponents.sectionTitle("Appointments"));
        filterPanel.add(new JLabel("   Filter Status:"));
        filterPanel.add(statusFilterBox);
        statusFilterBox.addActionListener(e -> reloadTable());

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setOpaque(false);
        JButton completeBtn = UiComponents.primaryButton("Mark Completed");
        JButton rescheduleBtn = UiComponents.secondaryButton("Reschedule");
        JButton cancelBtn = UiComponents.dangerButton("Cancel Appointment");

        completeBtn.addActionListener(e -> onCompleteSelected());
        rescheduleBtn.addActionListener(e -> onRescheduleSelected());
        cancelBtn.addActionListener(e -> onCancelSelected());

        actionsPanel.add(completeBtn);
        actionsPanel.add(rescheduleBtn);
        actionsPanel.add(cancelBtn);

        listHeader.add(filterPanel, BorderLayout.WEST);
        listHeader.add(actionsPanel, BorderLayout.EAST);

        listCard.add(listHeader, BorderLayout.NORTH);
        listCard.add(UiComponents.wrapTable(table), BorderLayout.CENTER);

        add(bookingCard, BorderLayout.NORTH);
        add(listCard, BorderLayout.CENTER);
    }

    public void refresh() {
        refreshing = true;
        try {
            Patient prevPatient = (Patient) patientBox.getSelectedItem();
            Doctor prevDoctor = (Doctor) doctorBox.getSelectedItem();

            patientBox.removeAllItems();
            for (Patient p : PatientDatabaseManager.getInstance().getAllPatients()) {
                patientBox.addItem(p);
            }
            if (prevPatient != null) {
                selectById(patientBox, prevPatient.getId());
            }

            doctorBox.removeAllItems();
            for (Doctor d : controller.getActiveRepository().findAllDoctors()) {
                doctorBox.addItem(d);
            }
            if (prevDoctor != null) {
                selectDoctorById(doctorBox, prevDoctor.getId());
            }
        } finally {
            refreshing = false;
        }

        reloadAvailableSlots();
        reloadTable();
    }

    private void reloadAvailableSlots() {
        slotBox.removeAllItems();
        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        if (doctor == null) {
            return;
        }
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            List<LocalTime> slots = AppointmentSchedulingSystem.getInstance().getAvailableSlots(doctor.getId(), date);
            for (LocalTime slot : slots) {
                slotBox.addItem(slot);
            }
        } catch (Exception ignored) {
            // Invalid date text; leave slot dropdown empty until valid date entered
        }
    }

    private void reloadTable() {
        ClinicRepository repo = controller.getActiveRepository();
        Map<Long, Patient> patientMap = PatientDatabaseManager.getInstance().getAllPatients().stream()
                .collect(Collectors.toMap(Patient::getId, p -> p, (a, b) -> a));
        Map<Long, Doctor> doctorMap = repo.findAllDoctors().stream()
                .collect(Collectors.toMap(Doctor::getId, d -> d, (a, b) -> a));

        String filter = String.valueOf(statusFilterBox.getSelectedItem());
        List<Appointment> appointments = AppointmentSchedulingSystem.getInstance().getAllAppointments();

        tableModel.setRowCount(0);
        for (Appointment a : appointments) {
            if (!"All".equals(filter) && !a.getStatus().getDisplayName().equalsIgnoreCase(filter)) {
                continue;
            }
            Patient p = patientMap.get(a.getPatientId());
            Doctor d = doctorMap.get(a.getDoctorId());
            tableModel.addRow(new Object[]{
                    a.getId(),
                    a.getAppointmentDate(),
                    a.getTimeSlot(),
                    p != null ? p.getFullName() : "#" + a.getPatientId(),
                    d != null ? d.getFullName() : "#" + a.getDoctorId(),
                    d != null ? d.getSpecialization().getDisplayName() : "-",
                    a.getStatus().getDisplayName(),
                    a.getReason(),
                    a.getNotes()
            });
        }
    }

    private void onBookAppointment() {
        try {
            Patient patient = (Patient) patientBox.getSelectedItem();
            Doctor doctor = (Doctor) doctorBox.getSelectedItem();
            LocalTime slot = (LocalTime) slotBox.getSelectedItem();
            if (patient == null || doctor == null) {
                throw new IllegalArgumentException("Please select both a patient and a doctor.");
            }
            if (slot == null) {
                throw new IllegalArgumentException("No available time slot selected for that date.");
            }
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            AppointmentSchedulingSystem.getInstance().bookAppointment(
                    patient.getId(),
                    doctor.getId(),
                    date,
                    slot,
                    reasonField.getText()
            );
            reasonField.setText("");
            controller.notifyListeners();
            UiComponents.showInfo(this, "Appointment Confirmed",
                    "Booked " + slot + " on " + date + " with " + doctor.getFullName() + ".");
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private Long getSelectedAppointmentId() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiComponents.showError(this, "Please select an appointment first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
    }

    private void onCompleteSelected() {
        Long id = getSelectedAppointmentId();
        if (id == null) {
            return;
        }
        String notes = JOptionPane.showInputDialog(this, "Enter visit completion notes (optional):", "Consultation completed");
        if (notes == null) {
            return;
        }
        try {
            AppointmentSchedulingSystem.getInstance().completeAppointment(id, notes);
            controller.notifyListeners();
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void onRescheduleSelected() {
        Long id = getSelectedAppointmentId();
        if (id == null) {
            return;
        }
        Appointment existing = AppointmentSchedulingSystem.getInstance().getAppointmentById(id).orElse(null);
        if (existing == null) {
            return;
        }
        String newDateStr = JOptionPane.showInputDialog(this, "New Date (YYYY-MM-DD):", existing.getAppointmentDate().toString());
        if (newDateStr == null || newDateStr.isBlank()) {
            return;
        }
        try {
            LocalDate newDate = LocalDate.parse(newDateStr.trim());
            List<LocalTime> freeSlots = AppointmentSchedulingSystem.getInstance().getAvailableSlots(existing.getDoctorId(), newDate);
            if (freeSlots.isEmpty()) {
                UiComponents.showError(this, "No available slots on " + newDate + ".");
                return;
            }
            LocalTime chosen = (LocalTime) JOptionPane.showInputDialog(
                    this,
                    "Select available slot on " + newDate + ":",
                    "Reschedule Appointment",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    freeSlots.toArray(new LocalTime[0]),
                    freeSlots.get(0)
            );
            if (chosen != null) {
                AppointmentSchedulingSystem.getInstance().rescheduleAppointment(id, newDate, chosen);
                controller.notifyListeners();
            }
        } catch (Exception ex) {
            UiComponents.showError(this, ex.getMessage());
        }
    }

    private void onCancelSelected() {
        Long id = getSelectedAppointmentId();
        if (id == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Cancel this appointment and free the slot?", "Confirm Cancel", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                AppointmentSchedulingSystem.getInstance().cancelAppointment(id);
                controller.notifyListeners();
            } catch (Exception ex) {
                UiComponents.showError(this, ex.getMessage());
            }
        }
    }

    private void selectById(JComboBox<Patient> box, Long id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).getId().equals(id)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectDoctorById(JComboBox<Doctor> box, Long id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).getId().equals(id)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }
}

