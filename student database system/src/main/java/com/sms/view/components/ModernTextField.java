package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Clean rounded text field with focus ring and placeholder support.
 */
public class ModernTextField extends JTextField {
    private String placeholder = "";
    private boolean focused = false;

    public ModernTextField() {
        this(20);
    }

    public ModernTextField(int columns) {
        super(columns);
        setOpaque(false);
        setFont(Theme.FONT_BODY);
        setForeground(Theme.TEXT_PRIMARY);
        setCaretColor(Theme.PRIMARY);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focused = false;
                repaint();
            }
        });
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D rect = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 8, 8);
        g2.setColor(isEditable() && isEnabled() ? Color.WHITE : new Color(248, 250, 252));
        g2.fill(rect);
        g2.setColor(focused ? Theme.BORDER_FOCUS : Theme.BORDER_LIGHT);
        g2.draw(rect);
        g2.dispose();

        super.paintComponent(g);

        if (getText().isEmpty() && !placeholder.isEmpty() && !focused) {
            Graphics2D gp = (Graphics2D) g.create();
            gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            gp.setColor(Theme.TEXT_MUTED);
            gp.setFont(getFont());
            int y = (getHeight() + gp.getFontMetrics().getAscent() - gp.getFontMetrics().getDescent()) / 2;
            gp.drawString(placeholder, 12, y);
            gp.dispose();
        }
    }
}
