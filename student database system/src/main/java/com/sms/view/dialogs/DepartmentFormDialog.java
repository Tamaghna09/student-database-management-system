package com.sms.view.dialogs;

import com.sms.controller.ApplicationContext;
import com.sms.model.Department;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * Modal Add/Edit Department dialog.
 */
public class DepartmentFormDialog extends JDialog {
    private final ApplicationContext context;
    private final Department existing;
    private boolean saved = false;

    private final ModernTextField codeField = new ModernTextField(16);
    private final ModernTextField nameField = new ModernTextField(24);
    private final ModernTextField hodField = new ModernTextField(24);
    private final JTextArea descArea = new JTextArea(3, 24);
    private final JLabel errorLabel = new JLabel(" ");

    public DepartmentFormDialog(Window owner, ApplicationContext context, Department existing) {
        super(owner, existing == null ? "Add Department" : "Edit Department — " + existing.getCode(),
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;

        setSize(480, 430);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel title = new JLabel(existing == null ? "Create New Department" : "Update Department Information");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        codeField.setPlaceholder("e.g. CSE, ECE, MBA");
        nameField.setPlaceholder("e.g. Computer Science & Engineering");
        hodField.setPlaceholder("e.g. Dr. Alan Vance");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        addRow(form, gbc, 0, "Department Code *", codeField);
        addRow(form, gbc, 2, "Department Name *", nameField);
        addRow(form, gbc, 4, "Head of Department", hodField);

        gbc.gridy = 6;
        gbc.insets = new Insets(2, 0, 5, 0);
        form.add(UiUtil.formLabel("Description"), gbc);

        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 10, 0);
        form.add(UiUtil.createStyledTextArea(descArea), gbc);

        gbc.gridy = 8;
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        form.add(errorLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = ModernButton.primary(existing == null ? "Create Department" : "Save Changes");
        saveBtn.addActionListener(e -> onSave());
        getRootPane().setDefaultButton(saveBtn);
        actions.add(cancelBtn);
        actions.add(saveBtn);

        root.add(title, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        if (existing != null) {
            codeField.setText(existing.getCode());
            nameField.setText(existing.getName());
            hodField.setText(existing.getHeadOfDepartment());
            descArea.setText(existing.getDescription());
        }
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row;
        gbc.insets = new Insets(2, 0, 5, 0);
        form.add(UiUtil.formLabel(label), gbc);

        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 0, 10, 0);
        form.add(comp, gbc);
    }

    private void onSave() {
        errorLabel.setText(" ");
        try {
            Department d = existing == null ? new Department() : existing;
            d.setCode(codeField.getText());
            d.setName(nameField.getText());
            d.setHeadOfDepartment(hodField.getText());
            d.setDescription(descArea.getText());
            context.getDepartmentService().saveDepartment(d);
            saved = true;
            dispose();
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
