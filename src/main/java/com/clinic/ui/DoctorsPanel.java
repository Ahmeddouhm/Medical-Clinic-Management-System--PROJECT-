package com.clinic.ui;

import com.clinic.factory.DoctorFactory;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.observer.ClinicObserver;
import com.clinic.singleton.AppointmentSchedulingSystem;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Doctors & Schedule management panel powered by {@link DoctorFactory} and {@link AppointmentSchedulingSystem}.
 */
public class DoctorsPanel extends JPanel implements ClinicObserver {

    private final ClinicAppController controller;
    private final JComboBox<Object> filterBox = new JComboBox<>();
    private final DefaultTableModel tableModel = UiComponents.readOnlyTableModel(
            "ID", "Doctor Name", "Specialization", "License #", "Fee", "Working Days", "Hours", "Slot (min)"
    );
    private final JTable table = UiComponents.createStyledTable(tableModel);

    private final JTextField checkDateField = new JTextField(LocalDate.now().toString(), 11);
    private final JTextArea scheduleDetailsArea = new JTextArea(6, 30);

    public DoctorsPanel(ClinicAppController controller) {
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
        filterBox.addItem("All Specializations");
        for (DoctorSpecialization spec : DoctorSpecialization.values()) {
            filterBox.addItem(spec);
        }
        filterBox.addActionListener(e -> refresh());
        left.add(new JLabel("Specialty Filter:"));
        left.add(filterBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JButton addBtn = UiComponents.primaryButton("+ Add Doctor (Factory)");
        JButton deleteBtn = UiComponents.dangerButton("Remove Selected");
        addBtn.addActionListener(e -> openAddDoctorDialog());
        deleteBtn.addActionListener(e -> onDeleteSelected());
        right.add(addBtn);
        right.add(deleteBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        JPanel inspector = UiComponents.createCardPanel(12);
        JPanel inspectorTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        inspectorTop.setOpaque(false);
        inspectorTop.add(UiComponents.sectionTitle("Schedule & Slot Availability Inspector"));
        inspectorTop.add(new JLabel("   Date (YYYY-MM-DD):"));
        inspectorTop.add(checkDateField);
        JButton checkSlotsBtn = UiComponents.secondaryButton("Check Available Slots");
        checkSlotsBtn.addActionListener(e -> updateInspector());
        inspectorTop.add(checkSlotsBtn);

        scheduleDetailsArea.setEditable(false);
        scheduleDetailsArea.setLineWrap(true);
        scheduleDetailsArea.setWrapStyleWord(true);
        scheduleDetailsArea.setBorder(new EmptyBorder(8, 8, 8, 8));

        inspector.add(inspectorTop, BorderLayout.NORTH);
        inspector.add(new javax.swing.JScrollPane(scheduleDetailsArea), BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateInspector();
            }
        });

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, UiComponents.wrapTable(table), inspector);
        split.setResizeWeight(0.65);

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    public void refresh() {
        Object selected = filterBox.getSelectedItem();
        List<Doctor> doctors;
        if (selected instanceof DoctorSpecialization) {
            doctors = controller.getActiveRepository().findDoctorsBySpecialization((DoctorSpecialization) selected);
        } else {
            doctors = controller.getActiveRepository().findAllDoctors();
        }

        tableModel.setRowCount(0);
        for (Doctor d : doctors) {
            tableModel.addRow(new Object[]{
                    d.getId(),
                    d.getFullName(),
                    d.getSpecialization().getDisplayName(),
                    d.getLicenseNumber(),
                    d.getConsultationFee(),
                    d.formatWorkingDays(),
                    String.format("%02d:00 - %02d:00", d.getStartHour(), d.getEndHour()),
                    d.getSlotMinutes()
            });
        }
        updateInspector();
    }

    private void updateInspector() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            scheduleDetailsArea.setText("Select a doctor above to view clinical capabilities and live available slots.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Long doctorId = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        Doctor doctor = controller.getActiveRepository().findDoctorById(doctorId).orElse(null);
        if (doctor == null) {
            scheduleDetailsArea.setText("");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append(doctor.getFullName()).append(" — ").append(doctor.getSpecialization().getDisplayName()).append('\n');
        sb.append("Clinical Focus: ").append(doctor.getClinicalFocus()).append('\n');
        sb.append("Capabilities: ").append(String.join(", ", doctor.getDiagnosticCapabilities())).append('\n');

        try {
            LocalDate date = LocalDate.parse(checkDateField.getText().trim());
            List<LocalTime> slots = AppointmentSchedulingSystem.getInstance().getAvailableSlots(doctorId, date);
            if (slots.isEmpty()) {
                sb.append("Available Slots on ").append(date).append(" (").append(date.getDayOfWeek())
                        .append("): None (non-working day or fully booked).");
            } else {
                StringBuilder slotsText = new StringBuilder();
                for (int i = 0; i < slots.size(); i++) {
                    if (i > 0) {
                        slotsText.append("  |  ");
                    }
                    slotsText.append(slots.get(i));
                }
                sb.append("Available Slots on ").append(date).append(" (").append(date.getDayOfWeek())
                        .append(") [").append(slots.size()).append(" free]:\n").append(slotsText);
            }
        } catch (Exception ex) {
            sb.append("Enter a valid date (YYYY-MM-DD) to inspect available slots.");
        }
        scheduleDetailsArea.setText(sb.toString());
    }

    private void onDeleteSelected() {
        Long id = UiComponents.getSelectedRowId(this, table, tableModel, "doctor");
        if (id == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove selected doctor and their scheduled appointments?",
                "Confirm Remove",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                controller.getActiveRepository().deleteDoctor(id);
                controller.notifyObservers();
            } catch (Exception ex) {
                UiComponents.showError(this, ex.getMessage());
            }
        }
    }

    private void openAddDoctorDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Add Doctor via DoctorFactory", true);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(16, 18, 14, 18));

        JComboBox<DoctorSpecialization> specBox = new JComboBox<>(DoctorSpecialization.values());
        JTextField nameField = new JTextField(22);
        JTextField licenseField = new JTextField(16);
        JTextField phoneField = new JTextField(16);
        JTextField feeField = new JTextField(10);
        JTextField startHourField = new JTextField(5);
        JTextField endHourField = new JTextField(5);
        JTextField slotMinField = new JTextField(5);

        JPanel daysPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        DayOfWeek[] orderedDays = {
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        };
        JCheckBox[] dayBoxes = new JCheckBox[orderedDays.length];
        for (int i = 0; i < orderedDays.length; i++) {
            dayBoxes[i] = new JCheckBox(orderedDays[i].name().substring(0, 3));
            daysPanel.add(dayBoxes[i]);
        }

        Runnable applyDefaults = () -> {
            DoctorSpecialization spec = (DoctorSpecialization) specBox.getSelectedItem();
            if (spec == null) {
                return;
            }
            feeField.setText(spec.getDefaultFee().toPlainString());
            startHourField.setText(String.valueOf(spec.getDefaultStartHour()));
            endHourField.setText(String.valueOf(spec.getDefaultEndHour()));
            slotMinField.setText(String.valueOf(spec.getDefaultSlotMinutes()));
            for (int i = 0; i < orderedDays.length; i++) {
                dayBoxes[i].setSelected(spec.getDefaultWorkingDays().contains(orderedDays[i]));
            }
        };
        specBox.addActionListener(e -> applyDefaults.run());
        applyDefaults.run();

        JPanel form = UiComponents.buildFormGrid(new Object[][]{
                {"Specialization*:", specBox},
                {"Full Name*:", nameField},
                {"License Number*:", licenseField},
                {"Phone*:", phoneField},
                {"Consultation Fee*:", feeField},
                {"Start Hour (0-23)*:", startHourField},
                {"End Hour (1-24)*:", endHourField},
                {"Slot Minutes*:", slotMinField},
                {"Working Days*:", daysPanel}
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton createBtn = UiComponents.primaryButton("Create Doctor");
        JButton cancelBtn = UiComponents.secondaryButton("Cancel");

        createBtn.addActionListener(e -> {
            try {
                Set<DayOfWeek> selectedDays = EnumSet.noneOf(DayOfWeek.class);
                for (int i = 0; i < orderedDays.length; i++) {
                    if (dayBoxes[i].isSelected()) {
                        selectedDays.add(orderedDays[i]);
                    }
                }
                DoctorSpecialization spec = (DoctorSpecialization) specBox.getSelectedItem();
                Doctor doctor = DoctorFactory.createDoctor(
                        spec,
                        null,
                        nameField.getText(),
                        licenseField.getText(),
                        phoneField.getText(),
                        new BigDecimal(feeField.getText().trim()),
                        selectedDays,
                        Integer.parseInt(startHourField.getText().trim()),
                        Integer.parseInt(endHourField.getText().trim()),
                        Integer.parseInt(slotMinField.getText().trim())
                );
                controller.getActiveRepository().saveDoctor(doctor);
                controller.notifyObservers();
                dialog.dispose();
            } catch (Exception ex) {
                UiComponents.showError(dialog, "Could not create doctor:\n" + ex.getMessage());
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        buttons.add(cancelBtn);
        buttons.add(createBtn);

        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}

