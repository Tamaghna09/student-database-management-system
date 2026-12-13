package com.sms.view.dialogs;

import com.sms.controller.ApplicationContext;
import com.sms.model.Course;
import com.sms.model.Department;
import com.sms.model.Student;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;

/**
 * Modal Add/Edit Student form dialog with department-linked course filtering and validation.
 */
public class StudentFormDialog extends JDialog {
    private final ApplicationContext context;
    private final Student existingStudent;
    private boolean saved = false;

    private final ModernTextField fullNameField = new ModernTextField(20);
    private final ModernTextField rollField = new ModernTextField(20);
    private final ModernTextField emailField = new ModernTextField(20);
    private final ModernTextField phoneField = new ModernTextField(20);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"Male", "Female", "Other"});
    private final ModernTextField dobField = new ModernTextField(20);
    private final JComboBox<Department> deptCombo = new JComboBox<>();
    private final JComboBox<Course> courseCombo = new JComboBox<>();
    private final ModernTextField yearField = new ModernTextField(20);
    private final ModernTextField admissionDateField = new ModernTextField(20);
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[]{"ACTIVE", "INACTIVE", "GRADUATED"});
    private final JTextArea addressArea = new JTextArea(3, 20);
    private final JLabel errorLabel = new JLabel(" ");

    public StudentFormDialog(Window owner, ApplicationContext context, Student existingStudent) {
        super(owner, existingStudent == null ? "Add New Student" : "Edit Student — " + existingStudent.getRollNumber(),
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existingStudent = existingStudent;

        setSize(720, 620);
        setMinimumSize(new Dimension(640, 560));
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));

        JLabel title = new JLabel(existingStudent == null ? "Register New Student" : "Update Student Information");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        UiUtil.styleComboBox(genderCombo);
        UiUtil.styleComboBox(deptCombo);
        UiUtil.styleComboBox(courseCombo);
        UiUtil.styleComboBox(statusCombo);

        dobField.setPlaceholder("YYYY-MM-DD (e.g. 2005-04-15)");
        admissionDateField.setPlaceholder("YYYY-MM-DD");
        yearField.setPlaceholder("e.g. 2026-2027");
        rollField.setPlaceholder("e.g. CSE2026010");
        emailField.setPlaceholder("e.g. student@northbridge.edu");
        phoneField.setPlaceholder("e.g. +91-9876543210");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;

        addField(form, gbc, 0, 0, "Full Name *", fullNameField);
        addField(form, gbc, 1, 0, "Roll Number *", rollField);
        addField(form, gbc, 0, 1, "Email Address *", emailField);
        addField(form, gbc, 1, 1, "Phone Number *", phoneField);
        addField(form, gbc, 0, 2, "Gender *", genderCombo);
        addField(form, gbc, 1, 2, "Date of Birth (YYYY-MM-DD) *", dobField);
        addField(form, gbc, 0, 3, "Department *", deptCombo);
        addField(form, gbc, 1, 3, "Course *", courseCombo);
        addField(form, gbc, 0, 4, "Academic Year *", yearField);
        addField(form, gbc, 1, 4, "Admission Date (YYYY-MM-DD) *", admissionDateField);
        addField(form, gbc, 0, 5, "Status *", statusCombo);

        gbc.gridx = 0;
        gbc.gridy = 12;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 6, 4, 6);
        form.add(UiUtil.formLabel("Residential Address *"), gbc);

        gbc.gridy = 13;
        gbc.insets = new Insets(0, 6, 8, 6);
        form.add(UiUtil.createStyledTextArea(addressArea), gbc);

        gbc.gridy = 14;
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        form.add(errorLabel, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        ModernButton cancelBtn = ModernButton.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        ModernButton saveBtn = ModernButton.primary(existingStudent == null ? "Register Student" : "Save Changes");
        saveBtn.addActionListener(e -> onSave());
        getRootPane().setDefaultButton(saveBtn);

        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        root.add(title, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        loadDepartmentsAndCourses();
        populateIfEditing();
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int col, int logicalRow, String label, java.awt.Component comp) {
        gbc.gridwidth = 1;
        gbc.gridx = col;
        gbc.gridy = logicalRow * 2;
        gbc.insets = new Insets(4, 6, 4, 6);
        panel.add(UiUtil.formLabel(label), gbc);

        gbc.gridy = logicalRow * 2 + 1;
        gbc.insets = new Insets(0, 6, 8, 6);
        panel.add(comp, gbc);
    }

    private void loadDepartmentsAndCourses() {
        List<Department> departments = context.getDepartmentService().getAllDepartments();
        deptCombo.removeAllItems();
        for (Department d : departments) {
            deptCombo.addItem(d);
        }
        deptCombo.addActionListener(e -> refreshCoursesForSelectedDepartment());
        refreshCoursesForSelectedDepartment();
    }

    private void refreshCoursesForSelectedDepartment() {
        courseCombo.removeAllItems();
        Department selectedDept = (Department) deptCombo.getSelectedItem();
        if (selectedDept == null) {
            return;
        }
        List<Course> courses = context.getCourseService().getCourses(selectedDept.getId());
        for (Course c : courses) {
            courseCombo.addItem(c);
        }
    }

    private void populateIfEditing() {
        if (existingStudent == null) {
            admissionDateField.setText(LocalDate.now().toString());
            yearField.setText("2026-2027");
            statusCombo.setSelectedItem("ACTIVE");
            return;
        }
        fullNameField.setText(existingStudent.getFullName());
        rollField.setText(existingStudent.getRollNumber());
        emailField.setText(existingStudent.getEmail());
        phoneField.setText(existingStudent.getPhone());
        genderCombo.setSelectedItem(existingStudent.getGender());
        dobField.setText(existingStudent.getDateOfBirth());
        yearField.setText(existingStudent.getAcademicYear());
        admissionDateField.setText(existingStudent.getAdmissionDate());
        statusCombo.setSelectedItem(existingStudent.getStatus());
        addressArea.setText(existingStudent.getAddress());

        for (int i = 0; i < deptCombo.getItemCount(); i++) {
            if (deptCombo.getItemAt(i).getId() == existingStudent.getDepartmentId()) {
                deptCombo.setSelectedIndex(i);
                break;
            }
        }
        refreshCoursesForSelectedDepartment();
        for (int i = 0; i < courseCombo.getItemCount(); i++) {
            if (courseCombo.getItemAt(i).getId() == existingStudent.getCourseId()) {
                courseCombo.setSelectedIndex(i);
                break;
            }
        }
    }

    private void onSave() {
        errorLabel.setText(" ");
        try {
            Department dept = (Department) deptCombo.getSelectedItem();
            Course course = (Course) courseCombo.getSelectedItem();
            if (dept == null) {
                errorLabel.setText("Please create/select a department first.");
                return;
            }
            if (course == null) {
                errorLabel.setText("No courses exist for the selected department. Please add a course first.");
                return;
            }

            Student s = existingStudent == null ? new Student() : existingStudent;
            s.setFullName(fullNameField.getText());
            s.setRollNumber(rollField.getText());
            s.setEmail(emailField.getText());
            s.setPhone(phoneField.getText());
            s.setGender((String) genderCombo.getSelectedItem());
            s.setDateOfBirth(dobField.getText());
            s.setDepartmentId(dept.getId());
            s.setCourseId(course.getId());
            s.setAcademicYear(yearField.getText());
            s.setAdmissionDate(admissionDateField.getText());
            s.setStatus((String) statusCombo.getSelectedItem());
            s.setAddress(addressArea.getText());

            context.getStudentService().saveStudent(s);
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
