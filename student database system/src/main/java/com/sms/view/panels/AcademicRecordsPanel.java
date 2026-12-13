package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.AcademicRecord;
import com.sms.model.Department;
import com.sms.model.Examination;
import com.sms.model.GradingRule;
import com.sms.model.Student;
import com.sms.model.StudentPerformanceSummary;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.ModernTextField;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Academic Records view: Examination management, subject-wise marks entry,
 * student academic performance summaries, and configurable grading rules.
 */
public class AcademicRecordsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;

    // Tab 1: Marks Entry
    private final JComboBox<Examination> examEntryCombo = new JComboBox<>();
    private final JComboBox<Student> studentEntryCombo = new JComboBox<>();
    private final ModernTextField subjectField = new ModernTextField(16);
    private final ModernTextField marksField = new ModernTextField(8);
    private final ModernTextField maxMarksField = new ModernTextField(8);
    private final ModernTextField remarksField = new ModernTextField(16);
    private final JLabel gradePreviewLabel = new JLabel("Grade Preview: --");
    private final DefaultTableModel recordsTableModel;
    private final ModernTable recordsTable;
    private List<AcademicRecord> currentRecords = new ArrayList<>();

    // Tab 2: Student Performance Summaries
    private final JComboBox<FilterItem> perfExamFilter = new JComboBox<>();
    private final JComboBox<FilterItem> perfDeptFilter = new JComboBox<>();
    private final JComboBox<FilterItem> perfStudentFilter = new JComboBox<>();
    private final DefaultTableModel summaryTableModel;
    private final ModernTable summaryTable;
    private final DefaultTableModel breakdownTableModel;
    private List<StudentPerformanceSummary> currentSummaries = new ArrayList<>();

    // Tab 3: Grading Rules
    private final DefaultTableModel rulesTableModel;
    private final ModernTable rulesTable;

    public AcademicRecordsPanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout());
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.FONT_BODY_BOLD);

        // ==========================================
        // TAB 1: Examinations & Subject-wise Marks
        // ==========================================
        JPanel marksTab = new JPanel(new BorderLayout(0, 14));
        marksTab.setBackground(Theme.MAIN_BG);
        marksTab.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        RoundedPanel entryCard = new RoundedPanel(new BorderLayout(0, 12));
        entryCard.setBorder(Theme.EMPTY_16);

        JPanel examHeader = new JPanel(new BorderLayout());
        examHeader.setOpaque(false);
        JLabel entryTitle = new JLabel("Record Subject-Wise Examination Marks");
        entryTitle.setFont(Theme.FONT_H3);
        entryTitle.setForeground(Theme.TEXT_PRIMARY);
        JPanel examBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        examBtns.setOpaque(false);
        ModernButton newExamBtn = ModernButton.outline("+ New Examination");
        newExamBtn.addActionListener(e -> openNewExaminationDialog());
        ModernButton delExamBtn = ModernButton.danger("Delete Selected Exam");
        delExamBtn.addActionListener(e -> deleteSelectedExamination());
        examBtns.add(delExamBtn);
        examBtns.add(newExamBtn);
        examHeader.add(entryTitle, BorderLayout.WEST);
        examHeader.add(examBtns, BorderLayout.EAST);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 6, 4, 6);

        UiUtil.styleComboBox(examEntryCombo);
        UiUtil.styleComboBox(studentEntryCombo);
        examEntryCombo.addActionListener(e -> {
            Examination ex = (Examination) examEntryCombo.getSelectedItem();
            if (ex != null) {
                maxMarksField.setText(String.valueOf((int) ex.getMaxMarksPerSubject()));
                loadRecordsTable();
            }
        });

        subjectField.setPlaceholder("e.g. Data Structures");
        marksField.setPlaceholder("e.g. 88");
        maxMarksField.setText("100");
        remarksField.setPlaceholder("Optional remarks");

        DocumentListener previewListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateGradePreview(); }
            @Override public void removeUpdate(DocumentEvent e) { updateGradePreview(); }
            @Override public void changedUpdate(DocumentEvent e) { updateGradePreview(); }
        };
        marksField.getDocument().addDocumentListener(previewListener);
        maxMarksField.getDocument().addDocumentListener(previewListener);

        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0.25; formGrid.add(UiUtil.formLabel("Examination *"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.30; formGrid.add(UiUtil.formLabel("Student *"), gbc);
        gbc.gridx = 2; gbc.weightx = 0.25; formGrid.add(UiUtil.formLabel("Subject Name *"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.10; formGrid.add(UiUtil.formLabel("Marks *"), gbc);
        gbc.gridx = 4; gbc.weightx = 0.10; formGrid.add(UiUtil.formLabel("Max Marks *"), gbc);

        gbc.gridy = 1;
        gbc.gridx = 0; formGrid.add(examEntryCombo, gbc);
        gbc.gridx = 1; formGrid.add(studentEntryCombo, gbc);
        gbc.gridx = 2; formGrid.add(subjectField, gbc);
        gbc.gridx = 3; formGrid.add(marksField, gbc);
        gbc.gridx = 4; formGrid.add(maxMarksField, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0; gbc.gridwidth = 3;
        formGrid.add(remarksField, gbc);

        gbc.gridx = 3; gbc.gridwidth = 1;
        gradePreviewLabel.setFont(Theme.FONT_SMALL_BOLD);
        gradePreviewLabel.setForeground(Theme.PRIMARY);
        formGrid.add(gradePreviewLabel, gbc);

        gbc.gridx = 4; gbc.gridwidth = 1;
        ModernButton saveMarksBtn = ModernButton.primary("Save Marks");
        saveMarksBtn.addActionListener(e -> saveMarks());
        formGrid.add(saveMarksBtn, gbc);

        entryCard.add(examHeader, BorderLayout.NORTH);
        entryCard.add(formGrid, BorderLayout.CENTER);

        RoundedPanel recordsCard = new RoundedPanel(new BorderLayout(0, 10));
        recordsCard.setBorder(Theme.EMPTY_16);
        JPanel recHeader = new JPanel(new BorderLayout());
        recHeader.setOpaque(false);
        JLabel recTitle = new JLabel("Subject-Wise Marks Ledger (Selected Examination)");
        recTitle.setFont(Theme.FONT_H3);
        recTitle.setForeground(Theme.TEXT_PRIMARY);
        ModernButton delRecBtn = ModernButton.danger("Delete Record");
        delRecBtn.addActionListener(e -> deleteSelectedRecord());
        recHeader.add(recTitle, BorderLayout.WEST);
        recHeader.add(delRecBtn, BorderLayout.EAST);

        String[] recCols = {"ID", "Examination", "Roll No", "Student Name", "Subject", "Obtained", "Max", "Percentage", "Grade", "Remarks"};
        recordsTableModel = new DefaultTableModel(recCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recordsTable = new ModernTable(recordsTableModel);
        recordsTable.getColumnModel().getColumn(0).setMaxWidth(55);
        recordsTable.getColumnModel().getColumn(5).setMaxWidth(85);
        recordsTable.getColumnModel().getColumn(6).setMaxWidth(70);
        recordsTable.getColumnModel().getColumn(7).setMaxWidth(95);
        recordsTable.getColumnModel().getColumn(8).setMaxWidth(80);
        recordsTable.applyBadgeRenderer(8);

        recordsCard.add(recHeader, BorderLayout.NORTH);
        recordsCard.add(ModernTable.wrapInScrollPane(recordsTable), BorderLayout.CENTER);

        marksTab.add(entryCard, BorderLayout.NORTH);
        marksTab.add(recordsCard, BorderLayout.CENTER);

        // ==========================================
        // TAB 2: Student Academic Performance
        // ==========================================
        JPanel perfTab = new JPanel(new BorderLayout(0, 14));
        perfTab.setBackground(Theme.MAIN_BG);
        perfTab.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        RoundedPanel perfFilterBar = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        perfFilterBar.setBorder(Theme.EMPTY_16);
        UiUtil.styleComboBox(perfExamFilter);
        perfExamFilter.setPreferredSize(new Dimension(220, 36));
        UiUtil.styleComboBox(perfDeptFilter);
        perfDeptFilter.setPreferredSize(new Dimension(200, 36));
        UiUtil.styleComboBox(perfStudentFilter);
        perfStudentFilter.setPreferredSize(new Dimension(220, 36));
        ModernButton applyPerfBtn = ModernButton.primary("Filter");
        applyPerfBtn.addActionListener(e -> loadPerformanceSummaries());

        perfFilterBar.add(UiUtil.formLabel("Exam:"));
        perfFilterBar.add(perfExamFilter);
        perfFilterBar.add(UiUtil.formLabel("Dept:"));
        perfFilterBar.add(perfDeptFilter);
        perfFilterBar.add(UiUtil.formLabel("Student:"));
        perfFilterBar.add(perfStudentFilter);
        perfFilterBar.add(applyPerfBtn);

        RoundedPanel summaryCard = new RoundedPanel(new BorderLayout(0, 8));
        summaryCard.setBorder(Theme.EMPTY_16);
        JLabel sumTitle = new JLabel("Overall Examination Performance (Click a student row to inspect subject breakdown)");
        sumTitle.setFont(Theme.FONT_H3);
        sumTitle.setForeground(Theme.TEXT_PRIMARY);
        String[] sumCols = {"Roll Number", "Student Name", "Department", "Examination", "Subjects", "Total Obtained", "Total Max", "Overall %", "Final Grade"};
        summaryTableModel = new DefaultTableModel(sumCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        summaryTable = new ModernTable(summaryTableModel);
        summaryTable.applyBadgeRenderer(8);
        summaryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedStudentBreakdown();
            }
        });
        summaryCard.add(sumTitle, BorderLayout.NORTH);
        summaryCard.add(ModernTable.wrapInScrollPane(summaryTable), BorderLayout.CENTER);

        RoundedPanel breakdownCard = new RoundedPanel(new BorderLayout(0, 8));
        breakdownCard.setBorder(Theme.EMPTY_16);
        JLabel brTitle = new JLabel("Subject-Wise Breakdown");
        brTitle.setFont(Theme.FONT_H3);
        brTitle.setForeground(Theme.TEXT_PRIMARY);
        String[] brCols = {"Subject", "Marks Obtained", "Max Marks", "Percentage", "Grade", "Remarks"};
        breakdownTableModel = new DefaultTableModel(brCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        ModernTable breakdownTable = new ModernTable(breakdownTableModel);
        breakdownTable.applyBadgeRenderer(4);
        breakdownCard.add(brTitle, BorderLayout.NORTH);
        breakdownCard.add(ModernTable.wrapInScrollPane(breakdownTable), BorderLayout.CENTER);

        JSplitPane perfSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, summaryCard, breakdownCard);
        perfSplit.setResizeWeight(0.58);
        perfSplit.setDividerSize(8);
        perfSplit.setBorder(null);
        perfSplit.setOpaque(false);

        perfTab.add(perfFilterBar, BorderLayout.NORTH);
        perfTab.add(perfSplit, BorderLayout.CENTER);

        // ==========================================
        // TAB 3: Configurable Grading Rules
        // ==========================================
        JPanel rulesTab = new JPanel(new BorderLayout(0, 14));
        rulesTab.setBackground(Theme.MAIN_BG);
        rulesTab.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        RoundedPanel rulesCard = new RoundedPanel(new BorderLayout());
        rulesCard.setBorder(Theme.EMPTY_16);
        String[] ruleCols = {"Grade Label", "Min Percentage (%)", "Max Percentage (%)", "Description"};
        rulesTableModel = new DefaultTableModel(ruleCols, 0);
        rulesTable = new ModernTable(rulesTableModel);
        rulesTable.setAutoCreateRowSorter(false);
        rulesCard.add(ModernTable.wrapInScrollPane(rulesTable), BorderLayout.CENTER);

        RoundedPanel rulesToolbar = new RoundedPanel(new BorderLayout());
        rulesToolbar.setBorder(Theme.EMPTY_16);
        JLabel rulesTitle = new JLabel("Configurable Grading Scale (Applied automatically to marks & transcripts)");
        rulesTitle.setFont(Theme.FONT_H3);
        rulesTitle.setForeground(Theme.TEXT_PRIMARY);
        JPanel rulesBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rulesBtns.setOpaque(false);
        ModernButton addRuleRowBtn = ModernButton.outline("+ Add Grade Tier");
        addRuleRowBtn.addActionListener(e -> rulesTableModel.addRow(new Object[]{"NEW", 0.0, 0.0, ""}));
        ModernButton removeRuleRowBtn = ModernButton.danger("Remove Selected");
        removeRuleRowBtn.addActionListener(e -> {
            int row = rulesTable.getSelectedRow();
            if (row >= 0) rulesTableModel.removeRow(rulesTable.convertRowIndexToModel(row));
        });
        ModernButton saveRulesBtn = ModernButton.success("Save Grading Rules");
        saveRulesBtn.addActionListener(e -> saveGradingRules());
        rulesBtns.add(addRuleRowBtn);
        rulesBtns.add(removeRuleRowBtn);
        rulesBtns.add(saveRulesBtn);
        rulesToolbar.add(rulesTitle, BorderLayout.WEST);
        rulesToolbar.add(rulesBtns, BorderLayout.EAST);

        rulesTab.add(rulesToolbar, BorderLayout.NORTH);
        rulesTab.add(rulesCard, BorderLayout.CENTER);

        tabs.addTab("Marks Entry & Examinations", marksTab);
        tabs.addTab("Student Academic Performance", perfTab);
        tabs.addTab("Grading Rules", rulesTab);

        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        loadDropdowns();
        loadRecordsTable();
        loadPerformanceSummaries();
        loadGradingRulesTable();
    }

    private void loadDropdowns() {
        Examination prevExam = (Examination) examEntryCombo.getSelectedItem();
        Student prevStudent = (Student) studentEntryCombo.getSelectedItem();

        var examListeners = examEntryCombo.getActionListeners();
        for (var l : examListeners) examEntryCombo.removeActionListener(l);

        examEntryCombo.removeAllItems();
        List<Examination> exams = context.getAcademicService().getAllExaminations();
        for (Examination e : exams) {
            examEntryCombo.addItem(e);
        }
        if (prevExam != null) {
            for (int i = 0; i < examEntryCombo.getItemCount(); i++) {
                if (examEntryCombo.getItemAt(i).getId() == prevExam.getId()) {
                    examEntryCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        for (var l : examListeners) examEntryCombo.addActionListener(l);

        studentEntryCombo.removeAllItems();
        List<Student> students = context.getStudentService().searchStudents("", null, null);
        for (Student s : students) {
            studentEntryCombo.addItem(s);
        }
        if (prevStudent != null) {
            for (int i = 0; i < studentEntryCombo.getItemCount(); i++) {
                if (studentEntryCombo.getItemAt(i).getId() == prevStudent.getId()) {
                    studentEntryCombo.setSelectedIndex(i);
                    break;
                }
            }
        }

        // Performance tab filters
        FilterItem prevPerfExam = (FilterItem) perfExamFilter.getSelectedItem();
        FilterItem prevPerfDept = (FilterItem) perfDeptFilter.getSelectedItem();
        FilterItem prevPerfStudent = (FilterItem) perfStudentFilter.getSelectedItem();

        perfExamFilter.removeAllItems();
        perfExamFilter.addItem(new FilterItem(null, "All Examinations"));
        for (Examination e : exams) {
            perfExamFilter.addItem(new FilterItem(e.getId(), e.toString()));
        }
        restoreFilter(perfExamFilter, prevPerfExam);

        perfDeptFilter.removeAllItems();
        perfDeptFilter.addItem(new FilterItem(null, "All Departments"));
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            perfDeptFilter.addItem(new FilterItem(d.getId(), d.getCode() + " — " + d.getName()));
        }
        restoreFilter(perfDeptFilter, prevPerfDept);

        perfStudentFilter.removeAllItems();
        perfStudentFilter.addItem(new FilterItem(null, "All Students"));
        for (Student s : students) {
            perfStudentFilter.addItem(new FilterItem(s.getId(), s.getRollNumber() + " — " + s.getFullName()));
        }
        restoreFilter(perfStudentFilter, prevPerfStudent);
    }

    private void restoreFilter(JComboBox<FilterItem> combo, FilterItem prev) {
        if (prev == null) return;
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (Objects.equals(combo.getItemAt(i).id(), prev.id())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void updateGradePreview() {
        try {
            double marks = Double.parseDouble(marksField.getText().trim());
            double max = Double.parseDouble(maxMarksField.getText().trim());
            if (max <= 0 || marks < 0 || marks > max) {
                gradePreviewLabel.setText("Grade Preview: Invalid");
                return;
            }
            double pct = Math.round((marks / max) * 10000.0) / 100.0;
            String grade = context.getAcademicService().resolveGrade(pct);
            gradePreviewLabel.setText(String.format("%.1f%% (%s)", pct, grade));
        } catch (NumberFormatException e) {
            gradePreviewLabel.setText("Grade Preview: --");
        }
    }

    private void saveMarks() {
        try {
            Examination exam = (Examination) examEntryCombo.getSelectedItem();
            Student student = (Student) studentEntryCombo.getSelectedItem();
            if (exam == null) {
                UiUtil.showError(this, "Please create or select an examination first.");
                return;
            }
            if (student == null) {
                UiUtil.showError(this, "Please select a student.");
                return;
            }
            double marks;
            double max;
            try {
                marks = Double.parseDouble(marksField.getText().trim());
                max = Double.parseDouble(maxMarksField.getText().trim());
            } catch (NumberFormatException nfe) {
                UiUtil.showError(this, "Marks obtained and Max marks must be valid numbers.");
                return;
            }

            AcademicRecord record = new AcademicRecord();
            record.setExaminationId(exam.getId());
            record.setStudentId(student.getId());
            record.setSubjectName(subjectField.getText());
            record.setMarksObtained(marks);
            record.setMaxMarks(max);
            record.setRemarks(remarksField.getText());

            AcademicRecord saved = context.getAcademicService().saveAcademicRecord(record);
            subjectField.setText("");
            marksField.setText("");
            remarksField.setText("");
            loadRecordsTable();
            loadPerformanceSummaries();
            notifier.accept("Marks saved (" + saved.getPercentage() + "% — Grade " + saved.getGrade() + ").", true);
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void loadRecordsTable() {
        Examination exam = (Examination) examEntryCombo.getSelectedItem();
        Long examId = exam == null ? null : exam.getId();
        currentRecords = context.getAcademicService().getAcademicRecords(examId, null, null);
        recordsTableModel.setRowCount(0);
        for (AcademicRecord r : currentRecords) {
            recordsTableModel.addRow(new Object[]{
                    r.getId(),
                    r.getExaminationName(),
                    r.getRollNumber(),
                    r.getStudentName(),
                    r.getSubjectName(),
                    r.getMarksObtained(),
                    r.getMaxMarks(),
                    String.format("%.2f%%", r.getPercentage()),
                    r.getGrade(),
                    r.getRemarks()
            });
        }
    }

    private void deleteSelectedRecord() {
        int viewRow = recordsTable.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showError(this, "Please select an academic record to delete.");
            return;
        }
        int modelRow = recordsTable.convertRowIndexToModel(viewRow);
        long id = Long.parseLong(recordsTableModel.getValueAt(modelRow, 0).toString());
        if (UiUtil.confirmDelete(this, "academic record #" + id)) {
            context.getAcademicService().deleteAcademicRecord(id);
            loadRecordsTable();
            loadPerformanceSummaries();
            notifier.accept("Academic record deleted.", true);
        }
    }

    private void loadPerformanceSummaries() {
        FilterItem exam = (FilterItem) perfExamFilter.getSelectedItem();
        FilterItem dept = (FilterItem) perfDeptFilter.getSelectedItem();
        FilterItem student = (FilterItem) perfStudentFilter.getSelectedItem();

        currentSummaries = context.getAcademicService().getStudentPerformanceSummaries(
                exam == null ? null : exam.id(),
                student == null ? null : student.id(),
                dept == null ? null : dept.id()
        );
        summaryTableModel.setRowCount(0);
        breakdownTableModel.setRowCount(0);
        for (StudentPerformanceSummary s : currentSummaries) {
            summaryTableModel.addRow(new Object[]{
                    s.getRollNumber(),
                    s.getStudentName(),
                    s.getDepartmentName(),
                    s.getExaminationName(),
                    s.getSubjectCount(),
                    s.getTotalMarksObtained(),
                    s.getTotalMaxMarks(),
                    String.format("%.2f%%", s.getOverallPercentage()),
                    s.getOverallGrade()
            });
        }
        if (!currentSummaries.isEmpty()) {
            summaryTable.setRowSelectionInterval(0, 0);
            loadSelectedStudentBreakdown();
        }
    }

    private void loadSelectedStudentBreakdown() {
        int viewRow = summaryTable.getSelectedRow();
        breakdownTableModel.setRowCount(0);
        if (viewRow < 0) return;
        int modelRow = summaryTable.convertRowIndexToModel(viewRow);
        if (modelRow >= 0 && modelRow < currentSummaries.size()) {
            StudentPerformanceSummary selected = currentSummaries.get(modelRow);
            for (AcademicRecord r : selected.getSubjectRecords()) {
                breakdownTableModel.addRow(new Object[]{
                        r.getSubjectName(),
                        r.getMarksObtained(),
                        r.getMaxMarks(),
                        String.format("%.2f%%", r.getPercentage()),
                        r.getGrade(),
                        r.getRemarks()
                });
            }
        }
    }

    private void loadGradingRulesTable() {
        rulesTableModel.setRowCount(0);
        for (GradingRule r : context.getAcademicService().getGradingRules()) {
            rulesTableModel.addRow(new Object[]{
                    r.getGradeLabel(),
                    r.getMinPercentage(),
                    r.getMaxPercentage(),
                    r.getDescription()
            });
        }
    }

    private void saveGradingRules() {
        if (rulesTable.isEditing()) {
            rulesTable.getCellEditor().stopCellEditing();
        }
        try {
            List<GradingRule> rules = new ArrayList<>();
            for (int i = 0; i < rulesTableModel.getRowCount(); i++) {
                GradingRule rule = new GradingRule();
                rule.setGradeLabel(String.valueOf(rulesTableModel.getValueAt(i, 0)));
                rule.setMinPercentage(Double.parseDouble(String.valueOf(rulesTableModel.getValueAt(i, 1))));
                rule.setMaxPercentage(Double.parseDouble(String.valueOf(rulesTableModel.getValueAt(i, 2))));
                Object desc = rulesTableModel.getValueAt(i, 3);
                rule.setDescription(desc == null ? "" : desc.toString());
                rules.add(rule);
            }
            context.getAcademicService().saveGradingRules(rules);
            loadGradingRulesTable();
            notifier.accept("Grading rules saved successfully.", true);
        } catch (NumberFormatException nfe) {
            UiUtil.showError(this, "Min and Max percentage values must be numeric.");
        } catch (Exception ex) {
            UiUtil.showError(this, ex.getMessage());
        }
    }

    private void openNewExaminationDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Create Examination", JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setSize(440, 360);
        dlg.setResizable(false);
        dlg.setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        ModernTextField nameField = new ModernTextField(20);
        nameField.setPlaceholder("e.g. End-Semester Exam");
        ModernTextField yearField = new ModernTextField(16);
        yearField.setText("2026-2027");
        ModernTextField dateField = new ModernTextField(16);
        dateField.setText(LocalDate.now().toString());
        ModernTextField maxField = new ModernTextField(10);
        maxField.setText("100");
        JLabel errLbl = new JLabel(" ");
        errLbl.setFont(Theme.FONT_SMALL_BOLD);
        errLbl.setForeground(Theme.DANGER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;

        gbc.gridy = 0; gbc.insets = new Insets(2, 0, 4, 0); form.add(UiUtil.formLabel("Examination Name *"), gbc);
        gbc.gridy = 1; gbc.insets = new Insets(0, 0, 10, 0); form.add(nameField, gbc);
        gbc.gridy = 2; gbc.insets = new Insets(2, 0, 4, 0); form.add(UiUtil.formLabel("Academic Year *"), gbc);
        gbc.gridy = 3; gbc.insets = new Insets(0, 0, 10, 0); form.add(yearField, gbc);
        gbc.gridy = 4; gbc.insets = new Insets(2, 0, 4, 0); form.add(UiUtil.formLabel("Exam Date (YYYY-MM-DD) *"), gbc);
        gbc.gridy = 5; gbc.insets = new Insets(0, 0, 10, 0); form.add(dateField, gbc);
        gbc.gridy = 6; gbc.insets = new Insets(2, 0, 4, 0); form.add(UiUtil.formLabel("Default Max Marks per Subject *"), gbc);
        gbc.gridy = 7; gbc.insets = new Insets(0, 0, 8, 0); form.add(maxField, gbc);
        gbc.gridy = 8; form.add(errLbl, gbc);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        ModernButton cancel = ModernButton.secondary("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        ModernButton create = ModernButton.primary("Create Examination");
        create.addActionListener(e -> {
            try {
                Examination ex = new Examination();
                ex.setName(nameField.getText());
                ex.setAcademicYear(yearField.getText());
                ex.setExamDate(dateField.getText());
                ex.setMaxMarksPerSubject(Double.parseDouble(maxField.getText().trim()));
                context.getAcademicService().createExamination(ex);
                dlg.dispose();
                refreshData();
                notifier.accept("Examination created.", true);
            } catch (NumberFormatException nfe) {
                errLbl.setText("Max marks must be a valid number.");
            } catch (Exception ex) {
                errLbl.setText(ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(create);

        root.add(form, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private void deleteSelectedExamination() {
        Examination exam = (Examination) examEntryCombo.getSelectedItem();
        if (exam == null) {
            UiUtil.showError(this, "No examination selected.");
            return;
        }
        if (UiUtil.confirmDelete(this, "examination '" + exam.toString() + "' and all its marks")) {
            context.getAcademicService().deleteExamination(exam.getId());
            refreshData();
            notifier.accept("Examination deleted.", true);
        }
    }

    private record FilterItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
