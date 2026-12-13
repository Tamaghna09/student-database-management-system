package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.Department;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.dialogs.DepartmentFormDialog;
import com.sms.view.theme.Theme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Department Management view displaying student & course counts and safe deletion rules.
 */
public class DepartmentsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;
    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private final JLabel summaryLabel = new JLabel("0 departments");
    private List<Department> departments = new ArrayList<>();

    public DepartmentsPanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout());
        toolbar.setBorder(Theme.EMPTY_16);

        JPanel titleBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("Academic Departments");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);
        titleBox.add(title);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        ModernButton addBtn = ModernButton.primary("+ Add Department");
        addBtn.addActionListener(e -> openAddDialog());
        ModernButton editBtn = ModernButton.outline("Edit Selected");
        editBtn.addActionListener(e -> openEditDialog());
        ModernButton deleteBtn = ModernButton.danger("Delete");
        deleteBtn.addActionListener(e -> deleteSelected());
        actions.add(editBtn);
        actions.add(deleteBtn);
        actions.add(addBtn);

        toolbar.add(titleBox, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10));
        tableCard.setBorder(Theme.EMPTY_16);

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        JLabel note = new JLabel("Departments with enrolled students or linked courses cannot be deleted.");
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(Theme.TEXT_MUTED);
        summaryLabel.setFont(Theme.FONT_SMALL_BOLD);
        summaryLabel.setForeground(Theme.TEXT_MUTED);
        headerRow.add(note, BorderLayout.WEST);
        headerRow.add(summaryLabel, BorderLayout.EAST);

        String[] cols = {"ID", "Code", "Department Name", "Head of Department", "Students", "Courses", "Description"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new ModernTable(tableModel);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setMaxWidth(90);
        table.getColumnModel().getColumn(4).setMaxWidth(90);
        table.getColumnModel().getColumn(5).setMaxWidth(90);

        tableCard.add(headerRow, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);

        add(toolbar, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        departments = context.getDepartmentService().getAllDepartments();
        tableModel.setRowCount(0);
        for (Department d : departments) {
            tableModel.addRow(new Object[]{
                    d.getId(),
                    d.getCode(),
                    d.getName(),
                    d.getHeadOfDepartment(),
                    d.getStudentCount(),
                    d.getCourseCount(),
                    d.getDescription()
            });
        }
        summaryLabel.setText(departments.size() + " departments");
    }

    private Department getSelectedDepartment() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = Long.parseLong(tableModel.getValueAt(modelRow, 0).toString());
        return departments.stream().filter(d -> d.getId() == id).findFirst().orElse(null);
    }

    private void openAddDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        DepartmentFormDialog dialog = new DepartmentFormDialog(owner, context, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Department created successfully.", true);
        }
    }

    private void openEditDialog() {
        Department selected = getSelectedDepartment();
        if (selected == null) {
            UiUtil.showError(this, "Please select a department to edit.");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        DepartmentFormDialog dialog = new DepartmentFormDialog(owner, context, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Department updated successfully.", true);
        }
    }

    private void deleteSelected() {
        Department selected = getSelectedDepartment();
        if (selected == null) {
            UiUtil.showError(this, "Please select a department to delete.");
            return;
        }
        if (UiUtil.confirmDelete(this, "department '" + selected.getName() + "'")) {
            try {
                context.getDepartmentService().deleteDepartment(selected.getId());
                refreshData();
                notifier.accept("Department deleted successfully.", true);
            } catch (Exception ex) {
                UiUtil.showError(this, ex.getMessage());
            }
        }
    }
}
