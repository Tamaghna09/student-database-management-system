package com.sms.view.dialogs;

import com.sms.controller.ApplicationContext;
import com.sms.model.Course;
import com.sms.model.Department;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * Modal Add/Edit Course dialog assigning courses to departments.
 */
public class CourseFormDialog extends JDialog {
    private final ApplicationContext context;
    private final Course existing;
    private boolean saved = false;

    private final ModernTextField codeField = new ModernTextField(16);
    private final ModernTextField nameField = new ModernTextField(24);
    private final JComboBox<Department> deptCombo = new JComboBox<>();
    private final JSpinner durationSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 10, 1));
    private final JSpinner creditsSpinner = new JSpinner(new SpinnerNumberModel(160, 1, 500, 10));
    private final JTextArea descArea = new JTextArea(3, 24);
    private final JLabel errorLabel = new JLabel(" ");

    public CourseFormDialog(Window owner, ApplicationContext context, Course existing) {
        super(owner, existing == null ? "Add Course" : "Edit Course — " + existing.getCode(),
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;

        setSize(520, 490);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel title = new JLabel(existing == null ? "Add New Course Program" : "Update Course Details");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        UiUtil.styleComboBox(deptCombo);
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            deptCombo.addItem(d);
        }

        codeField.setPlaceholder("e.g. BTECH-CSE");
        nameField.setPlaceholder("e.g. B.Tech Computer Science");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;

        addCell(form, gbc, 0, 0, "Course Code *", codeField);
        addCell(form, gbc, 1, 0, "Department *", deptCombo);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 4, 4, 4);
        form.add(UiUtil.formLabel("Course Name *"), gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 4, 10, 4);
        form.add(nameField, gbc);

        addCell(form, gbc, 0, 2, "Duration (Years) *", durationSpinner);
        addCell(form, gbc, 1, 2, "Total Credits *", creditsSpinner);

        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 4, 4, 4);
        form.add(UiUtil.formLabel("Description"), gbc);

        gbc.gridy = 7;
        gbc.insets = new Insets(0, 4, 10, 4);
        form.add(UiUtil.createStyledTextArea(descArea), gbc);

        gbc.gridy = 8;
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        form.add(errorLabel, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = ModernButton.primary(existing == null ? "Create Course" : "Save Changes");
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
            durationSpinner.setValue(existing.getDurationYears());
            creditsSpinner.setValue(existing.getCredits());
            descArea.setText(existing.getDescription());
            for (int i = 0; i < deptCombo.getItemCount(); i++) {
                if (deptCombo.getItemAt(i).getId() == existing.getDepartmentId()) {
                    deptCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void addCell(JPanel form, GridBagConstraints gbc, int col, int rowIdx, String label, java.awt.Component comp) {
        gbc.gridwidth = 1;
        gbc.gridx = col;
        gbc.gridy = rowIdx * 2;
        gbc.insets = new Insets(4, 4, 4, 4);
        form.add(UiUtil.formLabel(label), gbc);

        gbc.gridy = rowIdx * 2 + 1;
        gbc.insets = new Insets(0, 4, 10, 4);
        form.add(comp, gbc);
    }

    private void onSave() {
        errorLabel.setText(" ");
        try {
            Department dept = (Department) deptCombo.getSelectedItem();
            if (dept == null) {
                errorLabel.setText("Please create a department before adding courses.");
                return;
            }
            Course c = existing == null ? new Course() : existing;
            c.setCode(codeField.getText());
            c.setName(nameField.getText());
            c.setDepartmentId(dept.getId());
            c.setDurationYears((Integer) durationSpinner.getValue());
            c.setCredits((Integer) creditsSpinner.getValue());
            c.setDescription(descArea.getText());
            context.getCourseService().saveCourse(c);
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
