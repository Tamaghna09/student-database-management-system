package com.sms.view.panels;

import com.sms.controller.ApplicationContext;
import com.sms.model.DashboardStats;
import com.sms.model.Student;
import com.sms.view.components.AttendanceDonutChartPanel;
import com.sms.view.components.DepartmentBarChartPanel;
import com.sms.view.components.ModernTable;
import com.sms.view.components.RoundedPanel;
import com.sms.view.components.StatCard;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

/**
 * Main Dashboard displaying KPI stat cards, visual distribution & attendance charts,
 * and recently enrolled students.
 */
public class DashboardPanel extends JPanel implements RefreshablePanel {
    private final ApplicationContext context;

    private final StatCard totalStudentsCard;
    private final StatCard activeStudentsCard;
    private final StatCard departmentsCard;
    private final StatCard coursesCard;
    private final StatCard attendanceCard;

    private final DepartmentBarChartPanel deptChart;
    private final AttendanceDonutChartPanel attendanceChart;
    private final DefaultTableModel recentTableModel;
    private final ModernTable recentTable;

    public DashboardPanel(ApplicationContext context) {
        this.context = context;
        setLayout(new BorderLayout(0, 18));
        setBackground(Theme.MAIN_BG);
        setBorder(Theme.EMPTY_20);

        // Top KPI Row (5 responsive cards)
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 14, 14));
        kpiGrid.setOpaque(false);

        totalStudentsCard = new StatCard("Registered Students", "0", "All enrollments", Theme.PRIMARY, Theme.PRIMARY_SOFT, "ALL");
        activeStudentsCard = new StatCard("Active Students", "0", "Currently enrolled", Theme.SUCCESS_DARK, Theme.SUCCESS_SOFT, "ACT");
        departmentsCard = new StatCard("Departments", "0", "Academic units", Theme.INDIGO, Theme.INDIGO_SOFT, "DPT");
        coursesCard = new StatCard("Courses", "0", "Degree programs", Theme.TEAL, Theme.TEAL_SOFT, "CRS");
        attendanceCard = new StatCard("Attendance Rate", "0%", "Overall present %", Theme.WARNING_DARK, Theme.WARNING_SOFT, "ATT");

        kpiGrid.add(totalStudentsCard);
        kpiGrid.add(activeStudentsCard);
        kpiGrid.add(departmentsCard);
        kpiGrid.add(coursesCard);
        kpiGrid.add(attendanceCard);

        // Center Charts Row
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, 16, 16));
        chartsRow.setOpaque(false);
        chartsRow.setPreferredSize(new Dimension(0, 290));

        RoundedPanel deptChartCard = new RoundedPanel(new BorderLayout(0, 10));
        deptChartCard.setBorder(Theme.EMPTY_16);
        JLabel deptChartTitle = new JLabel("Student Distribution by Department");
        deptChartTitle.setFont(Theme.FONT_H3);
        deptChartTitle.setForeground(Theme.TEXT_PRIMARY);
        deptChart = new DepartmentBarChartPanel();
        deptChartCard.add(deptChartTitle, BorderLayout.NORTH);
        deptChartCard.add(deptChart, BorderLayout.CENTER);

        RoundedPanel attChartCard = new RoundedPanel(new BorderLayout(0, 10));
        attChartCard.setBorder(Theme.EMPTY_16);
        JLabel attChartTitle = new JLabel("Attendance Statistics Breakdown");
        attChartTitle.setFont(Theme.FONT_H3);
        attChartTitle.setForeground(Theme.TEXT_PRIMARY);
        attendanceChart = new AttendanceDonutChartPanel();
        attChartCard.add(attChartTitle, BorderLayout.NORTH);
        attChartCard.add(attendanceChart, BorderLayout.CENTER);

        chartsRow.add(deptChartCard);
        chartsRow.add(attChartCard);

        // Bottom Recently Added Students Table
        RoundedPanel recentCard = new RoundedPanel(new BorderLayout(0, 10));
        recentCard.setBorder(Theme.EMPTY_16);

        JPanel recentHeader = new JPanel(new BorderLayout());
        recentHeader.setOpaque(false);
        JLabel recentTitle = new JLabel("Recently Added Students");
        recentTitle.setFont(Theme.FONT_H3);
        recentTitle.setForeground(Theme.TEXT_PRIMARY);
        JLabel recentSub = new JLabel("Latest admissions across all departments");
        recentSub.setFont(Theme.FONT_SMALL);
        recentSub.setForeground(Theme.TEXT_MUTED);
        recentHeader.add(recentTitle, BorderLayout.WEST);
        recentHeader.add(recentSub, BorderLayout.EAST);

        String[] cols = {"Roll Number", "Full Name", "Department", "Course", "Academic Year", "Admission Date", "Status"};
        recentTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentTable = new ModernTable(recentTableModel);
        recentTable.applyBadgeRenderer(6);

        recentCard.add(recentHeader, BorderLayout.NORTH);
        recentCard.add(ModernTable.wrapInScrollPane(recentTable), BorderLayout.CENTER);

        // Main center stack: charts + recent students
        JPanel centerStack = new JPanel(new BorderLayout(0, 18));
        centerStack.setOpaque(false);
        centerStack.add(chartsRow, BorderLayout.NORTH);
        centerStack.add(recentCard, BorderLayout.CENTER);

        add(kpiGrid, BorderLayout.NORTH);
        add(centerStack, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        DashboardStats stats = context.getDashboardService().getStats();
        totalStudentsCard.updateMetric(
                String.valueOf(stats.getTotalStudents()),
                "Total registered records"
        );
        activeStudentsCard.updateMetric(
                String.valueOf(stats.getActiveStudents()),
                (stats.getTotalStudents() - stats.getActiveStudents()) + " inactive / graduated"
        );
        departmentsCard.updateMetric(
                String.valueOf(stats.getTotalDepartments()),
                "Active departments"
        );
        coursesCard.updateMetric(
                String.valueOf(stats.getTotalCourses()),
                "Configured programs"
        );
        int totalAtt = stats.getPresentCount() + stats.getAbsentCount() + stats.getLeaveCount();
        attendanceCard.updateMetric(
                String.format("%.1f%%", stats.getAttendanceRate()),
                totalAtt + " attendance entries"
        );

        deptChart.setData(stats.getStudentsByDepartment());
        attendanceChart.setData(stats.getPresentCount(), stats.getAbsentCount(), stats.getLeaveCount());

        recentTableModel.setRowCount(0);
        for (Student s : stats.getRecentStudents()) {
            recentTableModel.addRow(new Object[]{
                    s.getRollNumber(),
                    s.getFullName(),
                    s.getDepartmentName(),
                    s.getCourseName(),
                    s.getAcademicYear(),
                    s.getAdmissionDate(),
                    s.getStatus()
            });
        }
    }
}
