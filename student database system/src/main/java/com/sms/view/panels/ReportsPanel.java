package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.Department;
import com.sms.model.ReportData;
import com.sms.service.ReportService.ReportType;
import com.sms.view.components.ModernButton;
import com.sms.view.components.ModernTable;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.UiUtil;
import com.sms.view.theme.Theme;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Analytical Reports view supporting 5 report types and RFC-4180 CSV export.
 */
public class ReportsPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;
    private final BiConsumer<String, Boolean> notifier;

    private final JComboBox<ReportType> reportTypeCombo = new JComboBox<>(ReportType.values());
    private final JComboBox<DeptFilter> deptFilterCombo = new JComboBox<>();
    private final JComboBox<String> yearFilterCombo = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final ModernTable reportTable = new ModernTable(tableModel);
    private final JLabel titleLabel = new JLabel("Report Preview");
    private final JLabel summaryLabel = new JLabel(" ");
    private ReportData currentReport;

    public ReportsPanel(ApplicationContext context, BiConsumer<String, Boolean> notifier) {
        this.context = context;
        this.notifier = notifier;

        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        RoundedPanel controls = new RoundedPanel(new BorderLayout(12, 0));
        controls.setBorder(Theme.EMPTY_16);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        UiUtil.styleComboBox(reportTypeCombo);
        reportTypeCombo.setPreferredSize(new Dimension(260, 36));
        reportTypeCombo.addActionListener(e -> generateCurrentReport());

        UiUtil.styleComboBox(deptFilterCombo);
        deptFilterCombo.setPreferredSize(new Dimension(200, 36));
        deptFilterCombo.addActionListener(e -> generateCurrentReport());

        UiUtil.styleComboBox(yearFilterCombo);
        yearFilterCombo.setPreferredSize(new Dimension(130, 36));
        yearFilterCombo.addActionListener(e -> generateCurrentReport());

        left.add(UiUtil.formLabel("Report:"));
        left.add(reportTypeCombo);
        left.add(UiUtil.formLabel("Department:"));
        left.add(deptFilterCombo);
        left.add(UiUtil.formLabel("Year:"));
        left.add(yearFilterCombo);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        ModernButton refreshBtn = ModernButton.secondary("Generate");
        refreshBtn.addActionListener(e -> generateCurrentReport());
        ModernButton exportBtn = ModernButton.success("Export CSV");
        exportBtn.addActionListener(e -> exportCsv());
        right.add(refreshBtn);
        right.add(exportBtn);

        controls.add(left, BorderLayout.WEST);
        controls.add(right, BorderLayout.EAST);

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10));
        tableCard.setBorder(Theme.EMPTY_16);

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        titleLabel.setFont(Theme.FONT_H3);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        summaryLabel.setFont(Theme.FONT_SMALL_BOLD);
        summaryLabel.setForeground(Theme.PRIMARY);
        headerRow.add(titleLabel, BorderLayout.WEST);
        headerRow.add(summaryLabel, BorderLayout.EAST);

        tableCard.add(headerRow, BorderLayout.NORTH);
        tableCard.add(ModernTable.wrapInScrollPane(reportTable), BorderLayout.CENTER);

        add(controls, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        DeptFilter prevDept = (DeptFilter) deptFilterCombo.getSelectedItem();
        String prevYear = (String) yearFilterCombo.getSelectedItem();

        var deptListeners = deptFilterCombo.getActionListeners();
        for (var l : deptListeners) deptFilterCombo.removeActionListener(l);
        deptFilterCombo.removeAllItems();
        deptFilterCombo.addItem(new DeptFilter(null, "All Departments"));
        for (Department d : context.getDepartmentService().getAllDepartments()) {
            deptFilterCombo.addItem(new DeptFilter(d.getId(), d.getCode() + " — " + d.getName()));
        }
        if (prevDept != null) {
            for (int i = 0; i < deptFilterCombo.getItemCount(); i++) {
                if (Objects.equals(deptFilterCombo.getItemAt(i).id(), prevDept.id())) {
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
        if (prevYear != null) yearFilterCombo.setSelectedItem(prevYear);
        for (var l : yearListeners) yearFilterCombo.addActionListener(l);

        generateCurrentReport();
    }

    private void generateCurrentReport() {
        ReportType type = (ReportType) reportTypeCombo.getSelectedItem();
        if (type == null) return;
        DeptFilter dept = (DeptFilter) deptFilterCombo.getSelectedItem();
        Long deptId = dept == null ? null : dept.id();
        String year = (String) yearFilterCombo.getSelectedItem();

        boolean supportsDept = type != ReportType.DEPARTMENT_DISTRIBUTION;
        boolean supportsYear = type == ReportType.COMPLETE_STUDENTS || type == ReportType.ADMISSION_RECORDS;
        deptFilterCombo.setEnabled(supportsDept);
        yearFilterCombo.setEnabled(supportsYear);

        currentReport = context.getReportService().generateReport(type, deptId, year);
        titleLabel.setText(currentReport.getTitle());
        summaryLabel.setText(currentReport.getSummary());

        tableModel.setDataVector(
                toArray(currentReport.getRows(), currentReport.getHeaders().size()),
                currentReport.getHeaders().toArray()
        );
    }

    private Object[][] toArray(List<List<String>> rows, int colCount) {
        Object[][] data = new Object[rows.size()][colCount];
        for (int i = 0; i < rows.size(); i++) {
            List<String> r = rows.get(i);
            for (int c = 0; c < colCount; c++) {
                data[i][c] = c < r.size() ? r.get(c) : "";
            }
        }
        return data;
    }

    private void exportCsv() {
        if (currentReport == null) {
            generateCurrentReport();
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Report as CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        String slug = currentReport.getTitle().toLowerCase().replaceAll("[^a-z0-9]+", "_");
        chooser.setSelectedFile(new File(slug + "_" + LocalDate.now() + ".csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path dest = chooser.getSelectedFile().toPath();
            if (!dest.toString().toLowerCase().endsWith(".csv")) {
                dest = Path.of(dest + ".csv");
            }
            try {
                context.getReportService().exportToCsv(currentReport, dest);
                notifier.accept("Report exported to " + dest.getFileName(), true);
                UiUtil.showSuccess(this, "CSV exported successfully to:\n" + dest.toAbsolutePath());
            } catch (Exception ex) {
                UiUtil.showError(this, "Failed to export CSV: " + ex.getMessage());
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
