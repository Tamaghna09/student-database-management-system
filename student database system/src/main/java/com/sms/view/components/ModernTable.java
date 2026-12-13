package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Polished JTable with clean header, generous row height, zebra striping,
 * and semantic pill badges for status/grade columns.
 */
public class ModernTable extends JTable {
    public ModernTable(TableModel model) {
        super(model);
        configure();
    }

    public ModernTable() {
        super();
        configure();
    }

    private void configure() {
        setRowHeight(38);
        setShowVerticalLines(false);
        setShowHorizontalLines(true);
        setGridColor(Theme.BORDER_LIGHT);
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setBackground(Color.WHITE);
        setForeground(Theme.TEXT_PRIMARY);
        setSelectionBackground(Theme.TABLE_SELECTION_BG);
        setSelectionForeground(Theme.TEXT_PRIMARY);
        setFont(Theme.FONT_BODY);
        setAutoCreateRowSorter(true);

        JTableHeader header = getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setDefaultRenderer(new ModernHeaderRenderer());

        setDefaultRenderer(Object.class, new ModernCellRenderer());
    }

    public static JScrollPane wrapInScrollPane(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER_LIGHT, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    public void applyBadgeRenderer(int columnIndex) {
        if (columnIndex >= 0 && columnIndex < getColumnModel().getColumnCount()) {
            getColumnModel().getColumn(columnIndex).setCellRenderer(new BadgeCellRenderer());
        }
    }

    private static class ModernHeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setBackground(Theme.TABLE_HEADER_BG);
            lbl.setForeground(Theme.TEXT_SECONDARY);
            lbl.setFont(Theme.FONT_SMALL_BOLD);
            lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)
            ));
            lbl.setHorizontalAlignment(SwingConstants.LEFT);
            return lbl;
        }
    }

    private static class ModernCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : Theme.TABLE_ALT_ROW);
                c.setForeground(Theme.TEXT_PRIMARY);
            } else {
                c.setBackground(Theme.TABLE_SELECTION_BG);
                c.setForeground(Theme.TEXT_PRIMARY);
            }
            if (c instanceof JLabel lbl) {
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                lbl.setFont(Theme.FONT_BODY);
            }
            return c;
        }
    }

    private static class BadgeCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString();
            Color rowBg = isSelected ? Theme.TABLE_SELECTION_BG : (row % 2 == 0 ? Color.WHITE : Theme.TABLE_ALT_ROW);

            Color pillBg = Theme.PRIMARY_SOFT;
            Color pillFg = Theme.PRIMARY;
            String upper = text.toUpperCase();
            if ("ACTIVE".equals(upper) || "PRESENT".equals(upper) || upper.startsWith("A")) {
                pillBg = Theme.SUCCESS_SOFT;
                pillFg = Theme.SUCCESS_DARK;
            } else if ("LEAVE".equals(upper) || "GRADUATED".equals(upper) || upper.startsWith("B")) {
                pillBg = Theme.WARNING_SOFT;
                pillFg = Theme.WARNING_DARK;
            } else if ("ABSENT".equals(upper) || "INACTIVE".equals(upper) || "F".equals(upper)) {
                pillBg = Theme.DANGER_SOFT;
                pillFg = Theme.DANGER_HOVER;
            } else if ("C".equals(upper) || "D".equals(upper)) {
                pillBg = Theme.INDIGO_SOFT;
                pillFg = Theme.INDIGO;
            }

            Color finalBg = pillBg;
            Color finalFg = pillFg;
            JLabel pill = new JLabel(text, SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(rowBg);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    int pw = Math.min(getWidth() - 16, Math.max(66, getFontMetrics(getFont()).stringWidth(getText()) + 20));
                    int ph = 24;
                    int px = 12;
                    int py = (getHeight() - ph) / 2;
                    g2.setColor(finalBg);
                    g2.fillRoundRect(px, py, pw, ph, 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            pill.setOpaque(false);
            pill.setFont(Theme.FONT_SMALL_BOLD);
            pill.setForeground(finalFg);
            pill.setHorizontalAlignment(SwingConstants.LEFT);
            pill.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 12));
            return pill;
        }
    }
}
