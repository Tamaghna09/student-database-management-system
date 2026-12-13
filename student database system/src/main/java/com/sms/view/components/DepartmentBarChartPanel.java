package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Custom Graphics2D bar chart showing student distribution across departments.
 */
public class DepartmentBarChartPanel extends JPanel {
    private static final Color[] PALETTE = {
            Theme.PRIMARY,
            Theme.INDIGO,
            Theme.TEAL,
            Theme.SUCCESS,
            Theme.WARNING,
            new Color(139, 92, 246)
    };

    private Map<String, Integer> data = new LinkedHashMap<>();

    public DepartmentBarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 240));
    }

    public void setData(Map<String, Integer> data) {
        this.data = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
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

        if (data.isEmpty()) {
            g2.setFont(Theme.FONT_BODY);
            g2.setColor(Theme.TEXT_MUTED);
            String msg = "No department data available yet.";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int leftPad = 38;
        int rightPad = 18;
        int topPad = 24;
        int bottomPad = 36;
        int chartW = Math.max(50, w - leftPad - rightPad);
        int chartH = Math.max(50, h - topPad - bottomPad);

        int maxVal = 1;
        for (int val : data.values()) {
            if (val > maxVal) maxVal = val;
        }
        int step = Math.max(1, (int) Math.ceil(maxVal / 4.0));
        int niceMax = step * 4;

        // Gridlines and Y-axis ticks
        g2.setFont(Theme.FONT_SMALL);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int val = i * step;
            int y = topPad + chartH - (int) Math.round((val * 1.0 / niceMax) * chartH);
            g2.setColor(Theme.BORDER_LIGHT);
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(leftPad, y, leftPad + chartW, y);
            String tick = String.valueOf(val);
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString(tick, leftPad - fm.stringWidth(tick) - 8, y + fm.getAscent() / 2 - 1);
        }

        int count = data.size();
        int slotW = chartW / count;
        int barW = Math.min(46, Math.max(18, (int) (slotW * 0.52)));

        int idx = 0;
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            int val = entry.getValue();
            int barH = (int) Math.round((val * 1.0 / niceMax) * chartH);
            int x = leftPad + idx * slotW + (slotW - barW) / 2;
            int y = topPad + chartH - barH;

            Color barColor = PALETTE[idx % PALETTE.length];
            g2.setColor(barColor);
            if (barH > 0) {
                RoundRectangle2D bar = new RoundRectangle2D.Double(x, y, barW, barH, 8, 8);
                g2.fill(bar);
            }

            // Value above bar
            String valStr = String.valueOf(val);
            g2.setFont(Theme.FONT_SMALL_BOLD);
            g2.setColor(Theme.TEXT_PRIMARY);
            int vw = g2.getFontMetrics().stringWidth(valStr);
            g2.drawString(valStr, x + (barW - vw) / 2, Math.max(14, y - 6));

            // Dept code below bar
            String label = entry.getKey();
            g2.setFont(Theme.FONT_SMALL);
            g2.setColor(Theme.TEXT_SECONDARY);
            int lw = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, x + (barW - lw) / 2, topPad + chartH + 20);
            idx++;
        }

        g2.dispose();
    }
}
