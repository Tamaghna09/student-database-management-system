package com.sms.controller;

import com.sms.model.Admin;
import com.sms.view.LoginFrame;
import com.sms.view.MainFrame;
import com.sms.view.dialogs.ChangePasswordDialog;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Coordinates authentication state, screen transitions, and unauthorized access protection.
 */
public class AppController {
    private final ApplicationContext context;
    private LoginFrame loginFrame;
    private MainFrame mainFrame;

    public AppController(ApplicationContext context) {
        this.context = context;
    }

    public void start() {
        SwingUtilities.invokeLater(this::showLoginScreen);
    }

    public void showLoginScreen() {
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        loginFrame = new LoginFrame(this, context);
        loginFrame.setVisible(true);
    }

    public void onLoginSuccess(Admin admin) {
        if (admin.isMustChangePassword()) {
            ChangePasswordDialog dialog = new ChangePasswordDialog(
                    loginFrame,
                    context.getAuthService(),
                    admin,
                    true
            );
            dialog.setVisible(true);
            if (!dialog.isPasswordChanged()) {
                // User cancelled mandatory first-login password change -> revoke session
                context.getAuthService().logout();
                JOptionPane.showMessageDialog(
                        loginFrame,
                        "You must change the default administrator password before accessing the dashboard.",
                        "Password Change Required",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
        }
        openMainDashboard();
    }

    public void openMainDashboard() {
        if (!context.getAuthService().isAuthenticated()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Unauthorized access detected. Please log in first.",
                    "Access Denied",
                    JOptionPane.ERROR_MESSAGE
            );
            showLoginScreen();
            return;
        }
        if (loginFrame != null) {
            loginFrame.dispose();
            loginFrame = null;
        }
        mainFrame = new MainFrame(this, context);
        mainFrame.setVisible(true);
    }

    public void logout() {
        int choice = JOptionPane.showConfirmDialog(
                mainFrame,
                "Are you sure you want to log out of the Student Management System?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            context.getAuthService().logout();
            showLoginScreen();
        }
    }
}
