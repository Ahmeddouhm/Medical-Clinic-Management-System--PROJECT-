package com.clinic.ui;

import com.clinic.persistence.SampleDataSeeder;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main application window with modern sidebar navigation, header status bar, and theme toggle.
 */
public class ClinicMainFrame extends JFrame {

    public static final String NAV_DASHBOARD = "DASHBOARD";
    public static final String NAV_PATIENTS = "PATIENTS";
    public static final String NAV_DOCTORS = "DOCTORS";
    public static final String NAV_APPOINTMENTS = "APPOINTMENTS";
    public static final String NAV_RECORDS = "RECORDS";

    private final ClinicAppController controller;
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final JLabel headerTitleLabel = new JLabel("Dashboard");
    private final JLabel storageBadgeLabel = new JLabel();
    private JPanel sidebarPanel;
    private JPanel headerPanel;
    private String currentNavKey = NAV_DASHBOARD;
    private boolean darkTheme = false;

    private final DashboardPanel dashboardPanel;
    private final PatientsPanel patientsPanel;
    private final DoctorsPanel doctorsPanel;
    private final AppointmentsPanel appointmentsPanel;
    private final MedicalRecordsPanel medicalRecordsPanel;

    public ClinicMainFrame(ClinicAppController controller) {
        super("PulseCare — Medical Clinic Management System");
        this.controller = controller;

        this.dashboardPanel = new DashboardPanel(controller, this::navigateTo);
        this.patientsPanel = new PatientsPanel(controller);
        this.doctorsPanel = new DoctorsPanel(controller);
        this.appointmentsPanel = new AppointmentsPanel(controller);
        this.medicalRecordsPanel = new MedicalRecordsPanel(controller);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1260, 790);
        setLocationRelativeTo(null);

        buildLayout();
        controller.addChangeListener(this::refreshAll);
        refreshAll();
        navigateTo(NAV_DASHBOARD);
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());

        // Sidebar
        sidebarPanel = new JPanel();
        JPanel sidebar = sidebarPanel;
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiComponents.borderColor()),
                new EmptyBorder(18, 14, 16, 14)
        ));

        JLabel brandTitle = new JLabel("PulseCare Clinic");
        brandTitle.setFont(brandTitle.getFont().deriveFont(Font.BOLD, 19f));
        brandTitle.setForeground(UiComponents.ACCENT_TEAL);
        brandTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel brandSub = UiComponents.mutedLabel("Singleton & Factory Architecture");
        brandSub.setFont(brandSub.getFont().deriveFont(11.5f));
        brandSub.setAlignmentX(LEFT_ALIGNMENT);

        sidebar.add(brandTitle);
        sidebar.add(Box.createVerticalStrut(4));
        sidebar.add(brandSub);
        sidebar.add(Box.createVerticalStrut(24));

        addNavButton(sidebar, NAV_DASHBOARD, "Dashboard");
        addNavButton(sidebar, NAV_PATIENTS, "Patients");
        addNavButton(sidebar, NAV_DOCTORS, "Doctors & Schedules");
        addNavButton(sidebar, NAV_APPOINTMENTS, "Appointments");
        addNavButton(sidebar, NAV_RECORDS, "Medical Records");

        sidebar.add(Box.createVerticalGlue());

        JButton seedBtn = UiComponents.secondaryButton("Seed Sample Data");
        seedBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        seedBtn.setAlignmentX(LEFT_ALIGNMENT);
        seedBtn.addActionListener(e -> {
            boolean seeded = SampleDataSeeder.seedIfEmpty(controller.getActiveRepository());
            if (seeded) {
                controller.notifyListeners();
                UiComponents.showInfo(this, "Sample Data Seeded", "Sample doctors, patients, appointments, and records added.");
            } else {
                UiComponents.showInfo(this, "Data Already Present", "Database already contains clinic records.");
            }
        });

        JButton themeBtn = UiComponents.secondaryButton("Toggle Light / Dark");
        themeBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        themeBtn.setAlignmentX(LEFT_ALIGNMENT);
        themeBtn.addActionListener(e -> toggleTheme());

        sidebar.add(seedBtn);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(themeBtn);

        // Top Header Bar
        headerPanel = new JPanel(new BorderLayout());
        JPanel header = headerPanel;
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiComponents.borderColor()),
                new EmptyBorder(12, 18, 12, 18)
        ));
        headerTitleLabel.setFont(headerTitleLabel.getFont().deriveFont(Font.BOLD, 18f));

        JPanel rightStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightStatus.setOpaque(false);
        storageBadgeLabel.setOpaque(true);
        storageBadgeLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
        storageBadgeLabel.putClientProperty(FlatClientProperties.STYLE, "arc: 999");

        JButton pgConfigBtn = UiComponents.primaryButton("PostgreSQL Settings");
        pgConfigBtn.addActionListener(e -> new PostgresConfigDialog(this, controller).setVisible(true));

        rightStatus.add(storageBadgeLabel);
        rightStatus.add(pgConfigBtn);

        header.add(headerTitleLabel, BorderLayout.WEST);
        header.add(rightStatus, BorderLayout.EAST);

        // Main Workspace Cards
        contentPanel.add(dashboardPanel, NAV_DASHBOARD);
        contentPanel.add(patientsPanel, NAV_PATIENTS);
        contentPanel.add(doctorsPanel, NAV_DOCTORS);
        contentPanel.add(appointmentsPanel, NAV_APPOINTMENTS);
        contentPanel.add(medicalRecordsPanel, NAV_RECORDS);

        JPanel mainRight = new JPanel(new BorderLayout());
        mainRight.add(header, BorderLayout.NORTH);
        mainRight.add(contentPanel, BorderLayout.CENTER);

        root.add(sidebar, BorderLayout.WEST);
        root.add(mainRight, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel sidebar, String key, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    public void navigateTo(String key) {
        this.currentNavKey = key;
        contentLayout.show(contentPanel, key);
        JButton active = navButtons.get(key);
        if (active != null) {
            headerTitleLabel.setText(active.getText());
        }
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean isSelected = entry.getKey().equals(key);
            JButton btn = entry.getValue();
            if (isSelected) {
                btn.setBackground(UiComponents.ACCENT_TEAL);
                btn.setForeground(Color.WHITE);
                btn.setFont(btn.getFont().deriveFont(Font.BOLD, 13f));
            } else {
                btn.setBackground(UIManager.getColor("Button.background"));
                btn.setForeground(UIManager.getColor("Button.foreground"));
                btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 13f));
            }
        }
    }

    private void refreshAll() {
        updateStorageBadge();
        dashboardPanel.refresh();
        patientsPanel.refresh();
        doctorsPanel.refresh();
        appointmentsPanel.refresh();
        medicalRecordsPanel.refresh();
    }

    private void updateStorageBadge() {
        String label = controller.getActiveRepository().getStorageLabel();
        storageBadgeLabel.setText(label);
        if (controller.isPostgresConnected()) {
            storageBadgeLabel.setBackground(new Color(209, 250, 229));
            storageBadgeLabel.setForeground(new Color(6, 95, 70));
        } else {
            storageBadgeLabel.setBackground(new Color(254, 243, 199));
            storageBadgeLabel.setForeground(new Color(146, 64, 14));
        }
    }

    private void toggleTheme() {
        darkTheme = !darkTheme;
        try {
            if (darkTheme) {
                FlatDarkLaf.setup();
            } else {
                FlatLightLaf.setup();
            }
            FlatLaf.updateUI();
            SwingUtilities.updateComponentTreeUI(this);
            sidebarPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, UiComponents.borderColor()),
                    new EmptyBorder(18, 14, 16, 14)
            ));
            headerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiComponents.borderColor()),
                    new EmptyBorder(12, 18, 12, 18)
            ));
            navigateTo(currentNavKey);
            refreshAll();
        } catch (Exception ex) {
            UiComponents.showError(this, "Could not switch theme: " + ex.getMessage());
        }
    }
}

