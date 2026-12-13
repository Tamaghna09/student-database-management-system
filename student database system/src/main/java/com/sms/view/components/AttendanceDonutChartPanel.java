package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

/**
 * Custom Graphics2D donut chart showing Present / Absent / Leave attendance breakdown.
 */
public class AttendanceDonutChartPanel extends JPanel {
    private int present;
    private int absent;
    private int leave;

    public AttendanceDonutChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 240));
    }

    public void setData(int present, int absent, int leave) {
        this.present = Math.max(0, present);
        this.absent = Math.max(0, absent);
        this.leave = Math.max(0, leave);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int total = present + absent + leave;

        if (total == 0) {
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.TEXT_MUTED);
            String msg = "No attendance records recorded yet.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int diameter = Math.min(Math.max(120, Math.min(w - 170, h - 30)), 180);
        int cx = 24;
        int cy = (h - diameter) / 2;

        double startAngle = 90.0;
        double presentAngle = (present * 360.0) / total;
        double absentAngle = (absent * 360.0) / total;
        double leaveAngle = 360.0 - presentAngle - absentAngle;

        drawSlice(g2, cx, cy, diameter, startAngle, -presentAngle, Theme.SUCCESS);
        drawSlice(g2, cx, cy, diameter, startAngle - presentAngle, -absentAngle, Theme.DANGER);
        drawSlice(g2, cx, cy, diameter, startAngle - presentAngle - absentAngle, -leaveAngle, Theme.WARNING);

        // Inner donut cutout
        int innerD = (int) (diameter * 0.60);
        int ix = cx + (diameter - innerD) / 2;
        int iy = cy + (diameter - innerD) / 2;
        g2.setColor(Theme.CARD_BG);
        g2.fill(new Ellipse2D.Double(ix, iy, innerD, innerD));

        // Center percentage
        double rate = (present * 100.0) / total;
        String rateStr = String.format("%.1f%%", rate);
        g2.setFont(Theme.FONT_H1);
        g2.setColor(Theme.TEXT_PRIMARY);
        FontMetrics fmBig = g2.getFontMetrics();
        g2.drawString(rateStr, cx + (diameter - fmBig.stringWidth(rateStr)) / 2, cy + diameter / 2 + 4);

        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        String sub = "Present Rate";
        FontMetrics fmSmall = g2.getFontMetrics();
        g2.drawString(sub, cx + (diameter - fmSmall.stringWidth(sub)) / 2, cy + diameter / 2 + 22);

        // Legend on the right
        int lx = cx + diameter + 28;
        int ly = cy + diameter / 2 - 36;
        drawLegendItem(g2, lx, ly, Theme.SUCCESS, "Present", present, total);
        drawLegendItem(g2, lx, ly + 30, Theme.DANGER, "Absent", absent, total);
        drawLegendItem(g2, lx, ly + 60, Theme.WARNING, "On Leave", leave, total);

        g2.dispose();
    }

    private void drawSlice(Graphics2D g2, int x, int y, int d, double start, double extent, Color color) {
        if (Math.abs(extent) < 0.01) return;
        g2.setColor(color);
        g2.fill(new Arc2D.Double(x, y, d, d, start, extent, Arc2D.PIE));
    }

    private void drawLegendItem(Graphics2D g2, int x, int y, Color color, String label, int count, int total) {
        g2.setColor(color);
        g2.fillRoundRect(x, y, 12, 12, 4, 4);
        double pct = (count * 100.0) / total;
        g2.setFont(Theme.FONT_BODY_BOLD);
        g2.setColor(Theme.TEXT_PRIMARY);
        g2.drawString(label, x + 20, y + 11);

        g2.setFont(Theme.FONT_SMALL);
        g2.setColor(Theme.TEXT_MUTED);
        g2.drawString(count + " (" + String.format("%.1f%%", pct) + ")", x + 20, y + 25);
    }
}
