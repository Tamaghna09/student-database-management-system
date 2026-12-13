package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.Department;
import com.sms.model.Student;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.dialogs.StudentDetailDialog;
import com.sms.view.dialogs.StudentFormDialog;
import com.sms.view.theme.Theme;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Student Management view supporting full CRUD, live search, and department/year filtering.
 */
public class StudentsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;

    private final ModernTextField searchField = new ModernTextField(22);
    private final JComboBox<DepartmentFilterItem> deptFilterCombo = new JComboBox<>();
    private final JComboBox<String> yearFilterCombo = new JComboBox<>();
    private final JLabel countLabel = new JLabel("0 students");
    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private List<Student> currentStudents = new ArrayList<>();

    public StudentsPanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        // Top toolbar card
        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(12, 12));
        toolbar.setBorder(Theme.EMPTY_16);

        JPanel filtersLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filtersLeft.setOpaque(false);

        searchField.setPlaceholder("Search by name, roll number, or email...");
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadStudentsTable(); }
            @Override public void removeUpdate(DocumentEvent e) { loadStudentsTable(); }
            @Override public void changedUpdate(DocumentEvent e) { loadStudentsTable(); }
        });

        UiUtil.styleComboBox(deptFilterCombo);
        deptFilterCombo.setPreferredSize(new Dimension(210, 36));
        deptFilterCombo.addActionListener(e -> loadStudentsTable());

        UiUtil.styleComboBox(yearFilterCombo);
        yearFilterCombo.setPreferredSize(new Dimension(130, 36));
        yearFilterCombo.addActionListener(e -> loadStudentsTable());

        ModernButton resetBtn = ModernButton.secondary("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            if (deptFilterCombo.getItemCount() > 0) deptFilterCombo.setSelectedIndex(0);
            if (yearFilterCombo.getItemCount() > 0) yearFilterCombo.setSelectedIndex(0);
            loadStudentsTable();
        });

        filtersLeft.add(searchField);
        filtersLeft.add(deptFilterCombo);
        filtersLeft.add(yearFilterCombo);
        filtersLeft.add(resetBtn);

        JPanel actionsRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsRight.setOpaque(false);

        ModernButton addBtn = ModernButton.primary("+ Add Student");
        addBtn.addActionListener(e -> openAddDialog());

        ModernButton viewBtn = ModernButton.secondary("View Details");
        viewBtn.addActionListener(e -> openViewDialog());

        ModernButton editBtn = ModernButton.outline("Edit");
        editBtn.addActionListener(e -> openEditDialog());

        ModernButton deleteBtn = ModernButton.danger("Delete");
        deleteBtn.addActionListener(e -> deleteSelectedStudent());

        actionsRight.add(viewBtn);
        actionsRight.add(editBtn);
        actionsRight.add(deleteBtn);
        actionsRight.add(addBtn);

        toolbar.add(filtersLeft, BorderLayout.WEST);
        toolbar.add(actionsRight, BorderLayout.EAST);

        // Table Card
        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10));
        tableCard.setBorder(Theme.EMPTY_16);

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        JLabel title = new JLabel("Student Directory");
        title.setFont(Theme.FONT_H3);
        title.setForeground(Theme.TEXT_PRIMARY);
        countLabel.setFont(Theme.FONT_SMALL_BOLD);
        countLabel.setForeground(Theme.TEXT_MUTED);
        tableHeader.add(title, BorderLayout.WEST);
        tableHeader.add(countLabel, BorderLayout.EAST);

        String[] cols = {"ID", "Roll Number", "Full Name", "Email", "Phone", "Department", "Course", "Academic Year", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new ModernTable(tableModel);
        table.applyBadgeRenderer(8);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openViewDialog();
                }
            }
        });

        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);

        add(toolbar, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        refreshFilters();
        loadStudentsTable();
    }

    private void refreshFilters() {
        DepartmentFilterItem prevDept = (DepartmentFilterItem) deptFilterCombo.getSelectedItem();
        String prevYear = (String) yearFilterCombo.getSelectedItem();

        var deptListeners = deptFilterCombo.getActionListeners();
        for (var l : deptListeners) deptFilterCombo.removeActionListener(l);
        deptFilterCombo.removeAllItems();
        deptFilterCombo.addItem(new DepartmentFilterItem(null, "All Departments"));
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            deptFilterCombo.addItem(new DepartmentFilterItem(d.getId(), d.getCode() + " — " + d.getName()));
        }
        if (prevDept != null) {
            for (int i = 0; i < deptFilterCombo.getItemCount(); i++) {
                if (java.util.Objects.equals(deptFilterCombo.getItemAt(i).id(), prevDept.id())) {
                    deptFilterCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        for (var l : deptListeners) deptFilterCombo.addActionListener(l);

        var yearListeners = yearFilterCombo.getActionListeners();
        for (var l : yearListeners) yearFilterCombo.removeActionListener(l);
        yearFilterCombo.removeAllItems();
        yearFilterCombo.addItem("All Years");
        for (String y : context.getStudentService().getAcademicYears()) {
            yearFilterCombo.addItem(y);
        }
        if (prevYear != null) {
            yearFilterCombo.setSelectedItem(prevYear);
        }
        for (var l : yearListeners) yearFilterCombo.addActionListener(l);
    }

    private void loadStudentsTable() {
        DepartmentFilterItem deptItem = (DepartmentFilterItem) deptFilterCombo.getSelectedItem();
        Long deptId = deptItem == null ? null : deptItem.id();
        String year = (String) yearFilterCombo.getSelectedItem();
        String query = searchField.getText();

        currentStudents = context.getStudentService().searchStudents(query, deptId, year);
        tableModel.setRowCount(0);
        for (Student s : currentStudents) {
            tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getRollNumber(),
                    s.getFullName(),
                    s.getEmail(),
                    s.getPhone(),
                    s.getDepartmentName(),
                    s.getCourseName(),
                    s.getAcademicYear(),
                    s.getStatus()
            });
        }
        countLabel.setText(currentStudents.size() + (currentStudents.size() == 1 ? " student found" : " students found"));
    }

    private Student getSelectedStudent() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = Long.parseLong(tableModel.getValueAt(modelRow, 0).toString());
        return currentStudents.stream().filter(s -> s.getId() == id).findFirst().orElse(null);
    }

    private void openAddDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        StudentFormDialog dialog = new StudentFormDialog(owner, context, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Student registered successfully.", true);
        }
    }

    private void openEditDialog() {
        Student selected = getSelectedStudent();
        if (selected == null) {
            UiUtil.showError(this, "Please select a student from the table to edit.");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        StudentFormDialog dialog = new StudentFormDialog(owner, context, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Student record updated successfully.", true);
        }
    }

    private void openViewDialog() {
        Student selected = getSelectedStudent();
        if (selected == null) {
            UiUtil.showError(this, "Please select a student from the table to view details.");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        new StudentDetailDialog(owner, context, selected).setVisible(true);
    }

    private void deleteSelectedStudent() {
        Student selected = getSelectedStudent();
        if (selected == null) {
            UiUtil.showError(this, "Please select a student record to delete.");
            return;
        }
        if (UiUtil.confirmDelete(this, "student '" + selected.getFullName() + " (" + selected.getRollNumber() + ")'")) {
            try {
                context.getStudentService().deleteStudent(selected.getId());
                refreshData();
                notifier.accept("Student record deleted.", true);
            } catch (Exception ex) {
                UiUtil.showError(this, ex.getMessage());
            }
        }
    }

    private record DepartmentFilterItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
