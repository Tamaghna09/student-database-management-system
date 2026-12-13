package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.Admin;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.dialogs.ChangePasswordDialog;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.function.BiConsumer;

/**
 * System Settings view: Administrator account security, institution name,
 * SQLite storage details, and Sample Demonstration Data management.
 */
public class SettingsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;
    private final Runnable headerRefreshCallback;

    private final ModernTextField adminNameField = new ModernTextField(22);
    private final ModernTextField institutionField = new ModernTextField(26);
    private final JLabel usernameValueLabel = new JLabel();
    private final JLabel lastLoginLabel = new JLabel();
    private final JLabel sampleStatusLabel = new JLabel();
    private final JLabel dbPathLabel = new JLabel();
    private final ModernButton removeSampleBtn = ModernButton.danger("Remove Sample Data");
    private final ModernButton restoreSampleBtn = ModernButton.outline("Restore Sample Data");

    public SettingsPanel(ApplicationContext context,
                         BiConsumer<String, Boolean> notifier,
                         Runnable headerRefreshCallback) {
        this.context = context;
        this.notifier = notifier;
        this.headerRefreshCallback = headerRefreshCallback;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);

        // Card 1: Administrator Profile & Security
        RoundedPanel adminCard = new RoundedPanel(new BorderLayout(0, 12));
        adminCard.setBorder(Theme.EMPTY_20);
        JLabel adminTitle = new JLabel("Administrator Account & Security");
        adminTitle.setFont(Theme.FONT_H2);
        adminTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel adminBody = new JPanel();
        adminBody.setOpaque(false);
        adminBody.setLayout(new BoxLayout(adminBody, BoxLayout.Y_AXIS));
        usernameValueLabel.setFont(Theme.FONT_BODY_BOLD);
        usernameValueLabel.setForeground(Theme.PRIMARY);
        lastLoginLabel.setFont(Theme.FONT_SMALL);
        lastLoginLabel.setForeground(Theme.TEXT_MUTED);

        adminBody.add(usernameValueLabel);
        adminBody.add(Box.createVerticalStrut(4));
        adminBody.add(lastLoginLabel);
        adminBody.add(Box.createVerticalStrut(14));
        adminBody.add(UiUtil.formLabel("Display Name"));
        adminBody.add(Box.createVerticalStrut(4));
        adminBody.add(adminNameField);

        JPanel adminActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        adminActions.setOpaque(false);
        ModernButton changePwdBtn = ModernButton.outline("Change Password");
        changePwdBtn.addActionListener(e -> openChangePassword());
        ModernButton saveProfileBtn = ModernButton.primary("Save Profile");
        saveProfileBtn.addActionListener(e -> saveAdminProfile());
        adminActions.add(changePwdBtn);
        adminActions.add(saveProfileBtn);

        adminCard.add(adminTitle, BorderLayout.NORTH);
        adminCard.add(adminBody, BorderLayout.CENTER);
        adminCard.add(adminActions, BorderLayout.SOUTH);

        // Card 2: Institution Configuration
        RoundedPanel instCard = new RoundedPanel(new BorderLayout(0, 12));
        instCard.setBorder(Theme.EMPTY_20);
        JLabel instTitle = new JLabel("Institution Preferences");
        instTitle.setFont(Theme.FONT_H2);
        instTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel instBody = new JPanel();
        instBody.setOpaque(false);
        instBody.setLayout(new BoxLayout(instBody, BoxLayout.Y_AXIS));
        JLabel instDesc = new JLabel("<html>Customize the college/institution title displayed in the application header.</html>");
        instDesc.setFont(Theme.FONT_SMALL);
        instDesc.setForeground(Theme.TEXT_MUTED);
        instBody.add(instDesc);
        instBody.add(Box.createVerticalStrut(14));
        instBody.add(UiUtil.formLabel("Institution Name"));
        instBody.add(Box.createVerticalStrut(4));
        instBody.add(institutionField);
        instBody.add(Box.createVerticalGlue());

        JPanel instActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        instActions.setOpaque(false);
        ModernButton saveInstBtn = ModernButton.primary("Save Institution Name");
        saveInstBtn.addActionListener(e -> saveInstitution());
        instActions.add(saveInstBtn);

        instCard.add(instTitle, BorderLayout.NORTH);
        instCard.add(instBody, BorderLayout.CENTER);
        instCard.add(instActions, BorderLayout.SOUTH);

        // Card 3: Demonstration Sample Data Management
        RoundedPanel sampleCard = new RoundedPanel(new BorderLayout(0, 12));
        sampleCard.setBorder(Theme.EMPTY_20);
        JLabel sampleTitle = new JLabel("Demonstration Sample Data");
        sampleTitle.setFont(Theme.FONT_H2);
        sampleTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel sampleBody = new JPanel();
        sampleBody.setOpaque(false);
        sampleBody.setLayout(new BoxLayout(sampleBody, BoxLayout.Y_AXIS));
        sampleStatusLabel.setFont(Theme.FONT_BODY_BOLD);
        JLabel sampleInfo = new JLabel("<html>Sample departments, courses, 15 students, attendance, and exam records are preloaded for demonstration. Removing sample data preserves your administrator account and any records you created manually.</html>");
        sampleInfo.setFont(Theme.FONT_SMALL);
        sampleInfo.setForeground(Theme.TEXT_SECONDARY);
        sampleBody.add(sampleStatusLabel);
        sampleBody.add(Box.createVerticalStrut(10));
        sampleBody.add(sampleInfo);

        JPanel sampleActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sampleActions.setOpaque(false);
        restoreSampleBtn.addActionListener(e -> restoreSampleData());
        removeSampleBtn.addActionListener(e -> removeSampleData());
        sampleActions.add(restoreSampleBtn);
        sampleActions.add(removeSampleBtn);

        sampleCard.add(sampleTitle, BorderLayout.NORTH);
        sampleCard.add(sampleBody, BorderLayout.CENTER);
        sampleCard.add(sampleActions, BorderLayout.SOUTH);

        // Card 4: Offline SQLite Database Info
        RoundedPanel dbCard = new RoundedPanel(new BorderLayout(0, 12));
        dbCard.setBorder(Theme.EMPTY_20);
        JLabel dbTitle = new JLabel("Offline SQLite Database");
        dbTitle.setFont(Theme.FONT_H2);
        dbTitle.setForeground(Theme.TEXT_PRIMARY);

        JPanel dbBody = new JPanel();
        dbBody.setOpaque(false);
        dbBody.setLayout(new BoxLayout(dbBody, BoxLayout.Y_AXIS));
        dbPathLabel.setFont(Theme.FONT_SMALL);
        dbPathLabel.setForeground(Theme.TEXT_SECONDARY);
        JLabel securityNote = new JLabel("<html>• Foreign Key Constraints: Enabled (PRAGMA foreign_keys = ON)<br>"
                + "• Password Hashing: PBKDF2WithHmacSHA256 (65,536 iterations)<br>"
                + "• Persistence: Automatic local SQLite file storage across restarts</html>");
        securityNote.setFont(Theme.FONT_SMALL);
        securityNote.setForeground(Theme.TEXT_MUTED);
        dbBody.add(dbPathLabel);
        dbBody.add(Box.createVerticalStrut(12));
        dbBody.add(securityNote);

        dbCard.add(dbTitle, BorderLayout.NORTH);
        dbCard.add(dbBody, BorderLayout.CENTER);

        grid.add(adminCard);
        grid.add(instCard);
        grid.add(sampleCard);
        grid.add(dbCard);

        add(grid, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Admin admin = context.getAuthService().getAuthenticatedAdmin();
        usernameValueLabel.setText("Signed in as: " + admin.getUsername());
        lastLoginLabel.setText("Last login: " + (admin.getLastLoginAt() == null ? "Current session" : admin.getLastLoginAt()));
        adminNameField.setText(admin.getFullName());

        institutionField.setText(context.getSampleDataService().getInstitutionName());

        boolean hasSample = context.getSampleDataService().hasSampleData();
        sampleStatusLabel.setText(hasSample ? "Status: Sample data is currently loaded" : "Status: Sample data is not present");
        sampleStatusLabel.setForeground(hasSample ? Theme.SUCCESS_DARK : Theme.TEXT_MUTED);
        removeSampleBtn.setEnabled(hasSample);
        restoreSampleBtn.setEnabled(!hasSample);

        int totalStudents = context.getSampleDataService().countAllRecordsForSummary();
        dbPathLabel.setText("<html><b>Database File:</b><br>" + context.getDatabaseManager().getDbFilePath()
                + "<br><br><b>Total Student Records:</b> " + totalStudents + "</html>");
    }

    private void saveAdminProfile() {
        try {
            Admin admin = context.getAuthService().getAuthenticatedAdmin();
            context.getAuthService().updateProfile(admin.getId(), adminNameField.getText());
            headerRefreshCallback.run();
            refreshData();
            notifier.accept("Administrator profile updated.", true);
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openChangePassword() {
        Admin admin = context.getAuthService().getAuthenticatedAdmin();
        Window owner = SwingUtilities.getWindowAncestor(this);
        ChangePasswordDialog dlg = new ChangePasswordDialog(owner, context.getAuthService(), admin, false);
        dlg.setVisible(true);
        if (dlg.isPasswordChanged()) {
            notifier.accept("Administrator password updated.", true);
        }
    }

    private void saveInstitution() {
        String name = institutionField.getText().trim();
        if (name.isEmpty()) {
            UiUtil.showError(this, "Institution name cannot be empty.");
            return;
        }
        context.getSampleDataService().setInstitutionName(name);
        headerRefreshCallback.run();
        notifier.accept("Institution name saved.", true);
    }

    private void removeSampleData() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove all demonstration sample data?\nYour administrator account and manually added records will be preserved.",
                "Remove Sample Data",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            context.getSampleDataService().removeSampleData();
            refreshData();
            notifier.accept("Sample demonstration data removed.", true);
        }
    }

    private void restoreSampleData() {
        context.getSampleDataService().restoreSampleData();
        refreshData();
        notifier.accept("Sample demonstration data restored.", true);
    }
}
