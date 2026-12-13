package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.dao.AttendanceDao;
import com.sms.model.AttendanceRecord;
import com.sms.model.Department;
import com.sms.model.Student;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Attendance Management view: Mark daily attendance (Present/Absent/Leave) and view filtered logs & percentages.
 */
public class AttendancePanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;

    // Tab 1: Mark Attendance
    private final ModernTextField markDateField = new ModernTextField(12);
    private final JComboBox<FilterItem> markDeptCombo = new JComboBox<>();
    private final DefaultTableModel markTableModel;
    private final ModernTable markTable;
    private List<Student> markStudents = new ArrayList<>();

    // Tab 2: Records & Percentages
    private final ModernTextField filterDateField = new ModernTextField(11);
    private final JComboBox<FilterItem> filterDeptCombo = new JComboBox<>();
    private final JComboBox<FilterItem> filterStudentCombo = new JComboBox<>();
    private final DefaultTableModel summaryTableModel;
    private final DefaultTableModel logTableModel;
    private final ModernTable logTable;
    private List<AttendanceRecord> currentLogs = new ArrayList<>();

    public AttendancePanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout());
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY_BOLD);

        // --- TAB 1: Mark Daily Attendance ---
        JPanel markTab = new JPanel(new BorderLayout(0, 14));
        markTab.setBackground(Theme.MAIN_BG);
        markTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));

        RoundedPanel markToolbar = new RoundedPanel(new BorderLayout());
        markToolbar.setBorder(Theme.EMPTY_16);

        JPanel markLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        markLeft.setOpaque(false);
        markDateField.setText(LocalDate.now().toString());
        markDateField.setPlaceholder("YYYY-MM-DD");
        markDateField.setPreferredSize(new Dimension(130, 36));
        UiUtil.styleComboBox(markDeptCombo);
        markDeptCombo.setPreferredSize(new Dimension(220, 36));
        ModernButton loadSheetBtn = ModernButton.secondary("Load Roster");
        loadSheetBtn.addActionListener(e -> loadMarkingRoster());

        markLeft.add(UiUtil.formLabel("Date:"));
        markLeft.add(markDateField);
        markLeft.add(UiUtil.formLabel("Department:"));
        markLeft.add(markDeptCombo);
        markLeft.add(loadSheetBtn);

        JPanel markRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        markRight.setOpaque(false);
        ModernButton allPresentBtn = ModernButton.outline("Mark All Present");
        allPresentBtn.addActionListener(e -> markAllAs("PRESENT"));
        ModernButton saveAttBtn = ModernButton.success("Save Attendance");
        saveAttBtn.addActionListener(e -> saveAttendanceSheet());
        markRight.add(allPresentBtn);
        markRight.add(saveAttBtn);

        markToolbar.add(markLeft, BorderLayout.WEST);
        markToolbar.add(markRight, BorderLayout.EAST);

        RoundedPanel markCard = new RoundedPanel(new BorderLayout(0, 8));
        markCard.setBorder(Theme.EMPTY_16);
        JLabel markHint = new JLabel("Click the Status cell to choose PRESENT, ABSENT, or LEAVE, then click Save Attendance.");
        markHint.setFont(Theme.FONT_SMALL);
        markHint.setForeground(Theme.TEXT_MUTED);

        String[] markCols = {"Student ID", "Roll Number", "Student Name", "Department", "Status", "Remarks"};
        markTableModel = new DefaultTableModel(markCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4 || column == 5;
            }
        };
        markTable = new ModernTable(markTableModel);
        markTable.setAutoCreateRowSorter(false);
        markTable.getColumnModel().getColumn(0).setMaxWidth(75);
        JComboBox<String> statusEditorCombo = new JComboBox<>(new String[]{"PRESENT", "ABSENT", "LEAVE"});
        markTable.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(statusEditorCombo));
        markTable.applyBadgeRenderer(4);

        markCard.add(markHint, BorderLayout.NORTH);
        markCard.add(ModernTable.wrapInScrollPane(markTable), BorderLayout.CENTER);

        markTab.add(markToolbar, BorderLayout.NORTH);
        markTab.add(markCard, BorderLayout.CENTER);

        // --- TAB 2: Records & Percentages ---
        JPanel recordsTab = new JPanel(new BorderLayout(0, 14));
        recordsTab.setBackground(Theme.MAIN_BG);
        recordsTab.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));

        RoundedPanel filterBar = new RoundedPanel(new BorderLayout());
        filterBar.setBorder(Theme.EMPTY_16);

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterLeft.setOpaque(false);
        filterDateField.setPlaceholder("YYYY-MM-DD (All)");
        filterDateField.setPreferredSize(new Dimension(140, 36));
        UiUtil.styleComboBox(filterDeptCombo);
        filterDeptCombo.setPreferredSize(new Dimension(200, 36));
        UiUtil.styleComboBox(filterStudentCombo);
        filterStudentCombo.setPreferredSize(new Dimension(210, 36));

        ModernButton applyFilterBtn = ModernButton.primary("Apply Filter");
        applyFilterBtn.addActionListener(e -> loadAnalyticsAndLogs());
        ModernButton clearFilterBtn = ModernButton.secondary("Clear");
        clearFilterBtn.addActionListener(e -> {
            filterDateField.setText("");
            if (filterDeptCombo.getItemCount() > 0) filterDeptCombo.setSelectedIndex(0);
            if (filterStudentCombo.getItemCount() > 0) filterStudentCombo.setSelectedIndex(0);
            loadAnalyticsAndLogs();
        });

        filterLeft.add(UiUtil.formLabel("Date:"));
        filterLeft.add(filterDateField);
        filterLeft.add(UiUtil.formLabel("Dept:"));
        filterLeft.add(filterDeptCombo);
        filterLeft.add(UiUtil.formLabel("Student:"));
        filterLeft.add(filterStudentCombo);
        filterLeft.add(applyFilterBtn);
        filterLeft.add(clearFilterBtn);

        filterBar.add(filterLeft, BorderLayout.CENTER);

        // Summary table (attendance %)
        RoundedPanel summaryCard = new RoundedPanel(new BorderLayout(0, 8));
        summaryCard.setBorder(Theme.EMPTY_16);
        JLabel sumTitle = new JLabel("Student Attendance Percentages");
        sumTitle.setFont(Theme.FONT_H3);
        sumTitle.setForeground(Theme.TEXT_PRIMARY);
        String[] sumCols = {"Roll Number", "Student Name", "Department", "Total Days", "Present", "Absent", "Leave", "Attendance %"};
        summaryTableModel = new DefaultTableModel(sumCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ModernTable summaryTable = new ModernTable(summaryTableModel);
        summaryCard.add(sumTitle, BorderLayout.NORTH);
        summaryCard.add(ModernTable.wrapInScrollPane(summaryTable), BorderLayout.CENTER);

        // Detailed log table
        RoundedPanel logCard = new RoundedPanel(new BorderLayout(0, 8));
        logCard.setBorder(Theme.EMPTY_16);
        JPanel logHeader = new JPanel(new BorderLayout());
        logHeader.setOpaque(false);
        JLabel logTitle = new JLabel("Detailed Attendance Log");
        logTitle.setFont(Theme.FONT_H3);
        logTitle.setForeground(Theme.TEXT_PRIMARY);
        ModernButton delLogBtn = ModernButton.danger("Delete Entry");
        delLogBtn.addActionListener(e -> deleteSelectedLog());
        logHeader.add(logTitle, BorderLayout.WEST);
        logHeader.add(delLogBtn, BorderLayout.EAST);

        String[] logCols = {"ID", "Date", "Roll Number", "Student Name", "Department", "Status", "Remarks"};
        logTableModel = new DefaultTableModel(logCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        logTable = new ModernTable(logTableModel);
        logTable.getColumnModel().getColumn(0).setMaxWidth(60);
        logTable.applyBadgeRenderer(5);
        logCard.add(logHeader, BorderLayout.NORTH);
        logCard.add(ModernTable.wrapInScrollPane(logTable), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summaryCard, logCard);
        splitPane.setResizeWeight(0.45);
        splitPane.setDividerSize(8);
        splitPane.setBorder(null);
        splitPane.setOpaque(false);

        recordsTab.add(filterBar, BorderLayout.NORTH);
        recordsTab.add(splitPane, BorderLayout.CENTER);

        tabs.addTab("Mark Daily Attendance", markTab);
        tabs.addTab("Attendance Records & Percentages", recordsTab);
        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        populateDropdowns();
        loadMarkingRoster();
        loadAnalyticsAndLogs();
    }

    private void populateDropdowns() {
        FilterItem prevMarkDept = (FilterItem) markDeptCombo.getSelectedItem();
        FilterItem prevFilterDept = (FilterItem) filterDeptCombo.getSelectedItem();
        FilterItem prevFilterStudent = (FilterItem) filterStudentCombo.getSelectedItem();

        markDeptCombo.removeAllItems();
        filterDeptCombo.removeAllItems();
        markDeptCombo.addItem(new FilterItem(null, "All Departments"));
        filterDeptCombo.addItem(new FilterItem(null, "All Departments"));
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            FilterItem item = new FilterItem(d.getId(), d.getCode() + " — " + d.getName());
            markDeptCombo.addItem(item);
            filterDeptCombo.addItem(item);
        }
        restoreSelection(markDeptCombo, prevMarkDept);
        restoreSelection(filterDeptCombo, prevFilterDept);

        filterStudentCombo.removeAllItems();
        filterStudentCombo.addItem(new FilterItem(null, "All Students"));
        for (Student s : context.getStudentService().searchStudents("", null, null)) {
            filterStudentCombo.addItem(new FilterItem(s.getId(), s.getRollNumber() + " — " + s.getFullName()));
        }
        restoreSelection(filterStudentCombo, prevFilterStudent);
    }

    private void restoreSelection(JComboBox<FilterItem> combo, FilterItem prev) {
        if (prev == null) return;
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (Objects.equals(combo.getItemAt(i).id(), prev.id())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void loadMarkingRoster() {
        try {
            String date = markDateField.getText().trim();
            FilterItem dept = (FilterItem) markDeptCombo.getSelectedItem();
            Long deptId = dept == null ? null : dept.id();

            markStudents = context.getStudentService().getActiveStudents(deptId);
            List<AttendanceRecord> existing = date.isEmpty()
                    ? List.of()
                    : context.getAttendanceService().getAttendanceRecords(date, null, deptId);
            Map<Long, AttendanceRecord> existingMap = new HashMap<>();
            for (AttendanceRecord r : existing) {
                existingMap.put(r.getStudentId(), r);
            }

            markTableModel.setRowCount(0);
            for (Student s : markStudents) {
                AttendanceRecord rec = existingMap.get(s.getId());
                markTableModel.addRow(new Object[]{
                        s.getId(),
                        s.getRollNumber(),
                        s.getFullName(),
                        s.getDepartmentName(),
                        rec != null ? rec.getStatus() : "PRESENT",
                        rec != null && rec.getRemarks() != null ? rec.getRemarks() : ""
                });
            }
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void markAllAs(String status) {
        if (markTable.isEditing()) {
            markTable.getCellEditor().stopCellEditing();
        }
        for (int i = 0; i < markTableModel.getRowCount(); i++) {
            markTableModel.setValueAt(status, i, 4);
        }
    }

    private void saveAttendanceSheet() {
        if (markTable.isEditing()) {
            markTable.getCellEditor().stopCellEditing();
        }
        if (markTableModel.getRowCount() == 0) {
            UiUtil.showError(this, "No active students available in the roster to mark attendance.");
            return;
        }
        try {
            List<AttendanceRecord> batch = new ArrayList<>();
            for (int i = 0; i < markTableModel.getRowCount(); i++) {
                AttendanceRecord r = new AttendanceRecord();
                r.setStudentId(Long.parseLong(markTableModel.getValueAt(i, 0).toString()));
                r.setStatus(String.valueOf(markTableModel.getValueAt(i, 4)));
                Object rem = markTableModel.getValueAt(i, 5);
                r.setRemarks(rem == null ? "" : rem.toString());
                batch.add(r);
            }
            context.getAttendanceService().saveAttendance(markDateField.getText(), batch);
            loadAnalyticsAndLogs();
            notifier.accept("Attendance saved for " + batch.size() + " student(s) on " + markDateField.getText().trim() + ".", true);
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void loadAnalyticsAndLogs() {
        try {
            String dateFilter = filterDateField.getText().trim();
            FilterItem dept = (FilterItem) filterDeptCombo.getSelectedItem();
            FilterItem student = (FilterItem) filterStudentCombo.getSelectedItem();
            Long deptId = dept == null ? null : dept.id();
            Long studentId = student == null ? null : student.id();

            List<AttendanceDao.AttendanceSummaryRow> summaries =
                    context.getAttendanceService().getAttendanceSummaries(deptId, studentId);
            summaryTableModel.setRowCount(0);
            for (AttendanceDao.AttendanceSummaryRow row : summaries) {
                summaryTableModel.addRow(new Object[]{
                        row.rollNumber(),
                        row.studentName(),
                        row.departmentName(),
                        row.totalDays(),
                        row.presentDays(),
                        row.absentDays(),
                        row.leaveDays(),
                        String.format("%.2f%%", row.attendancePercentage())
                });
            }

            currentLogs = context.getAttendanceService().getAttendanceRecords(dateFilter, studentId, deptId);
            logTableModel.setRowCount(0);
            for (AttendanceRecord r : currentLogs) {
                logTableModel.addRow(new Object[]{
                        r.getId(),
                        r.getAttendanceDate(),
                        r.getRollNumber(),
                        r.getStudentName(),
                        r.getDepartmentName(),
                        r.getStatus(),
                        r.getRemarks()
                });
            }
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void deleteSelectedLog() {
        int viewRow = logTable.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showError(this, "Please select an attendance log entry to delete.");
            return;
        }
        int modelRow = logTable.convertRowIndexToModel(viewRow);
        long id = Long.parseLong(logTableModel.getValueAt(modelRow, 0).toString());
        if (UiUtil.confirmDelete(this, "attendance record #" + id)) {
            context.getAttendanceService().deleteRecord(id);
            loadAnalyticsAndLogs();
            loadMarkingRoster();
            notifier.accept("Attendance log entry deleted.", true);
        }
    }

    private record FilterItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
