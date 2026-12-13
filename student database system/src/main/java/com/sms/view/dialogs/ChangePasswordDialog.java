package com.sms.view.dialogs;

import com.sms.model.Admin;
import com.sms.service.AuthService;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernPasswordField;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.Arrays;

/**
 * Modal dialog for changing the administrator password (mandatory on first login or from Settings).
 */
public class ChangePasswordDialog extends JDialog {
    private final AuthService authService;
    private final Admin admin;
    private final ModernPasswordField currentField = new ModernPasswordField(22);
    private final ModernPasswordField newField = new ModernPasswordField(22);
    private final ModernPasswordField confirmField = new ModernPasswordField(22);
    private final JLabel errorLabel = new JLabel(" ");
    private boolean passwordChanged = false;

    public ChangePasswordDialog(Window owner, AuthService authService, Admin admin, boolean mandatoryFirstLogin) {
        super(owner, mandatoryFirstLogin ? "First Login — Password Change Required" : "Change Password", ModalityType.APPLICATION_MODAL);
        this.authService = authService;
        this.admin = admin;

        setSize(450, 390);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(mandatoryFirstLogin ? "Update Default Password" : "Change Administrator Password");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(mandatoryFirstLogin
                ? "For security, please set a new password before entering the dashboard."
                : "Password requires 8+ chars with uppercase, lowercase, and a digit.");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_MUTED);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        addRow(form, gbc, 0, "Current Password", currentField);
        addRow(form, gbc, 2, "New Password (min 8 chars, A-Z, a-z, 0-9)", newField);
        addRow(form, gbc, 4, "Confirm New Password", confirmField);

        gbc.gridy = 6;
        gbc.insets = new Insets(4, 0, 0, 0);
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        form.add(errorLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        ModernButton cancelBtn = ModernButton.secondary(mandatoryFirstLogin ? "Cancel Login" : "Cancel");
        cancelBtn.addActionListener(e -> dispose());

        ModernButton saveBtn = ModernButton.primary("Update Password");
        saveBtn.addActionListener(e -> submit());
        getRootPane().setDefaultButton(saveBtn);

        actions.add(cancelBtn);
        actions.add(saveBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, ModernPasswordField field) {
        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 5, 0);
        form.add(UiUtil.formLabel(label), gbc);

        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(field, gbc);
    }

    private void submit() {
        errorLabel.setText(" ");
        char[] cur = currentField.getPassword();
        char[] nw = newField.getPassword();
        char[] cf = confirmField.getPassword();
        try {
            authService.changePassword(admin.getId(), cur, nw, cf);
            passwordChanged = true;
            UiUtil.showSuccess(this, "Password updated securely.");
            dispose();
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        } finally {
            Arrays.fill(cur, '\0');
            Arrays.fill(nw, '\0');
            Arrays.fill(cf, '\0');
        }
    }

    public boolean isPasswordChanged() {
        return passwordChanged;
    }
}
