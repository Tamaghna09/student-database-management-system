package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom styled rounded button with semantic variants and hover feedback.
 */
public class ModernButton extends JButton {
    public enum Variant {
        PRIMARY, SECONDARY, SUCCESS, DANGER, OUTLINE
    }

    private final Variant variant;
    private boolean hovered = false;
    private boolean pressed = false;
    private int cornerRadius = 8;

    public ModernButton(String text, Variant variant) {
        super(text);
        this.variant = variant;
        setFont(Theme.FONT_BODY_BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(8, 16, 8, 16));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public static ModernButton primary(String text) { return new ModernButton(text, Variant.PRIMARY); }
    public static ModernButton secondary(String text) { return new ModernButton(text, Variant.SECONDARY); }
    public static ModernButton success(String text) { return new ModernButton(text, Variant.SUCCESS); }
    public static ModernButton danger(String text) { return new ModernButton(text, Variant.DANGER); }
    public static ModernButton outline(String text) { return new ModernButton(text, Variant.OUTLINE); }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color bg;
        Color fg;
        Color border = null;

        switch (variant) {
            case PRIMARY -> {
                bg = !isEnabled() ? new Color(147, 197, 253)
                        : pressed ? Theme.PRIMARY_HOVER.darker()
                        : hovered ? Theme.PRIMARY_HOVER : Theme.PRIMARY;
                fg = Color.WHITE;
            }
            case SUCCESS -> {
                bg = !isEnabled() ? new Color(167, 243, 208)
                        : hovered ? Theme.SUCCESS_DARK : Theme.SUCCESS;
                fg = Color.WHITE;
            }
            case DANGER -> {
                bg = !isEnabled() ? new Color(252, 165, 165)
                        : hovered ? Theme.DANGER_HOVER : Theme.DANGER;
                fg = Color.WHITE;
            }
            case SECONDARY -> {
                bg = hovered ? new Color(226, 232, 240) : new Color(241, 245, 249);
                fg = Theme.TEXT_PRIMARY;
                border = Theme.BORDER_LIGHT;
            }
            case OUTLINE -> {
                bg = hovered ? Theme.PRIMARY_SOFT : Color.WHITE;
                fg = Theme.PRIMARY;
                border = Theme.PRIMARY;
            }
            default -> {
                bg = Theme.PRIMARY;
                fg = Color.WHITE;
            }
        }

        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, cornerRadius, cornerRadius);
        g2.setColor(bg);
        g2.fill(shape);
        if (border != null) {
            g2.setColor(border);
            g2.draw(shape);
        }
        setForeground(fg);
        g2.dispose();
        super.paintComponent(g);
    }
}
