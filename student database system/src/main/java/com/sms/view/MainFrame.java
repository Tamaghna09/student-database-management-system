package com.sms.view;

import com.sms.controller.AppController;
import com.sms.controller.ApplicationContext;
import com.sms.model.Admin;
import com.sms.view.components.ModernButton;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.SidebarPanel;
import com.sms.view.components.SidebarPanel.NavItem;
import com.sms.view.panels.*;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.EnumMap;
import java.util.Map;

/**
 * Primary authenticated desktop shell with dark navy sidebar, header bar,
 * inline toast notification banner, and CardLayout content views.
 */
public class MainFrame extends JFrame {
    private final AppController appController;
    private final ApplicationContext context;

    private final SidebarPanel sidebar;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentContainer = new JPanel(cardLayout);
    private final Map<NavItem, RefreshablePanel> panels = new EnumMap<>(NavItem.class);

    private final JLabel pageTitleLabel = new JLabel("Dashboard");
    private final JLabel institutionLabel = new JLabel();
    private final JLabel adminBadgeLabel = new JLabel();
    private final RoundedPanel notificationBanner = new RoundedPanel(new BorderLayout(10, 0), 8);
    private final JLabel notificationLabel = new JLabel();
    private Timer bannerTimer;

    public MainFrame(AppController appController, ApplicationContext context) {
        this.appController = appController;
        this.context = context;

        if (!context.getAuthService().isAuthenticated()) {
            throw new IllegalStateException("Unauthorized: Cannot initialize MainFrame without authenticated admin.");
        }

        setTitle("Student Management System — Administrator Workspace");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1024, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.MAIN_BG);

        sidebar = new SidebarPanel(this::handleNavigation);

        JPanel rightColumn = new JPanel(new BorderLayout());
        rightColumn.setBackground(Theme.MAIN_BG);
        rightColumn.add(buildTopBar(), BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setBackground(Theme.MAIN_BG);
        buildNotificationBanner();
        centerWrapper.add(notificationBanner, BorderLayout.NORTH);
        centerWrapper.add(contentContainer, BorderLayout.CENTER);

        rightColumn.add(centerWrapper, BorderLayout.CENTER);

        registerPanels();
        refreshHeaderMeta();

        root.add(sidebar, BorderLayout.WEST);
        root.add(rightColumn, BorderLayout.CENTER);
        setContentPane(root);

        handleNavigation(NavItem.DASHBOARD);
    }

    private JPanel buildTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.HEADER_BG);
        topBar.setPreferredSize(new Dimension(0, 64));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)
        ));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        pageTitleLabel.setFont(Theme.FONT_H1);
        pageTitleLabel.setForeground(Theme.TEXT_PRIMARY);
        institutionLabel.setFont(Theme.FONT_SMALL);
        institutionLabel.setForeground(Theme.TEXT_MUTED);
        left.add(pageTitleLabel);
        left.add(institutionLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        right.setOpaque(false);

        ModernButton refreshBtn = ModernButton.secondary("Refresh");
        refreshBtn.addActionListener(e -> {
            RefreshablePanel active = panels.get(sidebar.getActiveItem());
            if (active != null) {
                active.refreshData();
                showNotification("View refreshed.", true);
            }
        });

        RoundedPanel adminPill = new RoundedPanel(new BorderLayout(), 16);
        adminPill.setBackground(Theme.PRIMARY_SOFT);
        adminPill.setBorderColor(new Color(191, 219, 254));
        adminPill.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        adminBadgeLabel.setFont(Theme.FONT_SMALL_BOLD);
        adminBadgeLabel.setForeground(Theme.PRIMARY_HOVER);
        adminPill.add(adminBadgeLabel, BorderLayout.CENTER);

        right.add(refreshBtn);
        right.add(adminPill);

        topBar.add(left, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);
        return topBar;
    }

    private void buildNotificationBanner() {
        notificationBanner.setVisible(false);
        notificationBanner.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        notificationLabel.setFont(Theme.FONT_BODY_BOLD);
        ModernButton closeBanner = ModernButton.secondary("Dismiss");
        closeBanner.addActionListener(e -> notificationBanner.setVisible(false));
        notificationBanner.add(notificationLabel, BorderLayout.CENTER);
        notificationBanner.add(closeBanner, BorderLayout.EAST);
    }

    private void showNotification(String message, boolean success) {
        notificationBanner.setBackground(success ? Theme.SUCCESS_SOFT : Theme.DANGER_SOFT);
        notificationBanner.setBorderColor(success ? Theme.SUCCESS : Theme.DANGER);
        notificationLabel.setForeground(success ? Theme.SUCCESS_DARK : Theme.DANGER_HOVER);
        notificationLabel.setText((success ? "✓  " : "!  ") + message);
        notificationBanner.setVisible(true);

        if (bannerTimer != null) {
            bannerTimer.stop();
        }
        bannerTimer = new Timer(4500, e -> notificationBanner.setVisible(false));
        bannerTimer.setRepeats(false);
        bannerTimer.start();
    }

    private void refreshHeaderMeta() {
        Admin admin = context.getAuthService().getAuthenticatedAdmin();
        institutionLabel.setText(context.getSampleDataService().getInstitutionName());
        adminBadgeLabel.setText("Admin: " + admin.getFullName());
    }

    private void registerPanels() {
        addView(NavItem.DASHBOARD, new DashboardPanel(context));
        addView(NavItem.STUDENTS, new StudentsPanel(context, this::showNotification));
        addView(NavItem.DEPARTMENTS, new DepartmentsPanel(context, this::showNotification));
        addView(NavItem.COURSES, new CoursesPanel(context, this::showNotification));
        addView(NavItem.ATTENDANCE, new AttendancePanel(context, this::showNotification));
        addView(NavItem.ACADEMIC_RECORDS, new AcademicRecordsPanel(context, this::showNotification));
        addView(NavItem.REPORTS, new ReportsPanel(context, this::showNotification));
        addView(NavItem.SETTINGS, new SettingsPanel(context, this::showNotification, this::refreshHeaderMeta));
    }

    private <T extends JPanel & RefreshablePanel> void addView(NavItem item, T panel) {
        panels.put(item, panel);
        contentContainer.add(panel, item.name());
    }

    private void handleNavigation(NavItem item) {
        if (!context.getAuthService().isAuthenticated()) {
            appController.showLoginScreen();
            return;
        }
        if (item == NavItem.LOGOUT) {
            appController.logout();
            return;
        }
        sidebar.setActiveItem(item);
        pageTitleLabel.setText(item.getLabel());
        RefreshablePanel panel = panels.get(item);
        if (panel != null) {
            panel.refreshData();
        }
        cardLayout.show(contentContainer, item.name());
    }
}
