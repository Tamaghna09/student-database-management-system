package com.sms;

import com.sms.controller.AppController;
import com.sms.controller.ApplicationContext;
import com.sms.database.DatabaseManager;
import com.sms.view.theme.Theme;

import javax.swing.JOptionPane;

/**
 * Application entry point for the Student Management System.
 */
public class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        Theme.applyGlobalDefaults();

        try {
            ApplicationContext context = new ApplicationContext(DatabaseManager.getInstance());
            AppController controller = new AppController(context);
            controller.start();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    null,
                    "Failed to start Student Management System:\n" + e.getMessage(),
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
    }
}
