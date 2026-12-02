package com.clinic.ui;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Shared modern Swing + FlatLaf UI builders and styling helpers.
 */
public final class UiComponents {

    public static final Color ACCENT_TEAL = new Color(13, 148, 136);
    public static final Color ACCENT_BLUE = new Color(37, 99, 235);
    public static final Color ACCENT_AMBER = new Color(217, 119, 6);
    public static final Color ACCENT_RED = new Color(220, 38, 38);

    private UiComponents() {
    }

    public static JPanel createCardPanel(int padding) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor(), 1, true),
                new EmptyBorder(padding, padding, padding, padding)
        ));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        return card;
    }

    public static JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = createCardPanel(14);
        JPanel bar = new JPanel();
        bar.setBackground(accentColor);
        bar.setPreferredSize(new java.awt.Dimension(5, 36));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.PLAIN, 12.5f));
        titleLbl.setForeground(mutedTextColor());

        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 24f));

        JPanel textWrap = new JPanel(new BorderLayout(4, 4));
        textWrap.setOpaque(false);
        textWrap.add(titleLbl, BorderLayout.NORTH);
        textWrap.add(valueLabel, BorderLayout.CENTER);

        card.add(bar, BorderLayout.WEST);
        card.add(textWrap, BorderLayout.CENTER);
        return card;
    }

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        btn.setBackground(ACCENT_TEAL);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12.5f));
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_ROUND_RECT);
        btn.setForeground(ACCENT_RED);
        return btn;
    }

    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 16f));
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(mutedTextColor());
        return label;
    }

    public static JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(30);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 12.5f));
        table.setAutoCreateRowSorter(true);
        return table;
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(borderColor(), 1, true));
        return scroll;
    }

    public static DefaultTableModel readOnlyTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Validation / Operation Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    /** Returns the Long ID in column 0 of the selected row, or {@code null} after showing an error. */
    public static Long getSelectedRowId(Component parent, JTable table, DefaultTableModel model, String itemLabel) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError(parent, "Please select a " + itemLabel + " first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return ((Number) model.getValueAt(modelRow, 0)).longValue();
    }

    /**
     * Builds a two-column form grid from {@code {label, component}} pairs.
     */
    public static JPanel buildFormGrid(Object[][] rows) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < rows.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0;
            panel.add(new JLabel((String) rows[i][0]), gbc);
            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add((Component) rows[i][1], gbc);
        }
        return panel;
    }

    public static Color borderColor() {
        Color c = UIManager.getColor("Component.borderColor");
        return c != null ? c : new Color(220, 224, 230);
    }

    private static Color mutedTextColor() {
        Color c = UIManager.getColor("Label.disabledForeground");
        return c != null ? c : new Color(110, 118, 129);
    }
}

