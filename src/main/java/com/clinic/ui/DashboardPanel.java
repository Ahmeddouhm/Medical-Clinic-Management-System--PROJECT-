package com.clinic.ui;

import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.MedicalRecord;
import com.clinic.model.MedicalRecordType;
import com.clinic.model.Patient;
import com.clinic.observer.ClinicObserver;
import com.clinic.persistence.ClinicRepository;
import com.clinic.singleton.AppointmentSchedulingSystem;
import com.clinic.singleton.PatientDatabaseManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clinic Home Dashboard matching a clean medical overview layout:
 * overview card with status pills, 4 KPI metric cards, appointments table, and latest medical records feed.
 */
public class DashboardPanel extends JPanel implements ClinicObserver {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private final ClinicAppController controller;
    private final ClinicMainFrame mainFrame;

    private final JLabel activeApptPill = UiComponents.createPillLabel("• 0 Active Appointments", UiComponents.SOFT_BLUE_BG, UiComponents.ACCENT_BLUE);
    private final JLabel doctorsPill = UiComponents.createPillLabel("• 0 Doctors Available", UiComponents.SOFT_GREEN_BG, new Color(6, 95, 70));
    private final JLabel dbPill = UiComponents.createPillLabel("• PostgreSQL Connected", UiComponents.SOFT_GREEN_BG, new Color(6, 95, 70));

    private final JLabel patientsCountLabel = new JLabel("0");
    private final JLabel doctorsCountLabel = new JLabel("0");
    private final JLabel scheduledCountLabel = new JLabel("0");
    private final JLabel recordsCountLabel = new JLabel("0");

    private final DefaultTableModel upcomingModel = UiComponents.readOnlyTableModel(
            "Date & Time", "Patient", "Doctor", "Status", "Reason"
    );
    private final JPanel recordsFeedList = new JPanel();

    public DashboardPanel(ClinicAppController controller, ClinicMainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(18, 20, 18, 20));
        buildUi();
        controller.addObserver(this);
        refresh();
    }

    @Override
    public void onClinicDataChanged() {
        refresh();
    }

    private void buildUi() {
        // 1. Clinic Overview Card with status pills
        JPanel overviewCard = UiComponents.createCardPanel(16);
        String todayText = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy"));
        JLabel overviewTitle = new JLabel("Clinic Overview  •  " + todayText);
        overviewTitle.setFont(overviewTitle.getFont().deriveFont(Font.BOLD, 16.5f));

        JPanel pillsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pillsRow.setOpaque(false);
        pillsRow.add(activeApptPill);
        pillsRow.add(doctorsPill);
        pillsRow.add(dbPill);

        JPanel overviewBody = new JPanel(new BorderLayout(0, 10));
        overviewBody.setOpaque(false);
        overviewBody.add(overviewTitle, BorderLayout.NORTH);
        overviewBody.add(pillsRow, BorderLayout.CENTER);
        overviewCard.add(overviewBody, BorderLayout.CENTER);

        // 2. 4 KPI Summary Cards with pastel icon badges
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.add(UiComponents.createKpiCard(
                "Registered Patients", patientsCountLabel, "Total clinic profiles",
                "PATIENTS", UiComponents.SOFT_TEAL_BG, UiComponents.ACCENT_TEAL));
        kpiGrid.add(UiComponents.createKpiCard(
                "Doctors on Staff", doctorsCountLabel, "Cardiology, Neurology & GP",
                "DOCTORS", UiComponents.SOFT_BLUE_BG, UiComponents.ACCENT_BLUE));
        kpiGrid.add(UiComponents.createKpiCard(
                "Active Appointments", scheduledCountLabel, "Currently scheduled visits",
                "APPOINTMENTS", UiComponents.SOFT_AMBER_BG, UiComponents.ACCENT_AMBER));
        kpiGrid.add(UiComponents.createKpiCard(
                "Medical Records", recordsCountLabel, "History, Rx & Lab results",
                "RECORDS", UiComponents.SOFT_PURPLE_BG, UiComponents.ACCENT_PURPLE));

        JPanel topStack = new JPanel(new BorderLayout(0, 14));
        topStack.add(overviewCard, BorderLayout.NORTH);
        topStack.add(kpiGrid, BorderLayout.CENTER);

        // 3. Bottom Split: Upcoming Appointments (left) + Latest Medical Records Feed (right)
        JTable upcomingTable = UiComponents.createStyledTable(upcomingModel);
        upcomingTable.getColumnModel().getColumn(3).setCellRenderer(UiComponents.createStatusPillRenderer());
        upcomingTable.getColumnModel().getColumn(0).setPreferredWidth(145);
        upcomingTable.getColumnModel().getColumn(3).setPreferredWidth(105);

        JPanel upcomingCard = createSectionCard(
                "Upcoming & Recent Appointments",
                ClinicMainFrame.NAV_APPOINTMENTS,
                UiComponents.wrapTable(upcomingTable)
        );

        recordsFeedList.setLayout(new BoxLayout(recordsFeedList, BoxLayout.Y_AXIS));
        recordsFeedList.setOpaque(false);
        JScrollPane feedScroll = new JScrollPane(recordsFeedList);
        feedScroll.setBorder(BorderFactory.createEmptyBorder());
        feedScroll.getVerticalScrollBar().setUnitIncrement(12);

        JPanel recordsCard = createSectionCard(
                "Latest Medical Records",
                ClinicMainFrame.NAV_RECORDS,
                feedScroll
        );
        recordsCard.setPreferredSize(new Dimension(380, 0));

        JPanel bottomSplit = new JPanel(new BorderLayout(14, 0));
        bottomSplit.add(upcomingCard, BorderLayout.CENTER);
        bottomSplit.add(recordsCard, BorderLayout.EAST);

        add(topStack, BorderLayout.NORTH);
        add(bottomSplit, BorderLayout.CENTER);
    }

    private JPanel createSectionCard(String title, String navTarget, JScrollPane body) {
        JPanel card = UiComponents.createCardPanel(14);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiComponents.sectionTitle(title), BorderLayout.WEST);

        JButton viewAllBtn = UiComponents.secondaryButton("View All");
        viewAllBtn.addActionListener(e -> mainFrame.navigateTo(navTarget));
        header.add(viewAllBtn, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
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

        activeApptPill.setText("• " + activeAppointments + " Active Appointments");
        doctorsPill.setText("• " + doctors.size() + " Doctors Available");
        dbPill.setText("• " + repo.getStorageLabel());
        if (controller.isPostgresConnected()) {
            dbPill.setBackground(UiComponents.SOFT_GREEN_BG);
            dbPill.setForeground(new Color(6, 95, 70));
        } else {
            dbPill.setBackground(UiComponents.SOFT_AMBER_BG);
            dbPill.setForeground(new Color(146, 64, 14));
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
        int maxAppts = Math.min(10, appointments.size());
        for (int i = 0; i < maxAppts; i++) {
            Appointment a = appointments.get(i);
            String dateTime = a.getAppointmentDate().format(SHORT_DATE) + " • " + a.getTimeSlot();
            upcomingModel.addRow(new Object[]{
                    dateTime,
                    patientNames.getOrDefault(a.getPatientId(), "#" + a.getPatientId()),
                    doctorNames.getOrDefault(a.getDoctorId(), "#" + a.getDoctorId()),
                    a.getStatus().getDisplayName(),
                    a.getReason()
            });
        }

        recordsFeedList.removeAll();
        int maxRecords = Math.min(6, records.size());
        if (maxRecords == 0) {
            recordsFeedList.add(UiComponents.mutedLabel("No medical records recorded yet."));
        } else {
            for (int i = 0; i < maxRecords; i++) {
                MedicalRecord r = records.get(i);
                String patientName = patientNames.getOrDefault(r.getPatientId(), "#" + r.getPatientId());
                recordsFeedList.add(createRecordFeedItem(r, patientName));
                if (i < maxRecords - 1) {
                    recordsFeedList.add(Box.createVerticalStrut(8));
                }
            }
        }
        recordsFeedList.revalidate();
        recordsFeedList.repaint();
    }

    private JPanel createRecordFeedItem(MedicalRecord record, String patientName) {
        JPanel item = new JPanel(new BorderLayout(0, 4));
        item.setOpaque(false);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        item.setAlignmentX(LEFT_ALIGNMENT);
        item.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiComponents.borderColor()),
                new EmptyBorder(6, 2, 10, 2)
        ));

        Color pillBg = UiComponents.SOFT_AMBER_BG;
        Color pillFg = UiComponents.ACCENT_AMBER;
        if (record.getRecordType() == MedicalRecordType.LAB_RESULT) {
            pillBg = UiComponents.SOFT_GREEN_BG;
            pillFg = UiComponents.ACCENT_TEAL;
        } else if (record.getRecordType() == MedicalRecordType.PRESCRIPTION) {
            pillBg = UiComponents.SOFT_PURPLE_BG;
            pillFg = UiComponents.ACCENT_PURPLE;
        }

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);

        JPanel leftTag = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftTag.setOpaque(false);
        JLabel typePill = UiComponents.createPillLabel(record.getRecordType().getDisplayName(), pillBg, pillFg);
        typePill.setBorder(new EmptyBorder(2, 8, 2, 8));
        JLabel patientLbl = new JLabel("• " + patientName);
        patientLbl.setFont(patientLbl.getFont().deriveFont(Font.BOLD, 12f));
        leftTag.add(typePill);
        leftTag.add(patientLbl);

        JLabel dateLbl = UiComponents.mutedLabel(record.getRecordDate().format(SHORT_DATE));
        dateLbl.setFont(dateLbl.getFont().deriveFont(11.5f));

        topRow.add(leftTag, BorderLayout.WEST);
        topRow.add(dateLbl, BorderLayout.EAST);

        JLabel titleLbl = new JLabel(record.getTitle());
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.PLAIN, 13f));

        JLabel highlightLbl = UiComponents.mutedLabel(record.getHighlightLine());
        highlightLbl.setFont(highlightLbl.getFont().deriveFont(11.5f));

        item.add(topRow, BorderLayout.NORTH);
        item.add(titleLbl, BorderLayout.CENTER);
        item.add(highlightLbl, BorderLayout.SOUTH);
        return item;
    }
}
