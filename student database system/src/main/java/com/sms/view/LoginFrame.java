package com.sms.view;

import com.sms.controller.AppController;
import com.sms.controller.ApplicationContext;
import com.sms.model.Admin;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernPasswordField;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.RoundedPanel;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Arrays;

/**
 * Administrator login window with dark navy branding panel and PBKDF2 authentication.
 */
public class LoginFrame extends JFrame {
    private final AppController controller;
    private final ApplicationContext context;
    private final ModernTextField usernameField;
    private final ModernPasswordField passwordField;
    private final JLabel errorLabel;

    public LoginFrame(AppController controller, ApplicationContext context) {
        this.controller = controller;
        this.context = context;

        setTitle("Student Management System — Administrator Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 560);
        setMinimumSize(new Dimension(780, 480));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));

        // Left dark navy branding panel
        JPanel leftPanel = new JPanel();
        leftPanel.setBackground(Theme.SIDEBAR_BG);
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(48, 44, 44, 44));

        JLabel appTag = new JLabel("COLLEGE ADMINISTRATION SUITE");
        appTag.setFont(Theme.FONT_SMALL_BOLD);
        appTag.setForeground(Theme.SIDEBAR_ACCENT);

        JLabel heroTitle = new JLabel("<html>Student Management<br>& Academic Portal</html>");
        heroTitle.setFont(new java.awt.Font(Theme.FONT_FAMILY, java.awt.Font.BOLD, 28));
        heroTitle.setForeground(Color.WHITE);

        JLabel heroDesc = new JLabel("<html>Manage student admissions, departments, courses, daily attendance, examination grades, and analytical CSV reports — completely offline with SQLite.</html>");
        heroDesc.setFont(Theme.FONT_BODY);
        heroDesc.setForeground(Theme.SIDEBAR_TEXT);

        leftPanel.add(appTag);
        leftPanel.add(Box.createVerticalStrut(14));
        leftPanel.add(heroTitle);
        leftPanel.add(Box.createVerticalStrut(16));
        leftPanel.add(heroDesc);
        leftPanel.add(Box.createVerticalStrut(28));

        leftPanel.add(buildFeaturePill("PBKDF2-SHA256 Secured Authentication"));
        leftPanel.add(Box.createVerticalStrut(10));
        leftPanel.add(buildFeaturePill("Relational SQLite Database with Foreign Keys"));
        leftPanel.add(Box.createVerticalStrut(10));
        leftPanel.add(buildFeaturePill("Live Dashboard Charts & CSV Reporting"));
        leftPanel.add(Box.createVerticalGlue());

        JLabel footerNote = new JLabel("Java 21 • Swing • SQLite JDBC");
        footerNote.setFont(Theme.FONT_SMALL);
        footerNote.setForeground(Theme.SIDEBAR_MUTED);
        leftPanel.add(footerNote);

        // Right login form panel
        JPanel rightContainer = new JPanel(new GridBagLayout());
        rightContainer.setBackground(Theme.MAIN_BG);
        rightContainer.setBorder(BorderFactory.createEmptyBorder(30, 36, 30, 36));

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16), 14);
        card.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        card.setPreferredSize(new Dimension(380, 420));

        JPanel formHeader = new JPanel();
        formHeader.setOpaque(false);
        formHeader.setLayout(new BoxLayout(formHeader, BoxLayout.Y_AXIS));

        JLabel signInTitle = new JLabel("Administrator Sign In");
        signInTitle.setFont(Theme.FONT_H1);
        signInTitle.setForeground(Theme.TEXT_PRIMARY);

        JLabel signInSub = new JLabel("Enter your credentials to access the dashboard");
        signInSub.setFont(Theme.FONT_SMALL);
        signInSub.setForeground(Theme.TEXT_MUTED);

        formHeader.add(signInTitle);
        formHeader.add(Box.createVerticalStrut(4));
        formHeader.add(signInSub);

        JPanel formFields = new JPanel(new GridBagLayout());
        formFields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel userLbl = new JLabel("Username");
        userLbl.setFont(Theme.FONT_SMALL_BOLD);
        userLbl.setForeground(Theme.TEXT_SECONDARY);
        formFields.add(userLbl, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        usernameField = new ModernTextField(20);
        usernameField.setPlaceholder("Enter username");
        formFields.add(usernameField, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(Theme.FONT_SMALL_BOLD);
        passLbl.setForeground(Theme.TEXT_SECONDARY);
        formFields.add(passLbl, gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 8, 0);
        passwordField = new ModernPasswordField(20);
        passwordField.setPlaceholder("Enter password");
        formFields.add(passwordField, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 10, 0);
        JCheckBox showPass = new JCheckBox("Show password");
        showPass.setOpaque(false);
        showPass.setFont(Theme.FONT_SMALL);
        showPass.setForeground(Theme.TEXT_SECONDARY);
        char defaultEcho = passwordField.getEchoChar();
        showPass.addActionListener(e -> passwordField.setEchoChar(showPass.isSelected() ? (char) 0 : defaultEcho));
        formFields.add(showPass, gbc);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 10, 0);
        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        formFields.add(errorLabel, gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(4, 0, 0, 0);
        ModernButton loginBtn = ModernButton.primary("Sign In to Dashboard");
        loginBtn.setPreferredSize(new Dimension(200, 40));
        loginBtn.addActionListener(e -> attemptLogin());
        formFields.add(loginBtn, gbc);
        getRootPane().setDefaultButton(loginBtn);

        JPanel hintPanel = new JPanel(new BorderLayout());
        hintPanel.setOpaque(false);
        if (context.getAuthService().isInitialSetupPending()) {
            RoundedPanel infoBox = new RoundedPanel(new BorderLayout(), 8);
            infoBox.setBackground(Theme.PRIMARY_SOFT);
            infoBox.setBorderColor(new Color(191, 219, 254));
            infoBox.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            JLabel hint = new JLabel("<html><b>Initial Login:</b> Username <code>admin</code> / Password <code>Admin@123</code><br>Password change is required after first sign-in.</html>");
            hint.setFont(Theme.FONT_SMALL);
            hint.setForeground(Theme.PRIMARY_HOVER);
            infoBox.add(hint, BorderLayout.CENTER);
            hintPanel.add(infoBox, BorderLayout.CENTER);
        } else {
            JLabel secureNote = new JLabel("Protected administrator workspace", SwingConstants.CENTER);
            secureNote.setFont(Theme.FONT_SMALL);
            secureNote.setForeground(Theme.TEXT_MUTED);
            hintPanel.add(secureNote, BorderLayout.CENTER);
        }

        card.add(formHeader, BorderLayout.NORTH);
        card.add(formFields, BorderLayout.CENTER);
        card.add(hintPanel, BorderLayout.SOUTH);

        rightContainer.add(card);

        root.add(leftPanel);
        root.add(rightContainer);
        setContentPane(root);
    }

    private JPanel buildFeaturePill(String text) {
        RoundedPanel pill = new RoundedPanel(new BorderLayout(), 8);
        pill.setBackground(Theme.SIDEBAR_HOVER);
        pill.setBorderColor(new Color(51, 65, 85));
        pill.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        pill.setMaximumSize(new Dimension(380, 42));
        pill.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lbl = new JLabel("•  " + text);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Color.WHITE);
        pill.add(lbl, BorderLayout.CENTER);
        return pill;
    }

    private void attemptLogin() {
        errorLabel.setText(" ");
        char[] password = passwordField.getPassword();
        try {
            Admin admin = context.getAuthService().login(usernameField.getText(), password);
            Arrays.fill(password, '\0');
            passwordField.setText("");
            controller.onLoginSuccess(admin);
        } catch (Exception ex) {
            Arrays.fill(password, '\0');
            errorLabel.setText(ex.getMessage());
        }
    }
}
