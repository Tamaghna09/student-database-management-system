package com.sms.service;

import com.sms.dao.AttendanceDao;
import com.sms.dao.DepartmentDao;
import com.sms.dao.StudentDao;
import com.sms.model.Department;
import com.sms.model.ReportData;
import com.sms.model.Student;
import com.sms.model.StudentPerformanceSummary;
import com.sms.util.CsvExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Generates analytical reports and exports them to CSV.
 */
public class ReportService {
    public enum ReportType {
        COMPLETE_STUDENTS("Complete Student Records"),
        DEPARTMENT_DISTRIBUTION("Department-wise Student Distribution"),
        ATTENDANCE_REPORT("Attendance Summary Report"),
        ACADEMIC_PERFORMANCE("Academic Performance Report"),
        ADMISSION_RECORDS("Student Admission Records");

        private final String displayName;

        ReportType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private final StudentDao studentDao;
    private final DepartmentDao departmentDao;
    private final AttendanceDao attendanceDao;
    private final AcademicService academicService;

    public ReportService(StudentDao studentDao,
                         DepartmentDao departmentDao,
                         AttendanceDao attendanceDao,
                         AcademicService academicService) {
        this.studentDao = studentDao;
        this.departmentDao = departmentDao;
        this.attendanceDao = attendanceDao;
        this.academicService = academicService;
    }

    public ReportData generateReport(ReportType type, Long departmentId, String academicYear) {
        return switch (type) {
            case COMPLETE_STUDENTS -> buildCompleteStudentsReport(departmentId, academicYear);
            case DEPARTMENT_DISTRIBUTION -> buildDepartmentDistributionReport();
            case ATTENDANCE_REPORT -> buildAttendanceReport(departmentId);
            case ACADEMIC_PERFORMANCE -> buildAcademicPerformanceReport(departmentId);
            case ADMISSION_RECORDS -> buildAdmissionRecordsReport(departmentId, academicYear);
        };
    }

    public void exportToCsv(ReportData report, Path destination) throws IOException {
        CsvExporter.writeCsv(destination, report.getHeaders(), report.getRows());
    }

    private ReportData buildCompleteStudentsReport(Long departmentId, String academicYear) {
        List<Student> students = studentDao.search("", departmentId, academicYear);
        List<String> headers = List.of(
                "ID", "Roll Number", "Full Name", "Email", "Phone", "Gender",
                "DOB", "Department", "Course", "Academic Year", "Admission Date", "Status", "Address"
        );
        List<List<String>> rows = new ArrayList<>();
        for (Student s : students) {
            rows.add(List.of(
                    String.valueOf(s.getId()),
                    s.getRollNumber(),
                    s.getFullName(),
                    s.getEmail(),
                    s.getPhone(),
                    s.getGender(),
                    s.getDateOfBirth(),
                    s.getDepartmentName(),
                    s.getCourseName(),
                    s.getAcademicYear(),
                    s.getAdmissionDate(),
                    s.getStatus(),
                    s.getAddress()
            ));
        }
        return new ReportData(
                "Complete Student Records",
                headers,
                rows,
                "Total students included: " + rows.size()
        );
    }

    private ReportData buildDepartmentDistributionReport() {
        List<Department> departments = departmentDao.findAll();
        int totalStudents = departments.stream().mapToInt(Department::getStudentCount).sum();
        List<String> headers = List.of(
                "Dept Code", "Department Name", "Head of Department", "Courses", "Total Students", "Share (%)"
        );
        List<List<String>> rows = new ArrayList<>();
        for (Department d : departments) {
            double share = totalStudents == 0 ? 0.0 : Math.round((d.getStudentCount() * 10000.0) / totalStudents) / 100.0;
            rows.add(List.of(
                    d.getCode(),
                    d.getName(),
                    d.getHeadOfDepartment() == null ? "" : d.getHeadOfDepartment(),
                    String.valueOf(d.getCourseCount()),
                    String.valueOf(d.getStudentCount()),
                    String.format("%.2f%%", share)
            ));
        }
        return new ReportData(
                "Department-wise Student Distribution",
                headers,
                rows,
                "Departments: " + departments.size() + " | Total Enrolled Students: " + totalStudents
        );
    }

    private ReportData buildAttendanceReport(Long departmentId) {
        List<AttendanceDao.AttendanceSummaryRow> summaries = attendanceDao.getStudentAttendanceSummaries(departmentId, null);
        List<String> headers = List.of(
                "Roll Number", "Student Name", "Department", "Recorded Days",
                "Present", "Absent", "Leave", "Attendance %"
        );
        List<List<String>> rows = new ArrayList<>();
        double sumPct = 0.0;
        int withRecords = 0;
        for (AttendanceDao.AttendanceSummaryRow row : summaries) {
            if (row.totalDays() > 0) {
                sumPct += row.attendancePercentage();
                withRecords++;
            }
            rows.add(List.of(
                    row.rollNumber(),
                    row.studentName(),
                    row.departmentName(),
                    String.valueOf(row.totalDays()),
                    String.valueOf(row.presentDays()),
                    String.valueOf(row.absentDays()),
                    String.valueOf(row.leaveDays()),
                    String.format("%.2f%%", row.attendancePercentage())
            ));
        }
        double avg = withRecords == 0 ? 0.0 : sumPct / withRecords;
        return new ReportData(
                "Attendance Summary Report",
                headers,
                rows,
                String.format("Students: %d | Average Attendance (recorded): %.2f%%", rows.size(), avg)
        );
    }

    private ReportData buildAcademicPerformanceReport(Long departmentId) {
        List<StudentPerformanceSummary> summaries = academicService.getStudentPerformanceSummaries(null, null, departmentId);
        List<String> headers = List.of(
                "Roll Number", "Student Name", "Department", "Examination",
                "Subjects", "Marks Obtained", "Max Marks", "Overall %", "Grade"
        );
        List<List<String>> rows = new ArrayList<>();
        double totalPct = 0.0;
        for (StudentPerformanceSummary s : summaries) {
            totalPct += s.getOverallPercentage();
            rows.add(List.of(
                    s.getRollNumber(),
                    s.getStudentName(),
                    s.getDepartmentName(),
                    s.getExaminationName(),
                    String.valueOf(s.getSubjectCount()),
                    String.format("%.2f", s.getTotalMarksObtained()),
                    String.format("%.2f", s.getTotalMaxMarks()),
                    String.format("%.2f%%", s.getOverallPercentage()),
                    s.getOverallGrade()
            ));
        }
        double avgPct = summaries.isEmpty() ? 0.0 : totalPct / summaries.size();
        return new ReportData(
                "Academic Performance Report",
                headers,
                rows,
                String.format("Exam summaries: %d | Average Score: %.2f%%", rows.size(), avgPct)
        );
    }

    private ReportData buildAdmissionRecordsReport(Long departmentId, String academicYear) {
        List<Student> students = new ArrayList<>(studentDao.search("", departmentId, academicYear));
        students.sort(Comparator.comparing(Student::getAdmissionDate).reversed());
        List<String> headers = List.of(
                "Admission Date", "Roll Number", "Full Name", "Department",
                "Course", "Academic Year", "Email", "Status"
        );
        List<List<String>> rows = new ArrayList<>();
        for (Student s : students) {
            rows.add(List.of(
                    s.getAdmissionDate(),
                    s.getRollNumber(),
                    s.getFullName(),
                    s.getDepartmentName(),
                    s.getCourseName(),
                    s.getAcademicYear(),
                    s.getEmail(),
                    s.getStatus()
            ));
        }
        return new ReportData(
                "Student Admission Records",
                headers,
                rows,
                "Total admission records: " + rows.size()
        );
    }
}
