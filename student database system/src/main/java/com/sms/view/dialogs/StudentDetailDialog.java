package com.sms.view.dialogs;

import com.sms.controller.ApplicationContext;
import com.sms.dao.AttendanceDao;
import com.sms.model.Student;
import com.sms.model.StudentPerformanceSummary;
import com.sms.view.components.ModernButton;
import com.sms.view.components.RoundedPanel;
import com.sms.view.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;

/**
 * Detailed read-only profile modal showing all 12 student attributes, attendance %, and exam summaries.
 */
public class StudentDetailDialog extends JDialog {
    public StudentDetailDialog(Window owner, ApplicationContext context, Student student) {
        super(owner, "Student Profile — " + student.getFullName(), ModalityType.APPLICATION_MODAL);
        setSize(680, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.MAIN_BG);
        root.setBorder(Theme.EMPTY_20);

        // Header banner
        RoundedPanel headerCard = new RoundedPanel(new BorderLayout(12, 6));
        headerCard.setBorder(Theme.EMPTY_16);
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel nameLbl = new JLabel(student.getFullName());
        nameLbl.setFont(Theme.FONT_H1);
        nameLbl.setForeground(Theme.TEXT_PRIMARY);
        JLabel metaLbl = new JLabel("Roll No: " + student.getRollNumber() + "  •  Status: " + student.getStatus()
                + "  •  Student ID #" + student.getId());
        metaLbl.setFont(Theme.FONT_BODY);
        metaLbl.setForeground(Theme.TEXT_SECONDARY);
        titleBox.add(nameLbl);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(metaLbl);
        headerCard.add(titleBox, BorderLayout.CENTER);

        // Details grid
        RoundedPanel infoCard = new RoundedPanel(new GridLayout(0, 2, 16, 12));
        infoCard.setBorder(Theme.EMPTY_16);
        addDetail(infoCard, "Email Address", student.getEmail());
        addDetail(infoCard, "Phone Number", student.getPhone());
        addDetail(infoCard, "Gender", student.getGender());
        addDetail(infoCard, "Date of Birth", student.getDateOfBirth());
        addDetail(infoCard, "Department", student.getDepartmentName() + " (" + student.getDepartmentCode() + ")");
        addDetail(infoCard, "Course", student.getCourseName() + " (" + student.getCourseCode() + ")");
        addDetail(infoCard, "Academic Year", student.getAcademicYear());
        addDetail(infoCard, "Admission Date", student.getAdmissionDate());
        addDetail(infoCard, "Residential Address", student.getAddress());

        // Attendance & Academic Snapshot
        List<AttendanceDao.AttendanceSummaryRow> attList = context.getAttendanceService()
                .getAttendanceSummaries(null, student.getId());
        String attText = "No attendance recorded yet";
        if (!attList.isEmpty() && attList.get(0).totalDays() > 0) {
            AttendanceDao.AttendanceSummaryRow a = attList.get(0);
            attText = String.format("%.1f%% (%d Present / %d Total Days)",
                    a.attendancePercentage(), a.presentDays(), a.totalDays());
        }

        List<StudentPerformanceSummary> acadList = context.getAcademicService()
                .getStudentPerformanceSummaries(null, student.getId(), null);
        String acadText = "No exam records yet";
        if (!acadList.isEmpty()) {
            StudentPerformanceSummary latest = acadList.get(0);
            acadText = String.format("%s: %.1f%% (Grade %s)",
                    latest.getExaminationName(), latest.getOverallPercentage(), latest.getOverallGrade());
        }

        RoundedPanel summaryCard = new RoundedPanel(new GridLayout(1, 2, 16, 0));
        summaryCard.setBorder(Theme.EMPTY_16);
        addDetail(summaryCard, "Attendance Summary", attText);
        addDetail(summaryCard, "Latest Academic Performance", acadText);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(infoCard, BorderLayout.CENTER);
        center.add(summaryCard, BorderLayout.SOUTH);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        ModernButton closeBtn = ModernButton.primary("Close");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);

        root.add(headerCard, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addDetail(JPanel container, String label, String value) {
        JPanel cell = new JPanel();
        cell.setOpaque(false);
        cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));
        JLabel k = new JLabel(label);
        k.setFont(Theme.FONT_SMALL_BOLD);
        k.setForeground(Theme.TEXT_MUTED);
        JLabel v = new JLabel("<html>" + (value == null || value.isBlank() ? "-" : value) + "</html>");
        v.setFont(Theme.FONT_BODY_BOLD);
        v.setForeground(Theme.TEXT_PRIMARY);
        cell.add(k);
        cell.add(Box.createVerticalStrut(2));
        cell.add(v);
        container.add(cell);
    }
}
