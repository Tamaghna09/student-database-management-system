package com.sms.view.components;

import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Dark navy sidebar navigation menu with 9 sections matching the specification.
 */
public class SidebarPanel extends JPanel {
    public enum NavItem {
        DASHBOARD("Dashboard", "DB"),
        STUDENTS("Students", "ST"),
        DEPARTMENTS("Departments", "DP"),
        COURSES("Courses", "CR"),
        ATTENDANCE("Attendance", "AT"),
        ACADEMIC_RECORDS("Academic Records", "AC"),
        REPORTS("Reports", "RP"),
        SETTINGS("Settings", "ST"),
        LOGOUT("Logout", "LO");

        private final String label;
        private final String tag;

        NavItem(String label, String tag) {
            this.label = label;
            this.tag = tag;
        }

        public String getLabel() { return label; }
        public String getTag() { return tag; }
    }

    private final Map<NavItem, NavButton> buttons = new LinkedHashMap<>();
    private NavItem activeItem = NavItem.DASHBOARD;
    private Consumer<NavItem> onNavigate;

    public SidebarPanel(Consumer<NavItem> onNavigate) {
        this.onNavigate = onNavigate;
        setPreferredSize(new Dimension(245, 0));
        setBackground(Theme.SIDEBAR_BG);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.SIDEBAR_BORDER));

        add(buildBrandHeader(), BorderLayout.NORTH);
        add(buildMenuList(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        setActiveItem(NavItem.DASHBOARD);
    }

    private JPanel buildBrandHeader() {
        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.SIDEBAR_BORDER),
                BorderFactory.createEmptyBorder(20, 20, 18, 20)
        ));

        JLabel badge = new JLabel("SMS PRO");
        badge.setFont(Theme.FONT_SMALL_BOLD);
        badge.setForeground(Theme.SIDEBAR_ACCENT);

        JLabel title = new JLabel("Campus Manager");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Student Administration Suite");
        sub.setFont(Theme.FONT_SMALL);
        sub.setForeground(Theme.SIDEBAR_MUTED);

        brand.add(badge);
        brand.add(Box.createVerticalStrut(4));
        brand.add(title);
        brand.add(Box.createVerticalStrut(2));
        brand.add(sub);
        return brand;
    }

    private JPanel buildMenuList() {
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));

        for (NavItem item : NavItem.values()) {
            if (item == NavItem.SETTINGS) {
                list.add(Box.createVerticalGlue());
                JPanel divider = new JPanel();
                divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                divider.setPreferredSize(new Dimension(200, 1));
                divider.setBackground(Theme.SIDEBAR_BORDER);
                list.add(divider);
                list.add(Box.createVerticalStrut(10));
            }
            NavButton btn = new NavButton(item);
            btn.addActionListener(e -> {
                if (item != NavItem.LOGOUT) {
                    setActiveItem(item);
                }
                if (onNavigate != null) {
                    onNavigate.accept(item);
                }
            });
            buttons.put(item, btn);
            list.add(btn);
            list.add(Box.createVerticalStrut(4));
        }
        return list;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_BORDER),
                BorderFactory.createEmptyBorder(12, 20, 14, 20)
        ));
        JLabel ver = new JLabel("Java 21 • SQLite Offline DB");
        ver.setFont(Theme.FONT_SMALL);
        ver.setForeground(Theme.SIDEBAR_MUTED);
        footer.add(ver, BorderLayout.CENTER);
        return footer;
    }

    public void setActiveItem(NavItem item) {
        this.activeItem = item;
        for (Map.Entry<NavItem, NavButton> entry : buttons.entrySet()) {
            entry.getValue().setActive(entry.getKey() == item);
        }
        repaint();
    }

    public NavItem getActiveItem() {
        return activeItem;
    }

    private static class NavButton extends JButton {
        private final NavItem item;
        private boolean active = false;
        private boolean hovered = false;

        NavButton(NavItem item) {
            super(item.getLabel());
            this.item = item;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(220, 42));
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(Theme.FONT_BODY_BOLD);
            setForeground(item == NavItem.LOGOUT ? new Color(252, 165, 165) : Theme.SIDEBAR_TEXT);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 14));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            if (item != NavItem.LOGOUT) {
                setForeground(active ? Color.WHITE : Theme.SIDEBAR_TEXT);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (active) {
                g2.setColor(Theme.SIDEBAR_ACTIVE_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(Theme.SIDEBAR_ACCENT);
                g2.fillRoundRect(0, 6, 4, getHeight() - 12, 4, 4);
            } else if (hovered) {
                g2.setColor(Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }
}
