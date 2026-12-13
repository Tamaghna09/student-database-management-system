package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.Course;
import com.sms.model.Department;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.dialogs.CourseFormDialog;
import com.sms.view.theme.Theme;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Course Management view with department filtering, CRUD, and enrollment counts.
 */
public class CoursesPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;
    private final JComboBox<DeptFilter> deptFilter = new JComboBox<>();
    private final DefaultTableModel tableModel;
    private final ModernTable table;
    private final JLabel countLabel = new JLabel("0 courses");
    private List<Course> currentCourses = new ArrayList<>();

    public CoursesPanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout());
        toolbar.setBorder(Theme.EMPTY_16);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel filterLbl = new JLabel("Department:");
        filterLbl.setFont(Theme.FONT_SMALL_BOLD);
        filterLbl.setForeground(Theme.TEXT_SECONDARY);
        UiUtil.styleComboBox(deptFilter);
        deptFilter.setPreferredSize(new Dimension(240, 36));
        deptFilter.addActionListener(e -> loadCoursesTable());
        left.add(filterLbl);
        left.add(deptFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        ModernButton addBtn = ModernButton.primary("+ Add Course");
        addBtn.addActionListener(e -> openAddDialog());
        ModernButton editBtn = ModernButton.outline("Edit Selected");
        editBtn.addActionListener(e -> openEditDialog());
        ModernButton deleteBtn = ModernButton.danger("Delete");
        deleteBtn.addActionListener(e -> deleteSelected());
        right.add(editBtn);
        right.add(deleteBtn);
        right.add(addBtn);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10));
        tableCard.setBorder(Theme.EMPTY_16);

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        JLabel title = new JLabel("Academic Courses & Programs");
        title.setFont(Theme.FONT_H3);
        title.setForeground(Theme.TEXT_PRIMARY);
        countLabel.setFont(Theme.FONT_SMALL_BOLD);
        countLabel.setForeground(Theme.TEXT_MUTED);
        headerRow.add(title, BorderLayout.WEST);
        headerRow.add(countLabel, BorderLayout.EAST);

        String[] cols = {"ID", "Code", "Course Name", "Department", "Duration (Yrs)", "Credits", "Enrolled", "Description"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new ModernTable(tableModel);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(4).setMaxWidth(105);
        table.getColumnModel().getColumn(5).setMaxWidth(75);
        table.getColumnModel().getColumn(6).setMaxWidth(85);

        tableCard.add(headerRow, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(table), BorderLayout.CENTER);

        add(toolbar, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        DeptFilter prev = (DeptFilter) deptFilter.getSelectedItem();
        var listeners = deptFilter.getActionListeners();
        for (var l : listeners) deptFilter.removeActionListener(l);

        deptFilter.removeAllItems();
        deptFilter.addItem(new DeptFilter(null, "All Departments"));
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            deptFilter.addItem(new DeptFilter(d.getId(), d.getCode() + " — " + d.getName()));
        }
        if (prev != null) {
            for (int i = 0; i < deptFilter.getItemCount(); i++) {
                if (Objects.equals(deptFilter.getItemAt(i).id(), prev.id())) {
                    deptFilter.setSelectedIndex(i);
                    break;
                }
            }
        }
        for (var l : listeners) deptFilter.addActionListener(l);

        loadCoursesTable();
    }

    private void loadCoursesTable() {
        DeptFilter selected = (DeptFilter) deptFilter.getSelectedItem();
        Long deptId = selected == null ? null : selected.id();
        currentCourses = context.getCourseService().getCourses(deptId);
        tableModel.setRowCount(0);
        for (Course c : currentCourses) {
            tableModel.addRow(new Object[]{
                    c.getId(),
                    c.getCode(),
                    c.getName(),
                    c.getDepartmentName(),
                    c.getDurationYears(),
                    c.getCredits(),
                    c.getEnrolledStudents(),
                    c.getDescription()
            });
        }
        countLabel.setText(currentCourses.size() + " courses");
    }

    private Course getSelectedCourse() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = Long.parseLong(tableModel.getValueAt(modelRow, 0).toString());
        return currentCourses.stream().filter(c -> c.getId() == id).findFirst().orElse(null);
    }

    private void openAddDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        CourseFormDialog dialog = new CourseFormDialog(owner, context, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Course created successfully.", true);
        }
    }

    private void openEditDialog() {
        Course selected = getSelectedCourse();
        if (selected == null) {
            UiUtil.showError(this, "Please select a course to edit.");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        CourseFormDialog dialog = new CourseFormDialog(owner, context, selected);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
            notifier.accept("Course updated successfully.", true);
        }
    }

    private void deleteSelected() {
        Course selected = getSelectedCourse();
        if (selected == null) {
            UiUtil.showError(this, "Please select a course to delete.");
            return;
        }
        if (UiUtil.confirmDelete(this, "course '" + selected.getName() + "'")) {
            try {
                context.getCourseService().deleteCourse(selected.getId());
                refreshData();
                notifier.accept("Course deleted successfully.", true);
            } catch (Exception ex) {
                UiUtil.showError(this, ex.getMessage());
            }
        }
    }

    private record DeptFilter(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
