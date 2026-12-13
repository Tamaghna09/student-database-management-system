package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/**
 * Dashboard KPI card displaying a metric, title, subtitle, and colored accent pill.
 */
public class StatCard extends RoundedPanel {
    private final JLabel valueLabel;
    private final JLabel titleLabel;
    private final JLabel subtitleLabel;

    public StatCard(String title, String value, String subtitle, Color accentColor, Color softBg, String badgeText) {
        super(new BorderLayout(12, 8));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);

        titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_SMALL_BOLD);
        titleLabel.setForeground(Theme.TEXT_SECONDARY);

        JLabel iconBadge = new JLabel(badgeText, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(softBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        iconBadge.setFont(Theme.FONT_SMALL_BOLD);
        iconBadge.setForeground(accentColor);
        iconBadge.setPreferredSize(new Dimension(38, 28));

        topRow.add(titleLabel, BorderLayout.WEST);
        topRow.add(iconBadge, BorderLayout.EAST);

        JPanel body = new JPanel(new GridLayout(2, 1, 0, 2));
        body.setOpaque(false);

        valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.FONT_KPI);
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(Theme.FONT_SMALL);
        subtitleLabel.setForeground(Theme.TEXT_MUTED);

        body.add(valueLabel);
        body.add(subtitleLabel);

        add(topRow, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    public void updateMetric(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);
    }
}
