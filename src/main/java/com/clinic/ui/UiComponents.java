package com.clinic.ui;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/**
 * Shared modern Swing + FlatLaf UI builders, icons, pills, and styling helpers.
 */
public final class UiComponents {

    public static final Color ACCENT_TEAL = new Color(13, 148, 136);
    public static final Color ACCENT_BLUE = new Color(37, 99, 235);
    public static final Color ACCENT_AMBER = new Color(217, 119, 6);
    public static final Color ACCENT_PURPLE = new Color(124, 58, 237);
    public static final Color ACCENT_RED = new Color(220, 38, 38);

    public static final Color SOFT_TEAL_BG = new Color(230, 247, 244);
    public static final Color SOFT_BLUE_BG = new Color(235, 243, 254);
    public static final Color SOFT_GREEN_BG = new Color(225, 247, 236);
    public static final Color SOFT_AMBER_BG = new Color(254, 245, 224);
    public static final Color SOFT_PURPLE_BG = new Color(243, 236, 254);
    public static final Color SOFT_RED_BG = new Color(254, 236, 238);

    private UiComponents() {
    }

    public static JPanel createCardPanel(int padding) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor(), 1, true),
                new EmptyBorder(padding, padding, padding, padding)
        ));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 14");
        return card;
    }

    public static JPanel createKpiCard(
            String title,
            JLabel valueLabel,
            String subtitle,
            String iconKey,
            Color badgeBg,
            Color badgeFg
    ) {
        JPanel card = createCardPanel(14);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(titleLbl.getFont().deriveFont(Font.PLAIN, 12.5f));
        titleLbl.setForeground(mutedTextColor());

        JLabel badge = new JLabel(createSimpleIcon(iconKey, badgeFg, 16));
        badge.setOpaque(true);
        badge.setBackground(badgeBg);
        badge.setPreferredSize(new Dimension(32, 32));
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.add(titleLbl, BorderLayout.WEST);
        topRow.add(badge, BorderLayout.EAST);

        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 28f));

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);
        body.add(topRow, BorderLayout.NORTH);
        body.add(valueLabel, BorderLayout.CENTER);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel subLbl = mutedLabel(subtitle);
            subLbl.setFont(subLbl.getFont().deriveFont(Font.PLAIN, 11.5f));
            body.add(subLbl, BorderLayout.SOUTH);
        }

        card.add(body, BorderLayout.CENTER);
        return card;
    }

    public static JLabel createPillLabel(String text, Color bg, Color fg) {
        JLabel pill = new JLabel(text);
        pill.setOpaque(true);
        pill.setBackground(bg);
        pill.setForeground(fg);
        pill.setFont(pill.getFont().deriveFont(Font.BOLD, 11.5f));
        pill.setBorder(new EmptyBorder(4, 10, 4, 10));
        pill.putClientProperty(FlatClientProperties.STYLE, "arc: 999");
        return pill;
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
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15.5f));
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(mutedTextColor());
        return label;
    }

    public static JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(36);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 12f));
        table.setAutoCreateRowSorter(true);
        return table;
    }

    public static TableCellRenderer createStatusPillRenderer() {
        return new TableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 6));
                cell.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());

                String status = value == null ? "" : value.toString();
                Color bg = SOFT_BLUE_BG;
                Color fg = ACCENT_BLUE;
                if ("Completed".equalsIgnoreCase(status)) {
                    bg = SOFT_GREEN_BG;
                    fg = ACCENT_TEAL;
                } else if ("Cancelled".equalsIgnoreCase(status)) {
                    bg = SOFT_RED_BG;
                    fg = ACCENT_RED;
                }
                JLabel pill = createPillLabel(status, bg, fg);
                pill.setBorder(new EmptyBorder(2, 9, 2, 9));
                cell.add(pill);
                return cell;
            }
        };
    }

    public static JScrollPane wrapTable(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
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

    /** Builds a simple two-column form grid from {@code {label, component}} pairs. */
    public static JPanel buildFormGrid(Object[][] rows) {
        JPanel panel = new JPanel(new GridLayout(rows.length, 2, 10, 8));
        for (int i = 0; i < rows.length; i++) {
            panel.add(new JLabel((String) rows[i][0]));
            panel.add((Component) rows[i][1]);
        }
        return panel;
    }

    /** Draws clean vector icons with Java2D so sidebar & KPI cards render identically on any font. */
    public static Icon createSimpleIcon(String key, Color color, int size) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int s = size;

                if ("PULSE".equals(key)) {
                    int r = s / 3;
                    g2.fillRoundRect(x + r, y + 2, r, s - 4, 4, 4);
                    g2.fillRoundRect(x + 2, y + r, s - 4, r, 4, 4);
                } else if ("DASHBOARD".equals(key)) {
                    int b = (s - 6) / 2;
                    g2.drawRoundRect(x + 2, y + 2, b, b, 2, 2);
                    g2.drawRoundRect(x + 4 + b, y + 2, b, b, 2, 2);
                    g2.drawRoundRect(x + 2, y + 4 + b, b, b, 2, 2);
                    g2.drawRoundRect(x + 4 + b, y + 4 + b, b, b, 2, 2);
                } else if ("PATIENTS".equals(key)) {
                    g2.drawOval(x + s / 3, y + 2, s / 3, s / 3);
                    g2.drawArc(x + 3, y + s / 2, s - 6, s / 2, 0, 180);
                } else if ("DOCTORS".equals(key)) {
                    g2.drawOval(x + s / 3, y + 2, s / 3, s / 3);
                    g2.drawArc(x + 3, y + s / 2, s - 6, s / 2, 0, 180);
                    g2.drawLine(x + s / 2, y + s / 2 + 2, x + s / 2, y + s - 2);
                } else if ("APPOINTMENTS".equals(key)) {
                    g2.drawRoundRect(x + 2, y + 3, s - 4, s - 5, 3, 3);
                    g2.drawLine(x + 2, y + 7, x + s - 2, y + 7);
                    g2.drawLine(x + 5, y + 1, x + 5, y + 4);
                    g2.drawLine(x + s - 5, y + 1, x + s - 5, y + 4);
                } else {
                    g2.drawRoundRect(x + 3, y + 2, s - 6, s - 4, 3, 3);
                    g2.drawLine(x + 6, y + 6, x + s - 6, y + 6);
                    g2.drawLine(x + 6, y + 10, x + s - 6, y + 10);
                }
                g2.dispose();
            }
        };
    }

    public static Color borderColor() {
        Color c = UIManager.getColor("Component.borderColor");
        return c != null ? c : new Color(225, 229, 235);
    }

    private static Color mutedTextColor() {
        Color c = UIManager.getColor("Label.disabledForeground");
        return c != null ? c : new Color(107, 114, 128);
    }
}
