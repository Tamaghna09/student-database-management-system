package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Clean anti-aliased card container with rounded corners and subtle border.
 */
public class RoundedPanel extends JPanel {
    private int cornerRadius = 12;
    private Color borderColor = Theme.BORDER_LIGHT;
    private boolean drawBorder = true;

    public RoundedPanel() {
        super();
        init();
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        init();
    }

    public RoundedPanel(LayoutManager layout, int cornerRadius) {
        super(layout);
        this.cornerRadius = cornerRadius;
        init();
    }

    private void init() {
        setOpaque(false);
        setBackground(Theme.CARD_BG);
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setDrawBorder(boolean drawBorder) {
        this.drawBorder = drawBorder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, cornerRadius, cornerRadius);

        g2.setColor(getBackground());
        g2.fill(shape);

        if (drawBorder && borderColor != null) {
            g2.setColor(borderColor);
            g2.draw(shape);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
