package com.sms.view.theme;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * Centralized design tokens (colors, typography, spacing, borders) for the application.
 */
public final class Theme {
    // Sidebar (Dark Navy)
    public static final Color SIDEBAR_BG = new Color(15, 23, 42);
    public static final Color SIDEBAR_BORDER = new Color(30, 41, 59);
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);
    public static final Color SIDEBAR_ACTIVE_BG = new Color(30, 58, 138, 95);
    public static final Color SIDEBAR_ACCENT = new Color(59, 130, 246);
    public static final Color SIDEBAR_TEXT = new Color(203, 213, 225);
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);

    // Main Content (Light Slate)
    public static final Color MAIN_BG = new Color(241, 245, 249);
    public static final Color HEADER_BG = Color.WHITE;
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TABLE_HEADER_BG = new Color(248, 250, 252);
    public static final Color TABLE_ALT_ROW = new Color(249, 250, 251);
    public static final Color TABLE_SELECTION_BG = new Color(239, 246, 255);
    public static final Color BORDER_LIGHT = new Color(226, 232, 240);
    public static final Color BORDER_FOCUS = new Color(37, 99, 235);

    // Text Hierarchy
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    // Brand & Semantic Colors
    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color PRIMARY_HOVER = new Color(29, 78, 216);
    public static final Color PRIMARY_SOFT = new Color(239, 246, 255);

    public static final Color INDIGO = new Color(79, 70, 229);
    public static final Color INDIGO_SOFT = new Color(238, 242, 255);

    public static final Color TEAL = new Color(13, 148, 136);
    public static final Color TEAL_SOFT = new Color(240, 253, 250);

    public static final Color SUCCESS = new Color(16, 185, 129);
    public static final Color SUCCESS_DARK = new Color(5, 150, 105);
    public static final Color SUCCESS_SOFT = new Color(236, 253, 245);

    public static final Color WARNING = new Color(245, 158, 11);
    public static final Color WARNING_DARK = new Color(217, 119, 6);
    public static final Color WARNING_SOFT = new Color(255, 251, 235);

    public static final Color DANGER = new Color(239, 68, 68);
    public static final Color DANGER_HOVER = new Color(220, 38, 38);
    public static final Color DANGER_SOFT = new Color(254, 242, 242);

    public static final String FONT_FAMILY = resolveFontFamily();

    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_H1 = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_H2 = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_H3 = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_KPI = new Font(FONT_FAMILY, Font.BOLD, 28);
    public static final Font FONT_MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    public static final Border EMPTY_16 = BorderFactory.createEmptyBorder(16, 16, 16, 16);
    public static final Border EMPTY_20 = BorderFactory.createEmptyBorder(20, 20, 20, 20);

    private Theme() {
    }

    private static String resolveFontFamily() {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String preferred : new String[]{"Segoe UI", "Inter", "SF Pro Text", "Roboto"}) {
            if (Arrays.asList(available).contains(preferred)) {
                return preferred;
            }
        }
        return Font.SANS_SERIF;
    }

    public static void applyGlobalDefaults() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", MAIN_BG);
        UIManager.put("OptionPane.background", CARD_BG);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("TableHeader.font", FONT_SMALL_BOLD);
        UIManager.put("TabbedPane.font", FONT_BODY_BOLD);
    }
}
