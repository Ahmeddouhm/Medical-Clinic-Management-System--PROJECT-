package com.clinic.ui;

import com.clinic.observer.ClinicObserver;
import com.clinic.persistence.SampleDataSeeder;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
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
 * Main application window with modern sidebar navigation, header search/actions, and theme switch.
 */
public class ClinicMainFrame extends JFrame implements ClinicObserver {

    public static final String NAV_DASHBOARD = "DASHBOARD";
    public static final String NAV_PATIENTS = "PATIENTS";
    public static final String NAV_DOCTORS = "DOCTORS";
    public static final String NAV_APPOINTMENTS = "APPOINTMENTS";
    public static final String NAV_RECORDS = "RECORDS";

    private final ClinicAppController controller;
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, String> navIconKeys = new LinkedHashMap<>();

    private final JLabel headerTitleLabel = new JLabel("Dashboard");
    private final JTextField globalSearchField = new JTextField(20);
    private final JLabel storageBadgeLabel = new JLabel();
    private JPanel sidebarPanel;
    private JPanel headerPanel;
    private String currentNavKey = NAV_DASHBOARD;
    private final ThemeManager themeManager = new ThemeManager();
    private boolean darkMode = false;

    private final DashboardPanel dashboardPanel;
    private final PatientsPanel patientsPanel;
    private final DoctorsPanel doctorsPanel;
    private final AppointmentsPanel appointmentsPanel;
    private final MedicalRecordsPanel medicalRecordsPanel;

    public ClinicMainFrame(ClinicAppController controller) {
        super("PulseCare — Medical Clinic Management System");
        this.controller = controller;

        this.dashboardPanel = new DashboardPanel(controller, this);
        this.patientsPanel = new PatientsPanel(controller);
        this.doctorsPanel = new DoctorsPanel(controller);
        this.appointmentsPanel = new AppointmentsPanel(controller);
        this.medicalRecordsPanel = new MedicalRecordsPanel(controller);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1140, 740));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        buildLayout();
        controller.addObserver(this);
        onClinicDataChanged();
        navigateTo(NAV_DASHBOARD);
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());

        // Left Sidebar
        sidebarPanel = new JPanel();
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setPreferredSize(new Dimension(236, 0));
        sidebarPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiComponents.borderColor()),
                new EmptyBorder(18, 14, 14, 14)
        ));

        JPanel brandBox = new JPanel(new BorderLayout(10, 0));
        brandBox.setOpaque(false);
        brandBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        brandBox.setAlignmentX(LEFT_ALIGNMENT);

        JLabel logoBadge = new JLabel(UiComponents.createSimpleIcon("PULSE", UiComponents.ACCENT_TEAL, 22));
        logoBadge.setOpaque(true);
        logoBadge.setBackground(UiComponents.SOFT_TEAL_BG);
        logoBadge.setPreferredSize(new Dimension(38, 38));
        logoBadge.setHorizontalAlignment(SwingConstants.CENTER);
        logoBadge.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        JPanel brandText = new JPanel(new BorderLayout(0, 2));
        brandText.setOpaque(false);
        JLabel brandTitle = new JLabel("PulseCare Clinic");
        brandTitle.setFont(brandTitle.getFont().deriveFont(Font.BOLD, 16.5f));
        brandTitle.setForeground(UiComponents.ACCENT_TEAL);
        JLabel brandSub = UiComponents.mutedLabel("Medical Clinic Management");
        brandSub.setFont(brandSub.getFont().deriveFont(10.5f));
        brandText.add(brandTitle, BorderLayout.NORTH);
        brandText.add(brandSub, BorderLayout.SOUTH);

        brandBox.add(logoBadge, BorderLayout.WEST);
        brandBox.add(brandText, BorderLayout.CENTER);

        sidebarPanel.add(brandBox);
        sidebarPanel.add(Box.createVerticalStrut(22));

        addNavButton(sidebarPanel, NAV_DASHBOARD, "Dashboard", "DASHBOARD");
        addNavButton(sidebarPanel, NAV_PATIENTS, "Patients", "PATIENTS");
        addNavButton(sidebarPanel, NAV_DOCTORS, "Doctors & Schedules", "DOCTORS");
        addNavButton(sidebarPanel, NAV_APPOINTMENTS, "Appointments", "APPOINTMENTS");
        addNavButton(sidebarPanel, NAV_RECORDS, "Medical Records", "RECORDS");

        sidebarPanel.add(Box.createVerticalGlue());

        JButton seedBtn = UiComponents.secondaryButton("Seed Sample Data");
        seedBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        seedBtn.setAlignmentX(LEFT_ALIGNMENT);
        seedBtn.addActionListener(e -> {
            boolean seeded = SampleDataSeeder.seedIfEmpty(controller.getActiveRepository());
            if (seeded) {
                controller.notifyObservers();
                UiComponents.showInfo(this, "Sample Data Seeded", "Sample doctors, patients, appointments, and records added.");
            } else {
                UiComponents.showInfo(this, "Data Already Present", "Database already contains clinic records.");
            }
        });

        JPanel themeRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        themeRow.setOpaque(false);
        themeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        themeRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lightLbl = UiComponents.mutedLabel("Light");
        JToggleButton themeSwitch = new JToggleButton("Dark Mode");
        themeSwitch.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeSwitch.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        themeSwitch.addActionListener(e -> toggleTheme(themeSwitch));
        themeRow.add(lightLbl);
        themeRow.add(themeSwitch);

        storageBadgeLabel.setOpaque(true);
        storageBadgeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        storageBadgeLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        storageBadgeLabel.setAlignmentX(LEFT_ALIGNMENT);
        storageBadgeLabel.setBorder(new EmptyBorder(6, 10, 6, 10));
        storageBadgeLabel.putClientProperty(FlatClientProperties.STYLE, "arc: 999");

        JLabel footerMeta = UiComponents.mutedLabel("5 Patterns • 3 SOLID Principles");
        footerMeta.setFont(footerMeta.getFont().deriveFont(10.5f));
        footerMeta.setAlignmentX(LEFT_ALIGNMENT);
        footerMeta.setBorder(new EmptyBorder(6, 6, 0, 0));

        sidebarPanel.add(seedBtn);
        sidebarPanel.add(Box.createVerticalStrut(8));
        sidebarPanel.add(themeRow);
        sidebarPanel.add(Box.createVerticalStrut(8));
        sidebarPanel.add(storageBadgeLabel);
        sidebarPanel.add(footerMeta);

        // Top Header Bar
        headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiComponents.borderColor()),
                new EmptyBorder(12, 20, 12, 20)
        ));
        headerTitleLabel.setFont(headerTitleLabel.getFont().deriveFont(Font.BOLD, 18f));

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerRight.setOpaque(false);
        globalSearchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Search patients by name or phone...");
        globalSearchField.addActionListener(e -> {
            patientsPanel.searchFromHeader(globalSearchField.getText());
            navigateTo(NAV_PATIENTS);
        });

        JButton schedulesBtn = UiComponents.secondaryButton("Doctor Schedules");
        JButton registerBtn = UiComponents.secondaryButton("+ Register Patient");
        JButton bookBtn = UiComponents.primaryButton("+ Book Appointment");

        schedulesBtn.addActionListener(e -> navigateTo(NAV_DOCTORS));
        registerBtn.addActionListener(e -> navigateTo(NAV_PATIENTS));
        bookBtn.addActionListener(e -> navigateTo(NAV_APPOINTMENTS));

        headerRight.add(globalSearchField);
        headerRight.add(schedulesBtn);
        headerRight.add(registerBtn);
        headerRight.add(bookBtn);

        headerPanel.add(headerTitleLabel, BorderLayout.WEST);
        headerPanel.add(headerRight, BorderLayout.EAST);

        // Main Workspace Cards
        contentPanel.add(dashboardPanel, NAV_DASHBOARD);
        contentPanel.add(patientsPanel, NAV_PATIENTS);
        contentPanel.add(doctorsPanel, NAV_DOCTORS);
        contentPanel.add(appointmentsPanel, NAV_APPOINTMENTS);
        contentPanel.add(medicalRecordsPanel, NAV_RECORDS);

        JPanel mainRight = new JPanel(new BorderLayout());
        mainRight.add(headerPanel, BorderLayout.NORTH);
        mainRight.add(contentPanel, BorderLayout.CENTER);

        root.add(sidebarPanel, BorderLayout.WEST);
        root.add(mainRight, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel sidebar, String key, String label, String iconKey) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setIconTextGap(10);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorderPainted(false);
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        navIconKeys.put(key, iconKey);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(4));
    }

    public void navigateTo(String key) {
        this.currentNavKey = key;
        contentLayout.show(contentPanel, key);
        JButton active = navButtons.get(key);
        if (active != null) {
            headerTitleLabel.setText(active.getText());
        }
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            String navKey = entry.getKey();
            JButton btn = entry.getValue();
            boolean isSelected = navKey.equals(key);
            String iconKey = navIconKeys.get(navKey);
            if (isSelected) {
                btn.setBackground(darkMode ? new Color(19, 78, 74) : UiComponents.SOFT_TEAL_BG);
                btn.setForeground(darkMode ? new Color(94, 234, 212) : UiComponents.ACCENT_TEAL);
                btn.setFont(btn.getFont().deriveFont(Font.BOLD, 13f));
                btn.setIcon(UiComponents.createSimpleIcon(iconKey, btn.getForeground(), 16));
            } else {
                btn.setBackground(UIManager.getColor("Panel.background"));
                Color fg = UIManager.getColor("Label.foreground");
                btn.setForeground(fg != null ? fg : Color.DARK_GRAY);
                btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 13f));
                btn.setIcon(UiComponents.createSimpleIcon(iconKey, btn.getForeground(), 16));
            }
        }
    }

    @Override
    public void onClinicDataChanged() {
        updateStorageBadge();
    }

    private void updateStorageBadge() {
        String label = controller.getActiveRepository().getStorageLabel();
        storageBadgeLabel.setText("• " + label);
        storageBadgeLabel.setFont(storageBadgeLabel.getFont().deriveFont(Font.BOLD, 11.5f));
        if (controller.isPostgresConnected()) {
            storageBadgeLabel.setBackground(UiComponents.SOFT_GREEN_BG);
            storageBadgeLabel.setForeground(new Color(6, 95, 70));
        } else {
            storageBadgeLabel.setBackground(UiComponents.SOFT_AMBER_BG);
            storageBadgeLabel.setForeground(new Color(146, 64, 14));
        }
    }

    private void toggleTheme(JToggleButton themeSwitch) {
        try {
            darkMode = !darkMode;
            themeSwitch.setText(darkMode ? "Light Mode" : "Dark Mode");
            themeManager.toggleTheme(this);
            sidebarPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, UiComponents.borderColor()),
                    new EmptyBorder(18, 14, 14, 14)
            ));
            headerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiComponents.borderColor()),
                    new EmptyBorder(12, 20, 12, 20)
            ));
            navigateTo(currentNavKey);
            updateStorageBadge();
            dashboardPanel.refresh();
        } catch (Exception ex) {
            UiComponents.showError(this, "Could not switch theme: " + ex.getMessage());
        }
    }
}
